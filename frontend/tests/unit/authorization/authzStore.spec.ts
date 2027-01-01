import type { AxiosRequestConfig } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import { authzAdapter, envelope, menuNode, response } from './testHelpers';

describe('授权状态 store', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('实时刷新权限标识集合与可见菜单并计算首个可见叶子菜单', async () => {
    let menuCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/authz/permissions') {
        return response(envelope(0, 'success', { permissionCodes: menuCalls === 0 ? ['sys:user:list'] : ['sys:role:list'] }));
      }
      menuCalls += 1;
      return response(envelope(0, 'success', {
        menus: [
          menuNode({ menuId: '1', menuName: '用户管理', permissionCode: 'sys:user:list' }),
          menuNode({ menuId: '2', menuName: '角色管理', permissionCode: 'sys:role:list' }),
        ],
      }));
    };
    const store = useAuthzStore();

    expect(store.loaded).toBe(false);
    expect(await store.refresh()).toBe(true);
    expect(store.loaded).toBe(true);
    expect(store.loading).toBe(false);
    expect(store.errorCode).toBeNull();
    expect(store.hasPermission('sys:user:list')).toBe(true);
    expect(store.hasPermission('sys:role:list')).toBe(false);
    expect(store.firstVisibleLeafRoute).toBe('/users');

    expect(await store.refresh()).toBe(true);
    expect(store.hasPermission('sys:user:list')).toBe(false);
    expect(store.hasPermission('sys:role:list')).toBe(true);
    expect(store.firstVisibleLeafRoute).toBe('/roles');
  });

  it('刷新失败时清空权限与菜单并按默认拒绝记录错误码', async () => {
    const store = useAuthzStore();
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:user:list'],
      menus: [menuNode({ menuId: '1', permissionCode: 'sys:user:list' })],
    });
    expect(await store.refresh()).toBe(true);
    expect(store.hasPermission('sys:user:list')).toBe(true);

    apiClient.defaults.adapter = async () => response(envelope(100500, '系统内部错误', null), 500);
    expect(await store.refresh()).toBe(false);
    expect(store.loaded).toBe(false);
    expect(store.permissionCodes).toEqual([]);
    expect(store.menus).toEqual([]);
    expect(store.errorCode).toBe(100500);
    expect(store.errorMessage).toBe('系统内部错误');
    expect(store.hasPermission('sys:user:list')).toBe(false);
    expect(store.firstVisibleLeafRoute).toBeNull();
  });

  it('维护最近可用路由、缺失权限与重置清理内存授权状态', async () => {
    const store = useAuthzStore();
    store.recordAvailableRoute('/login');
    store.recordAvailableRoute('/password?reason=expired');
    store.recordAvailableRoute('/forbidden');
    store.recordAvailableRoute('/');
    expect(store.lastAvailableRoute).toBeNull();
    store.recordAvailableRoute('/users?page=2');
    expect(store.lastAvailableRoute).toBe('/users?page=2');

    store.recordDeniedPermission('sys:user:list');
    expect(store.missingPermission).toBe('sys:user:list');
    store.clearDeniedPermission();
    expect(store.missingPermission).toBeNull();

    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:user:list'],
      menus: [menuNode({ menuId: '1', permissionCode: 'sys:user:list' })],
    });
    await store.refresh();
    store.recordDeniedPermission('sys:user:delete');
    store.reset();
    expect(store.permissionCodes).toEqual([]);
    expect(store.menus).toEqual([]);
    expect(store.loaded).toBe(false);
    expect(store.lastAvailableRoute).toBeNull();
    expect(store.missingPermission).toBeNull();
  });
});
