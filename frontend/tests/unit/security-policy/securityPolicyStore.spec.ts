import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient, clearMemoryToken } from '@/api/http';
import { useSecurityPolicyStore } from '@/stores/security-policy';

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
  return { code, message, data, traceId: 'trace-p08-store' };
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

const POLICY_V0 = {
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

describe('安全策略 Pinia store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    clearMemoryToken();
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    clearMemoryToken();
  });

  it('loadPolicy 成功后保存基线与字符串表单、结束加载态且无脏标记', async () => {
    const store = useSecurityPolicyStore();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', POLICY_V0), 200);

    expect(store.initializing).toBe(true);
    const promise = store.loadPolicy();
    expect(store.initializing).toBe(false);
    expect(store.loading).toBe(true);
    await promise;

    expect(store.loading).toBe(false);
    expect(store.errorCode).toBeNull();
    expect(store.policy?.version).toBe(0);
    expect(store.formValues).toEqual({
      passwordMinLength: '8',
      passwordMaxLength: '20',
      passwordRequiredCategories: '3',
      passwordExpireDays: '90',
      sessionIdleMinutes: '30',
      sessionAbsoluteHours: '8',
      captchaExpireMinutes: '5',
      loginFailThreshold: '5',
      loginLockMinutes: '15',
    });
    expect(store.isDirty).toBe(false);
  });

  it('loadPolicy 403 记录错误码并清空策略，isForbidden 为 true', async () => {
    const store = useSecurityPolicyStore();
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);

    await store.loadPolicy();

    expect(store.loading).toBe(false);
    expect(store.errorCode).toBe(100003);
    expect(store.errorMessage).toBe('无操作权限');
    expect(store.policy).toBeNull();
    expect(store.formValues).toBeNull();
    expect(store.isForbidden).toBe(true);
  });

  it('快速连续加载时早发晚到的旧响应不覆盖新结果', async () => {
    const store = useSecurityPolicyStore();
    let resolveFirst: () => void = () => undefined;
    let resolveSecond: () => void = () => undefined;
    let callCount = 0;
    apiClient.defaults.adapter = () => {
      callCount += 1;
      return new Promise((resolve) => {
        if (callCount === 1) {
          resolveFirst = () => resolve(response(envelope(0, 'success', POLICY_V0), 200));
        } else {
          resolveSecond = () =>
            resolve(
              response(
                envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 12, version: 2 }),
                200,
              ),
            );
        }
      });
    };

    const firstPromise = store.loadPolicy();
    const secondPromise = store.loadPolicy();
    resolveSecond();
    await secondPromise;
    resolveFirst();
    await firstPromise;

    expect(store.policy?.passwordMinLength).toBe(12);
    expect(store.policy?.version).toBe(2);
    expect(store.formValues?.passwordMinLength).toBe('12');
    expect(store.loading).toBe(false);
  });

  it('updateField 更新输入并标记脏，save 提交全量请求、更新基线与版本', async () => {
    const store = useSecurityPolicyStore();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method === 'put') {
        const payload = JSON.parse(String(config.data)) as Record<string, number>;
        return response(envelope(0, 'success', { ...POLICY_V0, ...payload, version: 1 }), 200);
      }
      return response(envelope(0, 'success', POLICY_V0), 200);
    };
    await store.loadPolicy();

    store.updateField('passwordMinLength', '10');
    store.updateField('captchaExpireMinutes', '3');
    expect(store.isDirty).toBe(true);
    expect(store.formValues?.passwordMinLength).toBe('10');

    const result = await store.save();

    expect(result.replay).toBe(false);
    expect(store.submitting).toBe(false);
    expect(store.pendingSave).toBeNull();
    expect(store.isDirty).toBe(false);
    expect(store.policy?.version).toBe(1);
    expect(store.policy?.passwordMinLength).toBe(10);
    expect(store.formValues?.passwordMinLength).toBe('10');
    const putCall = calls.find((call) => call.method === 'put');
    expect(putCall).toBeDefined();
    expect(headerOf(putCall!, 'Idempotency-Key')).toBeTruthy();
    expect(JSON.parse(String(putCall!.data))).toEqual({
      passwordMinLength: 10,
      passwordMaxLength: 20,
      passwordRequiredCategories: 3,
      passwordExpireDays: 90,
      sessionIdleMinutes: 30,
      sessionAbsoluteHours: 8,
      captchaExpireMinutes: 3,
      loginFailThreshold: 5,
      loginLockMinutes: 15,
      version: 0,
    });
  });

  it('网络失败保留输入与 pendingSave，retrySave 复用同一幂等键并成功更新基线', async () => {
    const store = useSecurityPolicyStore();
    const putKeys: string[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        putKeys.push(headerOf(config, 'Idempotency-Key') ?? '');
        if (putKeys.length === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 10, version: 1 }), 200);
      }
      return response(envelope(0, 'success', POLICY_V0), 200);
    };
    await store.loadPolicy();
    store.updateField('passwordMinLength', '10');

    await expect(store.save()).rejects.toMatchObject({ code: -1 });
    expect(store.pendingSave).not.toBeNull();
    expect(store.formValues?.passwordMinLength).toBe('10');
    expect(store.isDirty).toBe(true);
    expect(store.submitting).toBe(false);
    const firstKey = store.pendingSave!.idempotencyKey;

    const result = await store.retrySave();

    expect(putKeys).toEqual([firstKey, firstKey]);
    expect(result.replay).toBe(false);
    expect(store.pendingSave).toBeNull();
    expect(store.policy?.version).toBe(1);
    expect(store.policy?.passwordMinLength).toBe(10);
    expect(store.isDirty).toBe(false);
  });

  it('网络失败后未修改输入直接再次 save 复用同一 pendingSave 幂等键', async () => {
    const store = useSecurityPolicyStore();
    const putKeys: string[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        putKeys.push(headerOf(config, 'Idempotency-Key') ?? '');
        if (putKeys.length === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 10, version: 1 }), 200);
      }
      return response(envelope(0, 'success', POLICY_V0), 200);
    };
    await store.loadPolicy();
    store.updateField('passwordMinLength', '10');

    await expect(store.save()).rejects.toMatchObject({ code: -1 });
    expect(store.pendingSave).not.toBeNull();
    const firstKey = store.pendingSave!.idempotencyKey;
    const result = await store.save();

    expect(putKeys).toEqual([firstKey, firstKey]);
    expect(result.replay).toBe(false);
    expect(store.pendingSave).toBeNull();
    expect(store.policy?.version).toBe(1);
    expect(store.isDirty).toBe(false);
  });

  it('网络失败后修改输入会清除旧 pendingSave，新保存使用新的幂等键', async () => {
    const store = useSecurityPolicyStore();
    const putKeys: string[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        putKeys.push(headerOf(config, 'Idempotency-Key') ?? '');
        if (putKeys.length === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 11, version: 1 }), 200);
      }
      return response(envelope(0, 'success', POLICY_V0), 200);
    };
    await store.loadPolicy();
    store.updateField('passwordMinLength', '10');
    await expect(store.save()).rejects.toMatchObject({ code: -1 });
    const firstKey = putKeys[0];

    store.updateField('passwordMinLength', '11');
    expect(store.pendingSave).toBeNull();
    await store.save();

    expect(putKeys).toHaveLength(2);
    expect(putKeys[1]).not.toBe(firstKey);
    expect(store.policy?.passwordMinLength).toBe(11);
  });

  it('业务失败（110013）清理 pendingSave 但保留用户输入', async () => {
    const store = useSecurityPolicyStore();
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        return response(
          envelope(110013, '安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内', null),
          400,
        );
      }
      return response(envelope(0, 'success', POLICY_V0), 200);
    };
    await store.loadPolicy();
    store.updateField('passwordExpireDays', '0');

    await expect(store.save()).rejects.toMatchObject({ code: 110013 });

    expect(store.pendingSave).toBeNull();
    expect(store.formValues?.passwordExpireDays).toBe('0');
    expect(store.isDirty).toBe(true);
  });

  it('refreshPolicy 重新读取最新策略并回填表单与版本（100005 刷新数据）', async () => {
    const store = useSecurityPolicyStore();
    let getCount = 0;
    apiClient.defaults.adapter = async () => {
      getCount += 1;
      if (getCount === 1) {
        return response(envelope(0, 'success', POLICY_V0), 200);
      }
      return response(
        envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 12, version: 2 }),
        200,
      );
    };
    await store.loadPolicy();
    store.updateField('passwordMinLength', '10');

    await store.refreshPolicy();

    expect(store.policy?.version).toBe(2);
    expect(store.policy?.passwordMinLength).toBe(12);
    expect(store.formValues?.passwordMinLength).toBe('12');
    expect(store.isDirty).toBe(false);
  });
});
