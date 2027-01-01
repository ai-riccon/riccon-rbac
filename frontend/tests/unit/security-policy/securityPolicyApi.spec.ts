import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import {
  apiClient,
  clearMemoryToken,
  getMemoryToken,
  setMemoryToken,
  SdlcApiError,
} from '@/api/http';
import {
  getSecurityPolicy,
  updateSecurityPolicy,
  type UpdateSecurityPolicyRequest,
} from '@/api/security-policy';

function response(data: unknown, status: number, headers: Record<string, string> = {}): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-p08-api' };
}

function headerOf(config: AxiosRequestConfig, name: string): string | undefined {
  const headers = config.headers as unknown as Record<string, unknown> | undefined;
  if (!headers) {
    return undefined;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower) {
      return value === undefined || value === null ? undefined : String(value);
    }
  }
  return undefined;
}

const POLICY = {
  passwordMinLength: 8,
  passwordMaxLength: 20,
  passwordRequiredCategories: 3,
  passwordExpireDays: 90,
  sessionIdleMinutes: 30,
  sessionAbsoluteHours: 8,
  captchaExpireMinutes: 5,
  loginFailThreshold: 5,
  loginLockMinutes: 15,
  version: 0,
};

const UPDATE_BODY: UpdateSecurityPolicyRequest = {
  passwordMinLength: 10,
  passwordMaxLength: 24,
  passwordRequiredCategories: 3,
  passwordExpireDays: 60,
  sessionIdleMinutes: 20,
  sessionAbsoluteHours: 4,
  captchaExpireMinutes: 3,
  loginFailThreshold: 4,
  loginLockMinutes: 10,
  version: 0,
};

describe('安全策略 API 模块', () => {
  beforeEach(() => {
    clearMemoryToken();
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    clearMemoryToken();
  });

  it('GET /v1/auth/security-policy 解析 9 项策略与 version 并透传 camelCase', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', POLICY), 200);
    };

    const policy = await getSecurityPolicy();

    expect(policy).toEqual(POLICY);
    expect(calls).toHaveLength(1);
    expect(calls[0].method).toBe('get');
    expect(calls[0].url).toBe('/v1/auth/security-policy');
  });

  it('GET 响应字段非法时抛出统一内部错误 100500', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { ...POLICY, passwordMinLength: 'eight' }), 200);

    await expect(getSecurityPolicy()).rejects.toMatchObject({
      code: 100500,
      message: '系统内部错误',
    });
  });

  it('GET 失败信封保留业务错误码与消息', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);

    await expect(getSecurityPolicy()).rejects.toMatchObject({
      code: 100003,
      message: '无操作权限',
      httpStatus: 403,
    });
  });

  it('PUT 携带幂等键、追踪头、认证令牌与全量 9 项及 version，非重放返回 replay=false', async () => {
    setMemoryToken('memory-token-p08');
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { ...UPDATE_BODY, version: 1 }), 200);
    };

    const result = await updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-01');

    expect(result.replay).toBe(false);
    expect(result.data.version).toBe(1);
    expect(result.data.passwordMinLength).toBe(10);
    expect(calls).toHaveLength(1);
    expect(calls[0].method).toBe('put');
    expect(calls[0].url).toBe('/v1/auth/security-policy');
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-POL-API-01');
    expect(headerOf(calls[0], 'X-Trace-Id')).toBeTruthy();
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer memory-token-p08');
    expect(JSON.parse(String(calls[0].data))).toEqual(UPDATE_BODY);
  });

  it('PUT 响应头 Idempotent-Replay=true 时返回 replay=true 与首次响应数据', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { ...UPDATE_BODY, version: 1 }), 200, {
        'idempotent-replay': 'true',
      });

    const result = await updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-02');

    expect(result.replay).toBe(true);
    expect(result.data.version).toBe(1);
  });

  it('PUT 业务失败抛出对应错误码且不清空输入数据', async () => {
    const message = '安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内';
    apiClient.defaults.adapter = async () => response(envelope(110013, message, null), 400);

    await expect(updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-03')).rejects.toMatchObject({
      code: 110013,
      message,
    });
    await expect(updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-03')).rejects.toBeInstanceOf(SdlcApiError);
  });

  it('PUT 返回 100002 时清理内存令牌并抛出未认证错误', async () => {
    setMemoryToken('memory-token-expiring');
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-04')).rejects.toMatchObject({
      code: 100002,
    });
    expect(getMemoryToken()).toBeNull();
  });

  it('PUT 网络异常抛出 -1 与统一网络错误提示', async () => {
    apiClient.defaults.adapter = async () => {
      throw new Error('network down');
    };

    await expect(updateSecurityPolicy(UPDATE_BODY, 'IDEM-POL-API-05')).rejects.toMatchObject({
      code: -1,
      message: '网络异常，未能完成请求。请检查网络后重试。',
    });
  });
});
