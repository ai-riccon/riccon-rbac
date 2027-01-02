import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import { getLoginLogs, getOperationLogs, viewFullAuditAccounts } from '@/api/audit';
import { apiClient, getMemoryToken, isBusinessError, setMemoryToken } from '@/api/http';
import { envelope, fullAccount, loginPage, operationPage, response } from './testHelpers';

describe('审计 API 调用与边界校验', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('操作审计查询传递筛选与分页参数并校验响应', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', operationPage()), 200);
    };

    const page = await getOperationLogs({
      startTime: '2026-12-02T00:00:00+08:00',
      endTime: '2026-12-03T00:00:00+08:00',
      operatorAccount: 'admin',
      moduleType: 'USER',
      operationType: 'CREATE',
      resultStatus: 'SUCCESS',
      pageNum: 1,
      pageSize: 20,
    });

    expect(page.total).toBe(1);
    expect(page.list[0].operatorAccount).toBe('a***n');
    expect(calls[0]).toMatchObject({
      method: 'get',
      url: '/v1/audit/operation-logs',
      params: {
        startTime: '2026-12-02T00:00:00+08:00',
        endTime: '2026-12-03T00:00:00+08:00',
        operatorAccount: 'admin',
        moduleType: 'USER',
        operationType: 'CREATE',
        resultStatus: 'SUCCESS',
        pageNum: 1,
        pageSize: 20,
      },
    });
  });

  it('登录日志查询支持游标与来源地址筛选并校验响应', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', loginPage({ nextCursor: 'cursor-1' })), 200);
    };

    const page = await getLoginLogs({ sourceIp: '10.0.0.1', eventType: 'LOGIN_FAILURE', cursor: 'c-0', pageSize: 10 });

    expect(page.nextCursor).toBe('cursor-1');
    expect(page.list[0].failureReason).toBe('密码错误');
    expect(calls[0]?.params).toMatchObject({
      sourceIp: '10.0.0.1', eventType: 'LOGIN_FAILURE', cursor: 'c-0', pageSize: 10,
    });
  });

  it('完整账号接口不发送 Idempotency-Key 并解包敏感数据', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', fullAccount()), 200);
    };

    const data = await viewFullAuditAccounts({
      logType: 'LOGIN_LOG', logId: '3000000000000000001', operateTime: '2026-12-01T10:00:00+08:00',
    });

    expect(data.loginAccount).toBe('zhangsan');
    const headers = calls[0]?.headers as Record<string, string>;
    expect(headers['Idempotency-Key']).toBeUndefined();
    expect(headers['X-Trace-Id']).toBeTruthy();
    expect(calls[0]).toMatchObject({ method: 'post', url: '/v1/audit/full-accounts' });
  });

  it('完整账号接口失败映射业务错误码与 HTTP 状态', async () => {
    apiClient.defaults.adapter = async (_config: AxiosRequestConfig): Promise<AxiosResponse> =>
      response(envelope(100008, '审计记录写入失败，操作未完成', null), 500);

    await expect(viewFullAuditAccounts({
      logType: 'LOGIN_LOG', logId: '1', operateTime: '2026-12-01T10:00:00+08:00',
    })).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error) && error.code === 100008 && error.httpStatus === 500 && error.message.includes('审计记录写入失败'));
  });

  it('完整账号接口响应 100002 时清理内存令牌并抛出未认证错误', async () => {
    setMemoryToken('token-before-unauthorized');
    apiClient.defaults.adapter = async (_config: AxiosRequestConfig): Promise<AxiosResponse> =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(viewFullAuditAccounts({
      logType: 'LOGIN_LOG', logId: '1', operateTime: '2026-12-01T10:00:00+08:00',
    })).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error) && error.code === 100002 && error.httpStatus === 401);
    expect(getMemoryToken()).toBeNull();
  });
});
