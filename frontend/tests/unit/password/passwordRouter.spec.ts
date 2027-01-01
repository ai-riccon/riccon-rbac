import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import {
  createMemoryHistory,
  createRouter,
  type RouteRecordRaw,
} from 'vue-router';

import {
  PASSWORD_CHANGE_PATH,
  createPasswordChangeGuard,
  installPasswordChangeGuard,
  passwordRoutes,
} from '@/router/modules/password';
import { useAuthStore } from '@/stores/auth';

const STUB_ROUTES: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    component: { template: '<div>home</div>' },
    meta: { requiresAuth: true },
  },
  {
    path: '/users',
    name: 'Users',
    component: { template: '<div>users</div>' },
    meta: { requiresAuth: true },
  },
  {
    path: '/login',
    name: 'Login',
    component: { template: '<div>login</div>' },
    meta: { public: true },
  },
];

function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [...STUB_ROUTES, ...passwordRoutes],
  });
}

function signIn(flags: { passwordChangeRequired?: boolean; passwordExpired?: boolean } = {}) {
  const authStore = useAuthStore();
  authStore.signIn({
    token: 'token-guard',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: flags.passwordChangeRequired ?? false,
    passwordExpired: flags.passwordExpired ?? false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
  return authStore;
}

describe('P02 修改密码路由与强制改密守卫', () => {
  afterEach(() => {
    setActivePinia(createPinia());
  });

  it('/password 路由声明 requiresAuth 与标题且导出守卫工厂', () => {
    expect(passwordRoutes).toHaveLength(1);
    expect(passwordRoutes[0].path).toBe(PASSWORD_CHANGE_PATH);
    expect(passwordRoutes[0].path).toBe('/password');
    expect(passwordRoutes[0].name).toBe('PasswordChange');
    expect(passwordRoutes[0].meta).toMatchObject({
      requiresAuth: true,
      title: '修改密码',
      allowWhenPasswordFlag: true,
    });
    expect(typeof createPasswordChangeGuard).toBe('function');
  });

  it('未登录访问 /password 重定向登录页并保留 redirect', async () => {
    setActivePinia(createPinia());
    const router = createTestRouter();
    installPasswordChangeGuard(router);

    await router.push('/password?reason=expired');
    await router.isReady();

    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/password?reason=expired');
  });

  it('已登录且无强制改密标记时可访问普通路由与 P02', async () => {
    setActivePinia(createPinia());
    signIn({});
    const router = createTestRouter();
    installPasswordChangeGuard(router);

    await router.push('/');
    expect(router.currentRoute.value.path).toBe('/');
    await router.push('/password');
    expect(router.currentRoute.value.path).toBe('/password');
  });

  it('passwordChangeRequired=true 访问其他路由重定向 P02 并带原因与原目标', async () => {
    setActivePinia(createPinia());
    signIn({ passwordChangeRequired: true });
    const router = createTestRouter();
    installPasswordChangeGuard(router);

    await router.push('/users?page=2');

    expect(router.currentRoute.value.path).toBe('/password');
    expect(router.currentRoute.value.query.reason).toBe('change-required');
    expect(router.currentRoute.value.query.redirect).toBe('/users?page=2');

    await router.push('/password');
    expect(router.currentRoute.value.path).toBe('/password');
  });

  it('passwordExpired=true 时优先提示密码过期并允许停留在 P02', async () => {
    setActivePinia(createPinia());
    signIn({ passwordChangeRequired: true, passwordExpired: true });
    const router = createTestRouter();
    installPasswordChangeGuard(router);

    await router.push('/users');

    expect(router.currentRoute.value.path).toBe('/password');
    expect(router.currentRoute.value.query.reason).toBe('expired');
    expect(router.currentRoute.value.query.redirect).toBe('/users');

    await router.push('/password');
    expect(router.currentRoute.value.path).toBe('/password');
  });

  it('清除强制改密标记后可访问其他路由，退出登录后受保护路由回到登录页', async () => {
    setActivePinia(createPinia());
    const authStore = signIn({ passwordChangeRequired: true });
    const router = createTestRouter();
    installPasswordChangeGuard(router);

    await router.push('/users');
    expect(router.currentRoute.value.path).toBe('/password');
    authStore.$patch({ passwordChangeRequired: false, passwordExpired: false });
    await router.push('/users');
    expect(router.currentRoute.value.path).toBe('/users');

    authStore.signOut();
    await router.push('/');
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/');
  });
});
