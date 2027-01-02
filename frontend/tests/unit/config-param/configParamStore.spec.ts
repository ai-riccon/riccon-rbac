import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useConfigParamStore } from '@/stores/config-param';

function response(data: unknown, status: number): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: {} as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-param-store' };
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

const PARAM = {
  paramId: '12',
  paramCode: 'sys.upload.limit',
  paramName: '上传限制',
  paramValue: '10',
  enableStatus: 'ENABLED',
  remark: '',
  version: 0,
};

describe('参数管理状态模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载列表携带筛选与分页并忽略乱序旧响应', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const store = useConfigParamStore();
    let resolveFirst: () => void = () => undefined;
    let callCount = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      callCount += 1;
      if (callCount === 1) {
        await new Promise<void>((resolve) => {
          resolveFirst = resolve;
        });
        return response(envelope(0, 'success', { total: 1, list: [PARAM] }), 200);
      }
      return response(envelope(0, 'success', {
        total: 1,
        list: [{ ...PARAM, paramValue: '99' }],
      }), 200);
    };

    store.setFilters({ paramName: ' 上传限制 ', paramCode: '', enableStatus: 'ENABLED' });
    const first = store.loadParams();
    store.setFilters({ paramName: '上传限制', enableStatus: 'ALL' });
    await store.loadParams();
    resolveFirst();
    await first;

    expect(store.list[0].paramValue).toBe('99');
    expect(store.total).toBe(1);
    expect(store.loading).toBe(false);
  });

  it('筛选与分页更新请求参数，清除筛选恢复默认', async () => {
    setActivePinia(createPinia());
    const store = useConfigParamStore();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    store.setFilters({ paramCode: 'sys.upload.limit', enableStatus: 'DISABLED' });
    store.setPageNum(3);
    store.setPageSize(50);
    await store.loadParams();
    expect(calls[0].params).toEqual({
      paramCode: 'sys.upload.limit',
      enableStatus: 'DISABLED',
      pageNum: 1,
      pageSize: 50,
    });
    store.clearFilters();
    expect(store.filters).toEqual({ paramName: '', paramCode: '', enableStatus: 'ALL' });
  });

  it('网络失败保留待重试写操作并在重试时复用同一幂等键', async () => {
    setActivePinia(createPinia());
    const store = useConfigParamStore();
    const keys: string[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      attempt += 1;
      keys.push(headerOf(config, 'Idempotency-Key') ?? '');
      if (attempt === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', { paramId: '20', version: 0 }), 200);
    };
    await expect(store.createParam({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
    })).rejects.toMatchObject({ code: -1 });
    expect(store.hasPendingWrite).toBe(true);
    const retried = await store.retryPendingWrite();
    expect(retried.type).toBe('createParam');
    expect(keys[0]).toBeTruthy();
    expect(keys[1]).toBe(keys[0]);
    expect(store.hasPendingWrite).toBe(false);
  });

  it('业务冲突失败清除待重试写操作', async () => {
    setActivePinia(createPinia());
    const store = useConfigParamStore();
    apiClient.defaults.adapter = async () => response(envelope(160009, '参数编码已存在', null), 409);
    await expect(store.createParam({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
    })).rejects.toMatchObject({ code: 160009 });
    expect(store.hasPendingWrite).toBe(false);
  });

  it('记录列表错误码与消息', async () => {
    setActivePinia(createPinia());
    const store = useConfigParamStore();
    apiClient.defaults.adapter = async () => response(envelope(100003, '无操作权限', null), 403);
    await store.loadParams();
    expect(store.errorCode).toBe(100003);
    expect(store.errorMessage).toBe('无操作权限');
    expect(store.isForbidden).toBe(true);
  });
});
