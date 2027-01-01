import type { RouteRecordRaw } from 'vue-router';

export const forbiddenRoutes: RouteRecordRaw[] = [
  {
    path: '/forbidden',
    name: 'Forbidden',
    component: () => import('@/views/forbidden/ForbiddenPage.vue'),
    meta: {
      requiresAuth: true,
      title: '无权限访问',
    },
  },
];
