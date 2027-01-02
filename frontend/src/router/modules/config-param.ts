import type { RouteRecordRaw } from 'vue-router';

export const configParamRoutes: RouteRecordRaw[] = [
  {
    path: '/params',
    name: 'ParamManagement',
    component: () => import('@/views/config/param/ParamManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '参数管理',
      permissionCode: 'sys:param:list',
    },
  },
];
