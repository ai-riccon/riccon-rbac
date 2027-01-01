import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useUserStore } from '@/stores/user';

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
  return { code, message, data, traceId: 'trace-user-store' };
}

const sample = {
  userId: '3',
  loginAccount: 't***3',
  realName: '测**',
  deptId: '1',
  deptName: '根部门',
  roles: [{ roleId: '2', roleName: '运营' }],
  enableStatus: 'ENABLED' as const,
  isInitialAdmin: false,
  version: 1,
  createTime: '2027-01-01T10:00:00+08:00',
  updateTime: '2027-01-01T10:00:00+08:00',
};

describe('用户管理状态仓库', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载列表并传递筛选与分页参数，403 标记无权限', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [sample] }), 200);
    };
    const store = useUserStore();
    store.setFilters({ loginAccount: 'test', enableStatus: 'ENABLED' });
    await store.loadUsers();
    expect(store.list).toHaveLength(1);
    expect(store.total).toBe(1);
    expect(calls[0].params).toEqual({ loginAccount: 'test', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20 });

    apiClient.defaults.adapter = async () => response(envelope(100003, '无操作权限', null), 403);
    await store.loadUsers();
    expect(store.isForbidden).toBe(true);
  });

  it('写操作网络失败保留同一幂等键重试，成功后更新行版本', async () => {
    const calls: AxiosRequestConfig[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      attempt += 1;
      if (attempt === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', { userId: '3', enableStatus: 'DISABLED', version: 2 }), 200);
    };
    const store = useUserStore();
    store.list = [sample];
    await expect(store.updateUserStatus('3', { enableStatus: 'DISABLED', version: 1 })).rejects.toThrow();
    expect(store.hasPendingWriteRetry).toBe(true);
    const retry = await store.retryPendingWrite();
    expect(retry.result.data).toMatchObject({ enableStatus: 'DISABLED', version: 2 });
    expect(calls[0].headers?.['Idempotency-Key'] || (calls[0].headers as Record<string, string>)['Idempotency-Key'])
      .toBe(calls[1].headers?.['Idempotency-Key'] || (calls[1].headers as Record<string, string>)['Idempotency-Key']);
    expect(store.list[0].version).toBe(2);
    expect(store.list[0].enableStatus).toBe('DISABLED');
    expect(store.pendingWrite).toBeNull();
  });
});
