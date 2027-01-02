import { getActivePinia } from 'pinia';
import type { Component } from 'vue';
import {
  createRouter,
  createWebHistory,
  type NavigationGuard,
  type Router,
  type RouterHistory,
  type RouteRecordRaw,
} from 'vue-router';

import { apiClient, setUnauthorizedHandler } from '@/api/http';
import AdminLayout from '@/layout/AdminLayout.vue';
import { firstVisibleLeafRoute } from '@/layout/navigation';
import { auditRoutes } from '@/router/modules/audit';
import { authLoginRoutes } from '@/router/modules/auth-login';
import { authSessionRoutes } from '@/router/modules/auth-session';
import { configDictRoutes } from '@/router/modules/config-dict';
import { configParamRoutes } from '@/router/modules/config-param';
import { deptRoutes } from '@/router/modules/dept';
import { forbiddenRoutes } from '@/router/modules/forbidden';
import { menuRoutes } from '@/router/modules/menu';
import { createPasswordChangeGuard, PASSWORD_CHANGE_PATH, passwordRoutes } from '@/router/modules/password';
import { roleRoutes } from '@/router/modules/role';
import { securityPolicyRoutes } from '@/router/modules/security-policy';
import { userRoutes } from '@/router/modules/user';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';

const FORBIDDEN_PATH = '/forbidden';
const LOGIN_PATH = '/login';
/** 首页路由占位组件：首页加载态由 AdminLayout 内布局壳组件渲染，不额外注册页面分包。 */
const AdminHomeRouteView: Component = { name: 'AdminHomeRouteView', render: () => null };
const ERROR_UNAUTHORIZED = 100002;
const ERROR_FORBIDDEN = 100003;

let forbiddenInterceptorInstalled = false;

/**
 * 注册业务接口 100003 响应监听：无权限时重新加载权限集合与可见菜单，
 * 刷新失败不覆盖原始业务错误，由下一次导航或请求按默认拒绝处理。
 */
function installForbiddenRefreshInterceptor(): void {
  if (forbiddenInterceptorInstalled) {
    return;
  }
  forbiddenInterceptorInstalled = true;
  apiClient.interceptors.response.use((response) => {
    const payload = response.data as { code?: unknown } | null | undefined;
    if (payload && typeof payload === 'object' && payload.code === ERROR_FORBIDDEN) {
      try {
        const pinia = getActivePinia();
        if (pinia) {
          const authzStore = useAuthzStore(pinia);
          void authzStore.refresh();
        }
      } catch {
        // 授权刷新调度异常时保留原始 100003 业务错误，下一次导航继续默认拒绝。
      }
    }
    return response;
  });
}

export const routes: RouteRecordRaw[] = [
  ...authLoginRoutes,
  ...passwordRoutes,
  {
    path: '/',
    component: AdminLayout,
    meta: {
      requiresAuth: true,
      title: '首页',
    },
    children: [
      {
        path: '',
        name: 'AdminHome',
        component: AdminHomeRouteView,
        meta: {
          requiresAuth: true,
          title: '首页',
        },
      },
      ...userRoutes,
      ...roleRoutes,
      ...menuRoutes,
      ...deptRoutes,
      ...authSessionRoutes,
      ...securityPolicyRoutes,
      ...auditRoutes,
      ...configDictRoutes,
      ...configParamRoutes,
      ...forbiddenRoutes,
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
];

function createAuthorizationGuard(): NavigationGuard {
  return async (to) => {
    const authStore = useAuthStore();
    if (to.path === LOGIN_PATH && authStore.isAuthenticated) {
      return { path: '/' };
    }
    if (!authStore.isAuthenticated) {
      return true;
    }
    if (to.path === LOGIN_PATH || to.path === PASSWORD_CHANGE_PATH) {
      return true;
    }
    const authzStore = useAuthzStore();
    if (to.path === '/') {
      if (authzStore.loaded && authzStore.errorCode === null) {
        const target = firstVisibleLeafRoute(authzStore.menus, authzStore.permissionCodes);
        return { path: target ?? FORBIDDEN_PATH };
      }
      return true;
    }
    if (to.path === FORBIDDEN_PATH) {
      return true;
    }
    const requiredPermission =
      typeof to.meta.permissionCode === 'string' && to.meta.permissionCode.trim().length > 0
        ? to.meta.permissionCode.trim()
        : null;
    const refreshed = await authzStore.refresh();
    if (!refreshed) {
      if (authzStore.errorCode === ERROR_UNAUTHORIZED) {
        return { path: LOGIN_PATH, query: { redirect: to.fullPath } };
      }
      authzStore.recordDeniedPermission(requiredPermission);
      return { path: FORBIDDEN_PATH };
    }
    if (requiredPermission !== null && !authzStore.hasPermission(requiredPermission)) {
      authzStore.recordDeniedPermission(requiredPermission);
      return { path: FORBIDDEN_PATH };
    }
    authzStore.clearDeniedPermission();
    authzStore.recordAvailableRoute(to.fullPath);
    return true;
  };
}

export function createAppRouter(history: RouterHistory = createWebHistory()): Router {
  installForbiddenRefreshInterceptor();
  const router = createRouter({
    history,
    routes,
  });
  router.beforeEach(createPasswordChangeGuard());
  router.beforeEach(createAuthorizationGuard());
  return router;
}

/**
 * 绑定 100002 未认证全局处理：清理认证状态并跳转登录页且保留当前完整地址。
 */
export function installUnauthorizedHandler(router: Router): () => void {
  setUnauthorizedHandler(() => {
    const authStore = useAuthStore();
    authStore.signOut();
    const current = router.currentRoute.value;
    if (current.path !== LOGIN_PATH) {
      void router.replace({ path: LOGIN_PATH, query: { redirect: current.fullPath } });
    }
  });
  return () => setUnauthorizedHandler(null);
}
