import type { NavigationGuard, RouteRecordRaw, Router } from 'vue-router';

import { useAuthStore } from '@/stores/auth';

export const PASSWORD_CHANGE_PATH = '/password';
export const PASSWORD_CHANGE_ROUTE_NAME = 'PasswordChange';

export const passwordRoutes: RouteRecordRaw[] = [
  {
    path: PASSWORD_CHANGE_PATH,
    name: PASSWORD_CHANGE_ROUTE_NAME,
    component: () => import('@/views/password/PasswordChangePage.vue'),
    meta: {
      requiresAuth: true,
      title: '修改密码',
      allowWhenPasswordFlag: true,
    },
  },
];

/**
 * 创建 P02 强制改密与密码过期路由守卫：未登录跳转登录页并保留原地址；
 * passwordChangeRequired 或 passwordExpired 为 true 时仅允许访问 P02，其余路由重定向 P02 并带原因与原目标。
 */
export function createPasswordChangeGuard(): NavigationGuard {
  return (to) => {
    const authStore = useAuthStore();
    if (to.meta.public === true && to.path === '/login') {
      return true;
    }
    if (to.meta.requiresAuth === true && !authStore.isAuthenticated) {
      return { path: '/login', query: { redirect: to.fullPath } };
    }
    if (to.path === PASSWORD_CHANGE_PATH) {
      return true;
    }
    if (authStore.isAuthenticated && (authStore.passwordExpired || authStore.passwordChangeRequired)) {
      return {
        path: PASSWORD_CHANGE_PATH,
        query: {
          reason: authStore.passwordExpired ? 'expired' : 'change-required',
          redirect: to.fullPath,
        },
      };
    }
    return true;
  };
}

/**
 * 将 P02 强制改密守卫安装到指定路由器，返回卸载函数（共享 router/index.ts 写域外交接点）。
 */
export function installPasswordChangeGuard(router: Router): () => void {
  return router.beforeEach(createPasswordChangeGuard());
}
