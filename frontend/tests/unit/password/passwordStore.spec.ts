import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient, clearMemoryToken } from '@/api/http';
import { usePasswordStore } from '@/stores/password';

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-store' };
}

function response(
  data: unknown,
  status: number,
  headers: Record<string, string> = {},
): AxiosResponse {
  return { data, status, statusText: '', headers, config: {} as AxiosResponse['config'] };
}

function headerValue(config: AxiosRequestConfig, name: string): string {
  const headers = config.headers as
    | { get?: (key: string) => unknown; [key: string]: unknown }
    | undefined;
  if (headers && typeof headers.get === 'function') {
    const value = headers.get(name);
    if (value !== undefined && value !== null) {
      return String(value);
    }
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers ?? {})) {
    if (key.toLowerCase() === lower && value !== undefined && value !== null) {
      return String(value);
    }
  }
  return '';
}

const PAYLOAD = {
  oldPassword: 'Oldp1234',
  newPassword: 'Newp5678',
  confirmPassword: 'Newp5678',
};

describe('修改密码 Store', () => {
  let store: ReturnType<typeof usePasswordStore>;

  beforeEach(() => {
    setActivePinia(createPinia());
    store = usePasswordStore();
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    clearMemoryToken();
  });

  it('初始状态为空表单且更新字段与清理敏感输入生效', () => {
    expect(store.form).toEqual({ oldPassword: '', newPassword: '', confirmPassword: '' });
    expect(store.submitting).toBe(false);
    expect(store.pendingChange).toBeNull();
    expect(store.lastResult).toBe('idle');

    store.setField('oldPassword', 'Oldp1234');
    store.setField('newPassword', 'Newp5678');
    store.setField('confirmPassword', 'Newp5678');
    expect(store.form).toEqual(PAYLOAD);
    expect(store.hasPendingRetry).toBe(false);

    store.clearSensitive();
    expect(store.form).toEqual({ oldPassword: '', newPassword: '', confirmPassword: '' });
  });

  it('提交成功记录 success 结果并清理待重试幂等状态', async () => {
    const keys: string[] = [];
    apiClient.defaults.adapter = async (config) => {
      keys.push(headerValue(config, 'Idempotency-Key'));
      return response(envelope(0, 'success', null), 200);
    };

    const result = await store.submit(PAYLOAD);

    expect(result.replay).toBe(false);
    expect(store.lastResult).toBe('success');
    expect(store.pendingChange).toBeNull();
    expect(store.submitting).toBe(false);
    expect(store.errorCode).toBeNull();
    expect(keys).toHaveLength(1);
    expect(keys[0].length).toBeGreaterThanOrEqual(8);
  });

  it('幂等重放响应记录 replay 结果且不重复发送请求', async () => {
    let calls = 0;
    apiClient.defaults.adapter = async () => {
      calls += 1;
      return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
    };

    const result = await store.submit(PAYLOAD);

    expect(result.replay).toBe(true);
    expect(store.lastResult).toBe('replay');
    expect(store.errorCode).toBeNull();
    expect(calls).toBe(1);
  });

  it('网络失败保留待重试请求且同一载荷重试复用同一幂等键', async () => {
    const keys: string[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config) => {
      attempt += 1;
      keys.push(headerValue(config, 'Idempotency-Key'));
      if (attempt === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', null), 200);
    };

    await expect(store.submit(PAYLOAD)).rejects.toMatchObject({ code: -1 });
    expect(store.pendingChange).not.toBeNull();
    expect(store.hasPendingRetry).toBe(true);
    expect(store.errorCode).toBe(-1);
    expect(store.errorMessage).toBe('网络异常，未能完成请求。请检查网络后重试。');
    expect(store.submitting).toBe(false);

    const result = await store.submit(PAYLOAD);
    expect(result.replay).toBe(false);
    expect(store.pendingChange).toBeNull();
    expect(store.errorCode).toBeNull();
    expect(keys).toHaveLength(2);
    expect(keys[1]).toBe(keys[0]);
  });

  it('业务错误清理待重试状态且下一次提交生成新的幂等键', async () => {
    const keys: string[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config) => {
      attempt += 1;
      keys.push(headerValue(config, 'Idempotency-Key'));
      if (attempt === 1) {
        return response(envelope(110011, '原密码不正确', null), 400);
      }
      return response(envelope(0, 'success', null), 200);
    };

    await expect(store.submit(PAYLOAD)).rejects.toMatchObject({ code: 110011 });
    expect(store.pendingChange).toBeNull();
    expect(store.hasPendingRetry).toBe(false);
    expect(store.errorCode).toBe(110011);
    expect(store.errorMessage).toBe('原密码不正确');

    await store.submit(PAYLOAD);
    expect(keys).toHaveLength(2);
    expect(keys[1]).not.toBe(keys[0]);
  });

  it('网络失败后修改载荷不视为同一重试，提交生成新幂等键', async () => {
    const keys: string[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config) => {
      attempt += 1;
      keys.push(headerValue(config, 'Idempotency-Key'));
      if (attempt === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', null), 200);
    };

    await expect(store.submit(PAYLOAD)).rejects.toMatchObject({ code: -1 });
    store.setField('newPassword', 'Newp9999');
    store.setField('confirmPassword', 'Newp9999');
    expect(store.hasPendingRetry).toBe(false);

    await store.submit({ ...PAYLOAD, newPassword: 'Newp9999', confirmPassword: 'Newp9999' });
    expect(keys).toHaveLength(2);
    expect(keys[1]).not.toBe(keys[0]);
  });

  it('非业务异常按网络错误记录且提交态在结束后复位', async () => {
    apiClient.defaults.adapter = async () => {
      throw new TypeError('unexpected adapter failure');
    };

    await expect(store.submit(PAYLOAD)).rejects.toMatchObject({ code: -1 });
    expect(store.submitting).toBe(false);
    expect(store.errorCode).toBe(-1);
    expect(store.lastResult).toBe('idle');
  });
});
