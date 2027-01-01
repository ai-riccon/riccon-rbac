import type { AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { createMemoryHistory } from 'vue-router';
import { z } from 'zod';

import { apiClient, clearMemoryToken, getMemoryToken, request, setUnauthorizedHandler } from '@/api/http';
import { createAppRouter, installUnauthorizedHandler } from '@/router';
import { useAuthStore } from '@/stores/auth';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

describe('路由守卫', () => {
  afterEach(() => {
    clearMemoryToken();
    setUnauthorizedHandler(null);
    apiClient.defaults.adapter = undefined;
  });

  it('未登录访问受保护根路由重定向到登录页', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const router = createAppRouter(createMemoryHistory());

    await router.push('/');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/login');
  });

  it('已登录访问登录页重定向到受保护首页，退出后再次拦截', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const store = useAuthStore();
    const router = createAppRouter(createMemoryHistory());
    store.signIn({
      token: 'token-router',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });

    await router.push('/login');
    await router.isReady();
    expect(router.currentRoute.value.path).toBe('/');

    store.signOut();
    await router.push('/login');
    await router.push('/');
    expect(router.currentRoute.value.path).toBe('/login');
  });

  it('100002 未认证响应清理认证状态并跳转登录保留当前完整地址', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const store = useAuthStore();
    const router = createAppRouter(createMemoryHistory());
    const dispose = installUnauthorizedHandler(router);
    store.signIn({
      token: 'token-expired',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });
    await router.push('/?tab=roles');
    await router.isReady();
    expect(store.isAuthenticated).toBe(true);
    apiClient.defaults.adapter = async () =>
      response({ code: 100002, message: '未认证或凭证已过期', data: null, traceId: 'trace-100002' }, 401);

    try {
      await expect(
        request({ method: 'GET', url: '/v1/protected' }, z.object({})),
      ).rejects.toMatchObject({ code: 100002, traceId: 'trace-100002' });
      expect(store.isAuthenticated).toBe(false);
      expect(store.token).toBeNull();
      expect(store.currentUser).toBeNull();
      expect(getMemoryToken()).toBeNull();
      await vi.waitFor(() => {
        expect(router.currentRoute.value.path).toBe('/login');
      });
      expect(router.currentRoute.value.query.redirect).toBe('/?tab=roles');
    } finally {
      dispose();
    }
  });
});
