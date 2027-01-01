import { createRouter, createWebHistory, type Router, type RouterHistory, type RouteRecordRaw } from 'vue-router';

import { setUnauthorizedHandler } from '@/api/http';
import AdminLayout from '@/layout/AdminLayout.vue';
import { authLoginRoutes } from '@/router/modules/auth-login';
import { useAuthStore } from '@/stores/auth';

export const routes: RouteRecordRaw[] = [
  ...authLoginRoutes,
  {
    path: '/',
    name: 'AdminHome',
    component: AdminLayout,
    meta: {
      requiresAuth: true,
      title: '首页',
    },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
];

export function createAppRouter(history: RouterHistory = createWebHistory()): Router {
  const router = createRouter({
    history,
    routes,
  });
  router.beforeEach((to) => {
    const authStore = useAuthStore();
    if (to.meta.requiresAuth === true && !authStore.isAuthenticated) {
      return { path: '/login', query: { redirect: to.fullPath } };
    }
    if (to.path === '/login' && authStore.isAuthenticated) {
      return { path: '/' };
    }
    return true;
  });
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
    if (current.path !== '/login') {
      void router.replace({ path: '/login', query: { redirect: current.fullPath } });
    }
  });
  return () => setUnauthorizedHandler(null);
}
