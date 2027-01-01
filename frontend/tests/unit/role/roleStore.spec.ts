import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import type { RoleItem } from '@/api/role';
import { useRoleStore } from '@/stores/role';
import { ROLE_PERMISSION_SUCCESS_MESSAGE } from '@/views/role/roleFormat';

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
  return { code, message, data, traceId: 'trace-role-store' };
}

const role: RoleItem = {
  roleId: '1',
  roleName: '审计管理员',
  roleCode: 'AUDITOR',
  enableStatus: 'ENABLED',
  dataScopeType: 'SELF',
  customDeptIds: [],
  remark: '',
  isBuiltin: false,
  userCount: 0,
  version: 0,
};

describe('角色 store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载角色列表按筛选分页并防止过期响应覆盖', async () => {
    const calls: AxiosRequestConfig[] = [];
    let releaseFirst: () => void = () => undefined;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (calls.length === 1) {
        await new Promise<void>((resolve) => { releaseFirst = resolve; });
        return response(envelope(0, 'success', { total: 2, list: [role] }), 200);
      }
      return response(envelope(0, 'success', { total: 1, list: [{ ...role, roleId: '2', roleName: '运营' }] }), 200);
    };
    const store = useRoleStore();

    const first = store.loadRoles();
    store.setFilters({ roleName: '运营' });
    const second = store.loadRoles();
    await second;
    releaseFirst();
    await first;

    expect(calls[0].params).toEqual({ pageNum: 1, pageSize: 20 });
    expect(calls[1].params).toEqual({ roleName: '运营', pageNum: 1, pageSize: 20 });
    expect(store.list).toHaveLength(1);
    expect(store.list[0].roleName).toBe('运营');
    expect(store.total).toBe(1);
    expect(store.initializing).toBe(false);
    expect(store.loading).toBe(false);
  });

  it('加载详情并保留错误码', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const store = useRoleStore();

    await expect(store.loadRoleDetail('1')).rejects.toMatchObject({ code: 100003 });
    expect(store.detailErrorCode).toBe(100003);
    expect(store.detail).toBeNull();
  });

  it('网络失败保留待重试幂等键，重试复用同键且成功更新详情与清除待重试', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (calls.length === 1) {
        throw new Error('network down');
      }
      return response(envelope(0, 'success', { roleId: '1', version: 1 }), 200);
    };
    const store = useRoleStore();
    store.detail = { ...role, permissionItems: [] };

    await expect(store.assignRoleMenus('1', { menuIds: ['5'], version: 0 })).rejects.toMatchObject({ code: -1 });
    const pending = store.pendingWrite;
    expect(pending?.type).toBe('assignMenus');
    const retried = await store.retryPendingWrite();

    expect(retried.type).toBe('assignMenus');
    expect(calls).toHaveLength(2);
    const key1 = (calls[0].headers as Record<string, string>)['Idempotency-Key'];
    const key2 = (calls[1].headers as Record<string, string>)['Idempotency-Key'];
    expect(key1).toBeTruthy();
    expect(key2).toBe(key1);
    expect(store.detail?.version).toBe(1);
    expect(store.pendingWrite).toBeNull();
    expect(ROLE_PERMISSION_SUCCESS_MESSAGE).toContain('立即生效');
  });

  it('详情加载忽略过期响应', async () => {
    let releaseFirst: () => void = () => undefined;
    let detailCalls = 0;
    apiClient.defaults.adapter = async () => {
      detailCalls += 1;
      if (detailCalls === 1) {
        await new Promise<void>((resolve) => { releaseFirst = resolve; });
        return response(envelope(0, 'success', {
          ...role, roleId: '1', roleName: '旧角色', permissionItems: [],
        }), 200);
      }
      return response(envelope(0, 'success', {
        ...role, roleId: '2', roleName: '新角色', permissionItems: [],
      }), 200);
    };
    const store = useRoleStore();
    const first = store.loadRoleDetail('1');
    const second = store.loadRoleDetail('2');
    await second;
    releaseFirst();
    await first;
    expect(store.detail?.roleId).toBe('2');
    expect(store.detail?.roleName).toBe('新角色');
  });

  it('业务错误不保留待重试且透传重放标记', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(130009, '仅可分配生效状态的权限项', null), 400);
    const store = useRoleStore();

    await expect(store.assignRoleMenus('1', { menuIds: ['9'], version: 0 })).rejects.toMatchObject({ code: 130009 });
    expect(store.pendingWrite).toBeNull();
  });
});
