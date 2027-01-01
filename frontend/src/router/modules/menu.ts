import type { RouteRecordRaw } from 'vue-router';

export const menuRoutes: RouteRecordRaw[] = [
  {
    path: '/menus',
    name: 'MenuManagement',
    component: () => import('@/views/menu/MenuManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '菜单管理',
      permissionCode: 'sys:menu:list',
    },
  },
];
