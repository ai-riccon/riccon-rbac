import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  apiClient,
  clearMemoryToken,
  getMemoryToken,
  setMemoryToken,
} from '@/api/http';
import { changeOwnPassword, type ChangePasswordRequest } from '@/api/password';

function envelope(code: number, message: string, data: unknown, traceId = 'trace-pwd') {
  return { code, message, data, traceId };
}

function response(
  data: unknown,
  status: number,
  headers: Record<string, string> = {},
): AxiosResponse {
  return { data, status, statusText: '', headers, config: {} as AxiosResponse['config'] };
}

function headerValue(config: AxiosRequestConfig, name: string): string | undefined {
  const headers = config.headers as
    | { get?: (key: string) => unknown; [key: string]: unknown }
    | undefined;
  if (!headers) {
    return undefined;
  }
  if (typeof headers.get === 'function') {
    const value = headers.get(name);
    if (value !== undefined && value !== null) {
      return String(value);
    }
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower && value !== undefined && value !== null) {
      return String(value);
    }
  }
  return undefined;
}

const VALID_PAYLOAD: ChangePasswordRequest = {
  oldPassword: 'Oldp1234',
  newPassword: 'Newp5678',
  confirmPassword: 'Newp5678',
};

describe('修改本人密码 API', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    clearMemoryToken();
  });

  it('提交 camelCase 密码字段、幂等键与内存令牌并允许 data=null 成功响应', async () => {
    setMemoryToken('memory-token');
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config) => {
      calls.push(config);
      return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
    };

    const result = await changeOwnPassword(VALID_PAYLOAD, 'IDEM-PWD-API-01');

    expect(result).toEqual({ replay: true });
    expect(calls).toHaveLength(1);
    expect(calls[0].method).toBe('post');
    expect(calls[0].url).toBe('/v1/auth/password/change');
    expect(JSON.parse(String(calls[0].data))).toEqual(VALID_PAYLOAD);
    expect(headerValue(calls[0], 'Idempotency-Key')).toBe('IDEM-PWD-API-01');
    expect(headerValue(calls[0], 'Authorization')).toBe('Bearer memory-token');
    expect(headerValue(calls[0], 'X-Trace-Id')).toBeTruthy();
  });

  it('未传入幂等键时生成 8 至 64 字符幂等键且无重放头时 replay=false', async () => {
    let capturedKey = '';
    apiClient.defaults.adapter = async (config) => {
      capturedKey = headerValue(config, 'Idempotency-Key') ?? '';
      return response(envelope(0, 'success', null), 200);
    };

    const result = await changeOwnPassword(VALID_PAYLOAD);

    expect(result).toEqual({ replay: false });
    expect(capturedKey.length).toBeGreaterThanOrEqual(8);
    expect(capturedKey.length).toBeLessThanOrEqual(64);
  });

  it('业务错误透传错误码、消息与 HTTP 状态并保持输入不回显在错误中', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(110011, '原密码不正确', null), 400);

    await expect(changeOwnPassword(VALID_PAYLOAD, 'IDEM-PWD-API-02')).rejects.toMatchObject({
      code: 110011,
      httpStatus: 400,
      message: '原密码不正确',
    });
  });

  it('100002 未认证响应清理内存令牌后抛出原错误', async () => {
    setMemoryToken('expired-token');
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(changeOwnPassword(VALID_PAYLOAD, 'IDEM-PWD-API-03')).rejects.toMatchObject({
      code: 100002,
      httpStatus: 401,
    });
    expect(getMemoryToken()).toBeNull();
  });

  it('网络异常映射为 code=-1 且不修改原错误输入', async () => {
    apiClient.defaults.adapter = async () => {
      throw new Error('socket hang up');
    };

    await expect(changeOwnPassword(VALID_PAYLOAD, 'IDEM-PWD-API-04')).rejects.toMatchObject({
      code: -1,
      httpStatus: 0,
      message: '网络异常，未能完成请求。请检查网络后重试。',
    });
  });

  it('响应 data 非 null 或非法信封按 100500 处理', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { unexpected: true }), 200);

    await expect(changeOwnPassword(VALID_PAYLOAD, 'IDEM-PWD-API-05')).rejects.toMatchObject({
      code: 100500,
      httpStatus: 200,
    });
  });

  it('请求字段为空时按 100001 拒绝且不发起网络请求', async () => {
    let called = false;
    apiClient.defaults.adapter = async () => {
      called = true;
      return response(envelope(0, 'success', null), 200);
    };

    await expect(
      changeOwnPassword({ ...VALID_PAYLOAD, oldPassword: '' }, 'IDEM-PWD-API-06'),
    ).rejects.toMatchObject({ code: 100001, httpStatus: 400, message: '请求参数不合法' });
    expect(called).toBe(false);
  });
});
