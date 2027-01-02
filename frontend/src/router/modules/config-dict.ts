import type { RouteRecordRaw } from 'vue-router';

export const configDictRoutes: RouteRecordRaw[] = [
  {
    path: '/dicts',
    name: 'DictManagement',
    component: () => import('@/views/config/dict/DictManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '字典管理',
      permissionCode: 'sys:dict:list',
    },
  },
];
