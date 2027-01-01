import type { RouteRecordRaw } from 'vue-router';

export const authLoginRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'AuthLogin',
    component: () => import('@/views/login/LoginPage.vue'),
    meta: {
      public: true,
      title: '登录',
    },
  },
];
