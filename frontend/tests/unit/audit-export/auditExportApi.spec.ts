import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import { exportLoginLogs, exportOperationLogs } from '@/api/audit';
import {
  apiClient,
  getMemoryToken,
  isBusinessError,
  setMemoryToken,
} from '@/api/http';
import { csvBlob, headerOf, jsonBlob, response } from './testHelpers';

describe('审计导出 API 调用与边界校验', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('操作审计导出 POST blob 不发送幂等键并解析附件文件名', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(
        csvBlob('logId,operateTime\r\n1,2026-12-02T08:00:00+08:00\r\n'),
        200,
        {
          'content-type': 'text/csv; charset=UTF-8',
          'content-disposition': 'attachment; filename="operation-logs.csv"',
          'x-trace-id': 'trace-export',
        },
      );
    };
    setMemoryToken('token-export');

    const result = await exportOperationLogs({
      startTime: '2026-12-02T00:00:00+08:00',
      endTime: '2026-12-03T00:00:00+08:00',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    });

    expect(calls[0]).toMatchObject({
      method: 'post',
      url: '/v1/audit/operation-logs/export',
      responseType: 'blob',
      timeout: 310000,
    });
    expect(calls[0].timeout).toBeGreaterThanOrEqual(300000);
    expect(JSON.parse(String(calls[0].data))).toEqual({
      startTime: '2026-12-02T00:00:00+08:00',
      endTime: '2026-12-03T00:00:00+08:00',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBeUndefined();
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer token-export');
    expect(headerOf(calls[0], 'X-Trace-Id')).toBeTruthy();
    expect(result.fileName).toBe('operation-logs.csv');
    expect(result.blob).toBeInstanceOf(Blob);
  });

  it('登录日志导出无筛选时发送空对象并回退默认文件名', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(csvBlob('logId\r\n'), 200, {
        'content-type': 'text/csv; charset=UTF-8',
      });
    };

    const result = await exportLoginLogs({});

    expect(JSON.parse(String(calls[0].data))).toEqual({});
    expect(headerOf(calls[0], 'Idempotency-Key')).toBeUndefined();
    expect(result.fileName).toBe('login-logs.csv');
    expect(calls[0]).toMatchObject({
      method: 'post',
      url: '/v1/audit/login-logs/export',
      timeout: 310000,
    });
  });

  it('JSON 错误 blob 映射业务错误码与 HTTP 状态', async () => {
    apiClient.defaults.adapter = async (_config: AxiosRequestConfig): Promise<AxiosResponse> =>
      response(
        jsonBlob({ code: 170004, message: '导出并发超限，请稍后重试', data: null, traceId: 'trace-170004' }),
        429,
        { 'content-type': 'application/json', 'x-trace-id': 'trace-170004' },
      );

    await expect(exportOperationLogs({})).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error)
      && error.code === 170004
      && error.httpStatus === 429
      && error.message === '导出并发超限，请稍后重试'
      && error.traceId === 'trace-170004');
  });

  it('导出返回 170003 时抛出导出失败业务错误', async () => {
    apiClient.defaults.adapter = async (): Promise<AxiosResponse> =>
      response(
        jsonBlob({ code: 170003, message: '导出失败', data: null, traceId: 'trace-170003' }),
        500,
        { 'content-type': 'application/json' },
      );

    await expect(exportLoginLogs({})).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error) && error.code === 170003 && error.httpStatus === 500);
  });

  it('导出 100002 时清理内存令牌并抛出未认证错误', async () => {
    setMemoryToken('expired-token');
    apiClient.defaults.adapter = async (): Promise<AxiosResponse> =>
      response(
        jsonBlob({ code: 100002, message: '未认证或凭证已过期', data: null, traceId: 'trace-100002' }),
        401,
        { 'content-type': 'application/json' },
      );

    await expect(exportOperationLogs({})).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error) && error.code === 100002 && error.httpStatus === 401);
    expect(getMemoryToken()).toBeNull();
  });

  it('网络异常映射为 -1 错误码', async () => {
    apiClient.defaults.adapter = async (): Promise<AxiosResponse> => {
      throw new Error('network down');
    };

    await expect(exportOperationLogs({})).rejects.toSatisfy((error: unknown) =>
      isBusinessError(error) && error.code === -1 && error.httpStatus === 0);
  });
});
