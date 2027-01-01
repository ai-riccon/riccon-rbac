import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import { forceOfflineUser, listOnlineSessions } from '@/api/auth-session';
import { apiClient, SdlcApiError } from '@/api/http';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-session-api' };
}

describe('auth-session API 模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('在线会话查询使用 GET、原样 camelCase 参数并过滤空白筛选', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(
        envelope(0, 'success', {
          total: 1,
          list: [
            {
              userId: '10',
              loginAccount: 'z***n',
              loginTime: '2027-01-01T10:00:00+08:00',
              lastActiveTime: '2027-01-01T10:05:00+08:00',
              sourceIp: '127.0.0.1',
            },
          ],
        }),
        200,
      );
    };

    const page = await listOnlineSessions({
      loginAccount: '  zhangsan  ',
      sourceIp: '   ',
      pageNum: 1,
      pageSize: 20,
    });

    expect(calls).toHaveLength(1);
    expect(calls[0].method).toBe('get');
    expect(calls[0].url).toBe('/v1/auth/online-sessions');
    expect(calls[0].params).toEqual({ loginAccount: 'zhangsan', pageNum: 1, pageSize: 20 });
    expect(page.total).toBe(1);
    expect(page.list[0].loginAccount).toBe('z***n');
  });

  it('强制下线 POST 携带 userId 请求体与显式 Idempotency-Key 请求头', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { userId: '10', invalidatedSessionCount: 2 }), 200);
    };

    const result = await forceOfflineUser({ userId: '10' }, 'IDEM-KEY-12345678');

    expect(calls).toHaveLength(1);
    expect(calls[0].method).toBe('post');
    expect(calls[0].url).toBe('/v1/auth/force-offline');
    expect(JSON.parse(String(calls[0].data))).toEqual({ userId: '10' });
    const headers = calls[0].headers as Record<string, string>;
    expect(headers['Idempotency-Key']).toBe('IDEM-KEY-12345678');
    expect(result.invalidatedSessionCount).toBe(2);
  });

  it('响应字段缺失时抛出 100500 业务异常', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { total: 1, list: [{ userId: '10' }] }), 200);

    await expect(listOnlineSessions()).rejects.toSatisfy(
      (error: unknown) => error instanceof SdlcApiError && error.code === 100500,
    );
  });
});
