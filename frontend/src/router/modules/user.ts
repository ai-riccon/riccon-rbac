import type { RouteRecordRaw } from 'vue-router';

export const userRoutes: RouteRecordRaw[] = [
  {
    path: '/users',
    name: 'UserManagement',
    component: () => import('@/views/user/UserManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '用户管理',
      permissionCode: 'sys:user:list',
    },
  },
];
