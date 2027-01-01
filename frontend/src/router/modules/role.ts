import type { RouteRecordRaw } from 'vue-router';

export const roleRoutes: RouteRecordRaw[] = [
  {
    path: '/roles',
    name: 'RoleManagement',
    component: () => import('@/views/role/RoleManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '角色管理',
      permissionCode: 'sys:role:list',
    },
  },
];
