import type { RouteRecordRaw } from 'vue-router';

export const deptRoutes: RouteRecordRaw[] = [
  {
    path: '/depts',
    name: 'DeptManagement',
    component: () => import('@/views/dept/DeptManagementPage.vue'),
    meta: {
      requiresAuth: true,
      title: '部门管理',
      permissionCode: 'sys:dept:list',
    },
  },
];
