import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { z } from 'zod';

import {
  BusinessError,
  HTTP_TIMEOUT_MS,
  apiClient,
  clearMemoryToken,
  createIdempotencyKey,
  getMemoryToken,
  isBusinessError,
  request,
  resolveTimeoutMs,
  setMemoryToken,
  setUnauthorizedHandler,
} from '@/api/http';

function envelope(code: number, message: string, data: unknown, traceId = 'trace-1') {
  return { code, message, data, traceId };
}

function installAdapter(
  handler: (config: AxiosRequestConfig) => Promise<AxiosResponse> | AxiosResponse,
): void {
  apiClient.defaults.adapter = async (config) => {
    const result = await handler(config);
    return {
      ...result,
      statusText: '',
      headers: result.headers ?? {},
      config,
    } as AxiosResponse;
  };
}

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function headerValue(config: AxiosRequestConfig, name: string): unknown {
  const headers = config.headers as Record<string, unknown> | undefined;
  if (!headers) return undefined;
  const getter = (headers as { get?: (key: string) => unknown }).get;
  if (typeof getter === 'function') return getter.call(headers, name);
  return headers[name] ?? headers[name.toLowerCase()];
}

describe('http 统一请求模块', () => {
  afterEach(() => {
    clearMemoryToken();
    setUnauthorizedHandler(null);
    apiClient.defaults.adapter = undefined;
    vi.unstubAllEnvs();
    vi.resetModules();
  });

  it('成功信封校验后返回 data 且超时配置为 15000 毫秒', async () => {
    installAdapter((config) => {
      expect(config.timeout).toBe(HTTP_TIMEOUT_MS);
      return response(envelope(0, 'success', { value: 'ok' }), 200);
    });

    const result = await request<{ value: string }>(
      { method: 'GET', url: '/v1/test' },
      z.object({ value: z.string() }),
    );

    expect(result).toEqual({ value: 'ok' });
    expect(HTTP_TIMEOUT_MS).toBe(15000);
  });

  it('非零业务码抛出携带 code/message/traceId 的 BusinessError', async () => {
    installAdapter(() => response(envelope(110002, '账号或密码错误', null, 'trace-err'), 401));

    await expect(
      request({ method: 'POST', url: '/v1/auth/login', data: {} }, z.object({})),
    ).rejects.toSatisfy((error: unknown) => {
      expect(isBusinessError(error)).toBe(true);
      const businessError = error as BusinessError;
      expect(businessError.code).toBe(110002);
      expect(businessError.message).toBe('账号或密码错误');
      expect(businessError.traceId).toBe('trace-err');
      return true;
    });
  });

  it('内存令牌注入 Authorization 请求头且不写入浏览器持久存储', async () => {
    setMemoryToken('memory-token-value');
    let capturedHeader: unknown = null;
    installAdapter((config) => {
      capturedHeader = headerValue(config, 'Authorization');
      return response(envelope(0, 'success', { ok: true }), 200);
    });

    await request({ method: 'GET', url: '/v1/test' }, z.object({ ok: z.boolean() }));

    expect(capturedHeader).toBe('Bearer memory-token-value');
    expect(getMemoryToken()).toBe('memory-token-value');
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
    expect(document.cookie).toBe('');
  });

  it('100002 响应清空内存令牌并抛出业务异常', async () => {
    setMemoryToken('expired-token');
    installAdapter(() => response(envelope(100002, '未认证或凭证已过期', null), 401));

    await expect(request({ method: 'GET', url: '/v1/test' }, z.object({}))).rejects.toBeInstanceOf(
      BusinessError,
    );
    expect(getMemoryToken()).toBeNull();
  });

  it('网络异常转换为可读 BusinessError', async () => {
    installAdapter(() => Promise.reject(new Error('Network Error')));

    await expect(request({ method: 'POST', url: '/v1/auth/login', data: {} }, z.object({}))).rejects.toSatisfy(
      (error: unknown) => {
        expect(error).toBeInstanceOf(BusinessError);
        expect((error as BusinessError).code).toBe(-1);
        expect((error as BusinessError).message).toBe('网络异常，未能完成请求。请检查网络后重试。');
        return true;
      },
    );
  });

  it('响应信封结构非法时抛出 100500 业务异常', async () => {
    installAdapter(() => response({ code: '0', message: 'success', data: {}, traceId: 't' }, 200));

    await expect(request({ method: 'GET', url: '/v1/test' }, z.object({}))).rejects.toSatisfy(
      (error: unknown) => {
        expect(error).toBeInstanceOf(BusinessError);
        expect((error as BusinessError).code).toBe(100500);
        return true;
      },
    );
  });

  it('按模板规则拒绝前导零/非六位业务码与空 traceId 的信封', async () => {
    installAdapter(() => response(envelope(10001, 'invalid', {}, 'trace-1'), 200));
    await expect(request({ method: 'GET', url: '/v1/test' }, z.object({}))).rejects.toSatisfy(
      (error: unknown) => isBusinessError(error) && error.code === 100500,
    );

    installAdapter(() => response(envelope(0, 'success', {}, ''), 200));
    await expect(request({ method: 'GET', url: '/v1/test' }, z.object({}))).rejects.toSatisfy(
      (error: unknown) => isBusinessError(error) && error.code === 100500,
    );
  });

  it('X-Trace-Id 自动生成透传，显式传入时保持原值并回填业务异常 traceId', async () => {
    let generatedTrace: unknown;
    installAdapter((config) => {
      generatedTrace = headerValue(config, 'X-Trace-Id');
      return response(envelope(0, 'success', { ok: true }, 'trace-response'), 200);
    });
    await request({ method: 'GET', url: '/v1/test' }, z.object({ ok: z.boolean() }));
    expect(typeof generatedTrace).toBe('string');
    expect(String(generatedTrace)).not.toHaveLength(0);

    let explicitTrace: unknown;
    installAdapter((config) => {
      explicitTrace = headerValue(config, 'X-Trace-Id');
      return response(envelope(110002, '账号或密码错误', null, 'trace-explicit'), 401);
    });
    await expect(
      request({ method: 'GET', url: '/v1/test', traceId: 'trace-explicit' }, z.object({})),
    ).rejects.toSatisfy((error: unknown) => {
      expect(isBusinessError(error)).toBe(true);
      expect((error as BusinessError).traceId).toBe('trace-explicit');
      return true;
    });
    expect(explicitTrace).toBe('trace-explicit');
  });

  it('非豁免写请求自动注入 Idempotency-Key，同一业务重试复用调用方提供的键', async () => {
    const capturedKeys: unknown[] = [];
    installAdapter((config) => {
      capturedKeys.push(headerValue(config, 'Idempotency-Key'));
      return response(envelope(0, 'success', { ok: true }), 200);
    });

    await request({ method: 'POST', url: '/v1/roles', data: { roleName: 'a' } }, z.object({ ok: z.boolean() }));
    expect(typeof capturedKeys[0]).toBe('string');
    expect(String(capturedKeys[0]).length).toBeGreaterThanOrEqual(8);

    const retryKey = createIdempotencyKey();
    await request({ method: 'PUT', url: '/v1/roles/1', idempotencyKey: retryKey }, z.object({ ok: z.boolean() }));
    await request({ method: 'PUT', url: '/v1/roles/1', idempotencyKey: retryKey }, z.object({ ok: z.boolean() }));
    expect(capturedKeys[1]).toBe(retryKey);
    expect(capturedKeys[2]).toBe(retryKey);
  });

  it('登录与验证码豁免路径不注入 Idempotency-Key，显式传入请求头时保留', async () => {
    const capturedKeys: unknown[] = [];
    installAdapter((config) => {
      capturedKeys.push(headerValue(config, 'Idempotency-Key'));
      return response(envelope(0, 'success', { ok: true }), 200);
    });

    await request({ method: 'POST', url: '/v1/auth/captcha' }, z.object({ ok: z.boolean() }));
    await request({ method: 'POST', url: '/v1/auth/login', data: {} }, z.object({ ok: z.boolean() }));
    expect(capturedKeys[0]).toBeUndefined();
    expect(capturedKeys[1]).toBeUndefined();

    await request(
      { method: 'POST', url: '/v1/auth/logout', headers: { 'Idempotency-Key': 'explicit-logout-key' } },
      z.object({ ok: z.boolean() }),
    );
    expect(capturedKeys[2]).toBe('explicit-logout-key');
  });

  it('超时时间通过环境变量配置管理且非法值回退默认 15000 毫秒', async () => {
    expect(resolveTimeoutMs(undefined)).toBe(15000);
    expect(resolveTimeoutMs('')).toBe(15000);
    expect(resolveTimeoutMs('not-a-number')).toBe(15000);
    expect(resolveTimeoutMs('4321')).toBe(4321);

    vi.stubEnv('VITE_API_TIMEOUT_MS', '4321');
    vi.resetModules();
    const configured = await import('@/api/http');
    expect(configured.HTTP_TIMEOUT_MS).toBe(4321);
    expect(configured.apiClient.defaults.timeout).toBe(4321);
  });

  it('100002 响应通知已注册的未认证处理器并携带业务异常', async () => {
    const handled: Array<{ code: number; traceId: string }> = [];
    setUnauthorizedHandler((error) => handled.push({ code: error.code, traceId: error.traceId }));
    installAdapter(() => response(envelope(100002, '未认证或凭证已过期', null, 'trace-unauth'), 401));

    await expect(request({ method: 'GET', url: '/v1/test' }, z.object({}))).rejects.toSatisfy(
      (error: unknown) => isBusinessError(error) && error.code === 100002,
    );
    expect(handled).toEqual([{ code: 100002, traceId: 'trace-unauth' }]);
  });
});
