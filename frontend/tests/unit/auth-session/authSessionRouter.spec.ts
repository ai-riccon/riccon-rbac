import type { AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';

import { apiClient, clearMemoryToken, setUnauthorizedHandler } from '@/api/http';
import { authSessionRoutes } from '@/router/modules/auth-session';
import { installUnauthorizedHandler } from '@/router';
import { useAuthSessionStore } from '@/stores/auth-session';
import { useAuthStore } from '@/stores/auth';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

describe('P07 在线会话路由模块', () => {
  afterEach(() => {
    clearMemoryToken();
    setUnauthorizedHandler(null);
    apiClient.defaults.adapter = undefined;
  });

  it('导出 /sessions 路由且声明登录与权限元数据', () => {
    const route = authSessionRoutes.find((item) => item.path === '/sessions');
    expect(route).toBeDefined();
    expect(route?.name).toBe('AuthSessionOnline');
    expect(route?.meta).toMatchObject({
      requiresAuth: true,
      title: '在线会话',
      permissionCode: 'sys:session:list',
    });
  });

  it('在线会话接口返回 100002 时清空认证状态并跳转 P01 保留来源地址', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        ...authSessionRoutes,
        { path: '/login', name: 'AuthLogin', component: { template: '<div />' } },
      ],
    });
    const dispose = installUnauthorizedHandler(router);
    const authStore = useAuthStore();
    const sessionStore = useAuthSessionStore();
    authStore.signIn({
      token: 'token-session-expired',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });
    await router.push('/sessions');
    await router.isReady();
    apiClient.defaults.adapter = async () =>
      response({ code: 100002, message: '未认证或凭证已过期', data: null, traceId: 'trace-100002' }, 401);

    try {
      await sessionStore.refresh().catch(() => undefined);
      await vi.waitFor(() => {
        expect(router.currentRoute.value.path).toBe('/login');
      });
      expect(authStore.isAuthenticated).toBe(false);
      expect(router.currentRoute.value.query.redirect).toBe('/sessions');
    } finally {
      dispose();
    }
  });
});
