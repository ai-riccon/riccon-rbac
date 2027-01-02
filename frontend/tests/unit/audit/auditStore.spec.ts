import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuditStore } from '@/stores/audit';
import { envelope, fullAccount, loginPage, operationItem, operationPage, response } from './testHelpers';

function resolveAt(resolvers: Array<(value: AxiosResponse) => void>, index: number): (value: AxiosResponse) => void {
  const resolver = resolvers[index];
  if (!resolver) {
    throw new Error(`missing deferred resolver ${index}`);
  }
  return resolver;
}

describe('审计 Store 状态与分页/游标/完整账号', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载操作审计、筛选、清空与浅翻页参数正确', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', operationPage({ total: 25, nextCursor: 'c1' })), 200);
    };
    const store = useAuditStore();
    await store.loadOperationLogs();
    expect(store.operation.list).toHaveLength(1);
    expect(store.operation.total).toBe(25);
    expect(calls[0]?.params).toMatchObject({ pageNum: 1, pageSize: 20 });

    store.setOperationFilters({
      operatorAccount: ' admin ',
      moduleType: 'USER',
      operationType: 'CREATE',
      resultStatus: 'SUCCESS',
    });
    await store.queryOperationLogs();
    expect(calls.at(-1)?.params).toMatchObject({
      operatorAccount: 'admin', moduleType: 'USER', operationType: 'CREATE',
      resultStatus: 'SUCCESS', pageNum: 1, pageSize: 20,
    });

    await store.nextOperationPage();
    expect(calls.at(-1)?.params).toMatchObject({ pageNum: 2, pageSize: 20 });

    store.clearOperationFilters();
    expect(store.operation.filters).toEqual({
      startTime: '', endTime: '', operatorAccount: '', moduleType: 'ALL',
      operationType: 'ALL', resultStatus: 'ALL',
    });
  });

  it('封顶或深翻页切换游标模式并支持上一页游标与回到第 1 页', async () => {
    const calls: AxiosRequestConfig[] = [];
    let index = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      index += 1;
      const page = operationPage({
        total: 10001,
        totalCapped: true,
        nextCursor: index < 3 ? `cursor-${index}` : null,
      });
      return response(envelope(0, 'success', page), 200);
    };
    const store = useAuditStore();
    await store.loadOperationLogs();
    await store.nextOperationPage();
    expect(calls.at(-1)?.params).toMatchObject({ cursor: 'cursor-1', pageSize: 20 });
    expect(store.operation.cursorMode).toBe(true);
    expect((calls.at(-1)?.params as Record<string, unknown>).pageNum).toBeUndefined();
    await store.nextOperationPage();
    expect(calls.at(-1)?.params).toMatchObject({ cursor: 'cursor-2', pageSize: 20 });
    expect(store.operation.cursorHistory).toEqual(['cursor-1']);
    await store.prevOperationCursorPage();
    expect(calls.at(-1)?.params).toMatchObject({ cursor: 'cursor-1', pageSize: 20 });
    await store.resetOperationPaging();
    expect(calls.at(-1)?.params).toMatchObject({ pageNum: 1, pageSize: 20 });
  });

  it('登录日志筛选映射与分页加载正确', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', loginPage({ total: 2 })), 200);
    };
    const store = useAuditStore();
    store.setLoginFilters({
      loginAccount: ' zhangsan ',
      sourceIp: ' 10.0.0.1 ',
      eventType: 'LOGIN_FAILURE',
      resultStatus: 'FAILURE',
      startTime: '2026-12-01T00:00',
    });
    await store.loadLoginLogs();

    expect(calls[0]?.params).toMatchObject({
      loginAccount: 'zhangsan',
      sourceIp: '10.0.0.1',
      eventType: 'LOGIN_FAILURE',
      resultStatus: 'FAILURE',
      startTime: '2026-12-01T00:00:00+08:00',
      pageNum: 1,
      pageSize: 20,
    });
    expect(store.login.total).toBe(2);
    store.setLoginPageSize(50);
    await store.loadLoginLogs();
    expect(calls.at(-1)?.params).toMatchObject({ pageSize: 50, pageNum: 1 });
  });

  it('无权限与加载失败状态可区分，完整账号成功/失败与关闭清除敏感值', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/audit/operation-logs') {
        return response(envelope(100003, '无操作权限', null), 403);
      }
      if (config.url === '/v1/audit/full-accounts') {
        const rawBody = config.data;
        const body = (typeof rawBody === 'string' ? JSON.parse(rawBody) : rawBody) as { logId: string };
        if (body.logId === 'ok') {
          return response(envelope(0, 'success', fullAccount()), 200);
        }
        return response(envelope(100008, '审计记录写入失败，操作未完成', null), 500);
      }
      return response(envelope(0, 'success', loginPage({ total: 0, list: [] })), 200);
    };
    const store = useAuditStore();
    await store.loadOperationLogs();
    expect(store.operation.errorCode).toBe(100003);
    expect(store.isOperationForbidden).toBe(true);

    await store.openFullAccount('LOGIN_LOG', 'ok', '2026-12-01T10:00:00+08:00');
    expect(store.fullAccountData?.loginAccount).toBe('zhangsan');
    expect(store.fullAccountInfo).toBe('完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。');
    store.closeFullAccount();
    expect(store.fullAccountData).toBeNull();
    expect(store.fullAccountOpen).toBe(false);

    await store.openFullAccount('LOGIN_LOG', 'bad', '2026-12-01T10:00:00+08:00');
    expect(store.fullAccountData).toBeNull();
    expect(store.fullAccountError).toBe('操作审计记录写入失败，未返回完整账号，请稍后重试。');
  });

  it('竞态保护：旧查询响应晚于新查询返回时被忽略', async () => {
    const resolvers: Array<(value: AxiosResponse) => void> = [];
    apiClient.defaults.adapter = () => new Promise<AxiosResponse>((resolve) => {
      resolvers.push(resolve);
    });
    const store = useAuditStore();
    const first = store.loadOperationLogs();
    store.setOperationFilters({ operatorAccount: 'new-user' });
    const second = store.loadOperationLogs();
    expect(resolvers).toHaveLength(2);

    resolveAt(resolvers, 1)(response(envelope(0, 'success', operationPage({
      total: 1,
      list: [operationItem({ logId: 'new-log' })],
    })), 200));
    await second;
    expect(store.operation.list[0]?.logId).toBe('new-log');
    expect(store.operation.loading).toBe(false);

    resolveAt(resolvers, 0)(response(envelope(0, 'success', operationPage({
      total: 1,
      list: [operationItem({ logId: 'old-log' })],
    })), 200));
    await first;
    expect(store.operation.list[0]?.logId).toBe('new-log');
    expect(store.operation.loading).toBe(false);
  });

  it('竞态保护：完整账号旧响应与关闭后的迟到响应不覆盖当前状态', async () => {
    const resolvers: Array<(value: AxiosResponse) => void> = [];
    apiClient.defaults.adapter = () => new Promise<AxiosResponse>((resolve) => {
      resolvers.push(resolve);
    });
    const store = useAuditStore();
    const first = store.openFullAccount('LOGIN_LOG', 'old', '2026-12-01T10:00:00+08:00');
    const second = store.openFullAccount('LOGIN_LOG', 'new', '2026-12-01T10:00:00+08:00');
    expect(resolvers).toHaveLength(2);

    resolveAt(resolvers, 1)(response(envelope(0, 'success', fullAccount({ loginAccount: 'new-account' })), 200));
    await second;
    resolveAt(resolvers, 0)(response(envelope(0, 'success', fullAccount({ loginAccount: 'old-account' })), 200));
    await first;
    expect(store.fullAccountData?.loginAccount).toBe('new-account');

    const closed = store.openFullAccount('LOGIN_LOG', 'closed', '2026-12-01T10:00:00+08:00');
    expect(resolvers).toHaveLength(3);
    store.closeFullAccount();
    resolveAt(resolvers, 2)(response(envelope(0, 'success', fullAccount({ loginAccount: 'late-account' })), 200));
    await closed;
    expect(store.fullAccountOpen).toBe(false);
    expect(store.fullAccountData).toBeNull();
  });
});
