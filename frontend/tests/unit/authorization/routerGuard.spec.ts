import type { AxiosRequestConfig } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { createMemoryHistory } from 'vue-router';
import { z } from 'zod';

import { apiClient, request } from '@/api/http';
import { createAppRouter } from '@/router';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { authzAdapter, envelope, menuNode, response } from './testHelpers';

const USER_MENU = menuNode({ menuId: '1', menuName: '用户管理', permissionCode: 'sys:user:list' });
const ROLE_MENU = menuNode({ menuId: '2', menuName: '角色管理', permissionCode: 'sys:role:list' });

function signIn(flags: { passwordChangeRequired?: boolean; passwordExpired?: boolean } = {}) {
  return useAuthStore().signIn({
    token: 'token-authz',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: flags.passwordChangeRequired ?? false,
    passwordExpired: flags.passwordExpired ?? false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
}

describe('授权路由守卫', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('未登录访问受保护路由重定向登录页并保留原目标', async () => {
    setActivePinia(createPinia());
    const router = createAppRouter(createMemoryHistory());

    await router.push('/users?tab=1');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/users?tab=1');
  });

  it('强制改密与密码过期标记仍重定向 P02 并保留原因与原目标', async () => {
    setActivePinia(createPinia());
    signIn({ passwordChangeRequired: true, passwordExpired: true });
    const router = createAppRouter(createMemoryHistory());

    await router.push('/users');

    expect(router.currentRoute.value.path).toBe('/password');
    expect(router.currentRoute.value.query.reason).toBe('expired');
    expect(router.currentRoute.value.query.redirect).toBe('/users');
  });

  it('有权限访问受保护路由时刷新权限集合与可见菜单并记录最近可用路由', async () => {
    setActivePinia(createPinia());
    signIn();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:user:list'],
      menus: [USER_MENU],
      calls,
    });
    const router = createAppRouter(createMemoryHistory());
    const authzStore = useAuthzStore();

    await router.push('/users');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/users');
    expect(authzStore.permissionCodes).toEqual(['sys:user:list']);
    expect(authzStore.menus).toEqual([USER_MENU]);
    expect(authzStore.lastAvailableRoute).toBe('/users');
    expect(calls.filter((call) => call.url === '/v1/authz/permissions')).toHaveLength(1);
    expect(calls.filter((call) => call.url === '/v1/authz/menus')).toHaveLength(1);
  });

  it('无权限直接访问 /users 被路由守卫送入 P12 并记录缺失权限', async () => {
    setActivePinia(createPinia());
    signIn();
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:role:list'],
      menus: [ROLE_MENU],
    });
    const router = createAppRouter(createMemoryHistory());
    const authzStore = useAuthzStore();

    await router.push('/users');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/forbidden');
    expect(authzStore.missingPermission).toBe('sys:user:list');
    expect(authzStore.lastAvailableRoute).toBeNull();
  });

  it('权限与菜单加载失败时默认拒绝进入 P12 并清空缓存授权', async () => {
    setActivePinia(createPinia());
    signIn();
    apiClient.defaults.adapter = async () => response(envelope(100500, '系统内部错误', null), 500);
    const router = createAppRouter(createMemoryHistory());
    const authzStore = useAuthzStore();

    await router.push('/users');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/forbidden');
    expect(authzStore.permissionCodes).toEqual([]);
    expect(authzStore.menus).toEqual([]);
    expect(authzStore.errorCode).toBe(100500);
    expect(authzStore.missingPermission).toBe('sys:user:list');
  });

  it('已加载权限访问首页时进入首个可见叶子菜单，无可见菜单时进入 P12', async () => {
    setActivePinia(createPinia());
    signIn();
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:role:list'],
      menus: [ROLE_MENU],
    });
    const router = createAppRouter(createMemoryHistory());
    const authzStore = useAuthzStore();
    authzStore.$patch({
      loaded: true,
      permissionCodes: ['sys:role:list'],
      menus: [ROLE_MENU],
    });

    await router.push('/');
    await router.isReady();
    expect(router.currentRoute.value.path).toBe('/roles');

    authzStore.$patch({
      loaded: true,
      permissionCodes: [],
      menus: [],
    });
    authzStore.recordAvailableRoute('/roles');
    await router.push('/');
    expect(router.currentRoute.value.path).toBe('/forbidden');
  });

  it('业务接口返回 100003 时重新加载权限集合与可见菜单', async () => {
    setActivePinia(createPinia());
    signIn();
    let permissionCalls = 0;
    let menuCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/authz/permissions') {
        permissionCalls += 1;
        return response(envelope(0, 'success', {
          permissionCodes: permissionCalls === 1 ? ['sys:user:list'] : [],
        }));
      }
      if (config.url === '/v1/authz/menus') {
        menuCalls += 1;
        return response(envelope(0, 'success', {
          menus: menuCalls === 1 ? [USER_MENU] : [],
        }));
      }
      return response(envelope(100003, '无操作权限', null), 403);
    };
    createAppRouter(createMemoryHistory());
    const authzStore = useAuthzStore();
    await authzStore.refresh();
    expect(authzStore.hasPermission('sys:user:list')).toBe(true);

    await expect(
      request({ method: 'GET', url: '/v1/users' }, z.object({ list: z.array(z.unknown()) })),
    ).rejects.toMatchObject({ code: 100003 });

    await vi.waitFor(() => {
      expect(permissionCalls).toBe(2);
      expect(menuCalls).toBe(2);
      expect(authzStore.permissionCodes).toEqual([]);
      expect(authzStore.menus).toEqual([]);
    });
  });
});
