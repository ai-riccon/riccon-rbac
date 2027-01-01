import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthSessionStore } from '@/stores/auth-session';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-session-store' };
}

function sessionItem(userId: string, loginAccount: string) {
  return {
    userId,
    loginAccount,
    loginTime: '2027-01-01T10:00:00+08:00',
    lastActiveTime: '2027-01-01T10:01:00+08:00',
    sourceIp: '127.0.0.1',
  };
}

describe('在线会话 store', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('首次加载使用默认分页并写入列表与总数', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 2, list: [sessionItem('1', 'a***n')] }), 200);
    };
    const store = useAuthSessionStore();

    await store.loadSessions();

    expect(store.loading).toBe(false);
    expect(store.total).toBe(2);
    expect(store.items).toHaveLength(1);
    expect(store.items[0].loginAccount).toBe('a***n');
    expect(calls[0].params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('查询筛选回到第一页并保存已应用筛选，移除与清除筛选重新请求', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const store = useAuthSessionStore();

    await store.setPage(3);
    await store.query({ loginAccount: ' zhang ', sourceIp: ' 10.0.0.1 ' });

    expect(store.pageNum).toBe(1);
    expect(store.filters).toEqual({ loginAccount: 'zhang', sourceIp: '10.0.0.1' });
    expect(calls[1].params).toEqual({
      loginAccount: 'zhang',
      sourceIp: '10.0.0.1',
      pageNum: 1,
      pageSize: 20,
    });

    await store.removeFilter('sourceIp');
    expect(store.filters).toEqual({ loginAccount: 'zhang', sourceIp: '' });
    expect(calls[2].params).toEqual({ loginAccount: 'zhang', pageNum: 1, pageSize: 20 });

    await store.clearFilters();
    expect(store.filters).toEqual({ loginAccount: '', sourceIp: '' });
    expect(calls[3].params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('加载失败保留错误码与消息供页面映射', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () =>
      response(envelope(100007, '系统繁忙，请稍后重试', null), 500);
    const store = useAuthSessionStore();

    await store.loadSessions();

    expect(store.errorCode).toBe(100007);
    expect(store.errorMessage).toBe('系统繁忙，请稍后重试');
    expect(store.loading).toBe(false);
  });

  it('并发列表请求乱序返回时丢弃旧响应并仅由最新请求清理 loading', async () => {
    setActivePinia(createPinia());
    const resolvers: Array<() => void> = [];
    let callIndex = 0;
    apiClient.defaults.adapter = (config: AxiosRequestConfig) => {
      callIndex += 1;
      const current = callIndex;
      return new Promise((resolve) => {
        resolvers.push(() => {
          resolve(
            response(
              envelope(0, 'success', {
                total: 1,
                list: [sessionItem(String(current), current === 1 ? 'o***d' : 'n***w')],
              }),
              200,
            ),
          );
        });
      });
    };
    const store = useAuthSessionStore();

    const first = store.query({ loginAccount: 'first' });
    const second = store.query({ loginAccount: 'second' });
    expect(store.requestSeq).toBe(2);
    expect(store.loading).toBe(true);

    resolvers[1]();
    await second;
    expect(store.items[0].loginAccount).toBe('n***w');
    expect(store.loading).toBe(false);

    resolvers[0]();
    await first;
    expect(store.items[0].loginAccount).toBe('n***w');
    expect(store.loading).toBe(false);
  });

  it('强制下线成功后清理待重试状态，网络失败保留同一幂等键供重试复用', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    let attempts = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      attempts += 1;
      if (attempts === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', { userId: '10', invalidatedSessionCount: 2 }), 200);
    };
    const store = useAuthSessionStore();

    await expect(
      store.forceOffline({ userId: '10', loginAccount: 'z***n' }),
    ).rejects.toMatchObject({ code: -1 });
    expect(store.hasPendingForceOfflineRetry).toBe(true);
    const firstHeaders = calls[0].headers as Record<string, string>;
    expect(firstHeaders['Idempotency-Key']).toMatch(/^idem-/);

    const result = await store.retryForceOffline();

    expect(result.invalidatedSessionCount).toBe(2);
    expect(store.hasPendingForceOfflineRetry).toBe(false);
    const secondHeaders = calls[1].headers as Record<string, string>;
    expect(secondHeaders['Idempotency-Key']).toBe(firstHeaders['Idempotency-Key']);
    expect(JSON.parse(String(calls[1].data))).toEqual({ userId: '10' });
  });
});
