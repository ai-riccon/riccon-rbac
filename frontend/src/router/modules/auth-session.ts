import type { RouteRecordRaw } from 'vue-router';

export const authSessionRoutes: RouteRecordRaw[] = [
  {
    path: '/sessions',
    name: 'AuthSessionOnline',
    component: () => import('@/views/sessions/OnlineSessionsPage.vue'),
    meta: {
      requiresAuth: true,
      title: '在线会话',
      permissionCode: 'sys:session:list',
    },
  },
];
