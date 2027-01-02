import type { RouteRecordRaw } from 'vue-router';

export const auditRoutes: RouteRecordRaw[] = [
  {
    path: '/audit',
    name: 'AuditLog',
    component: () => import('@/views/audit/AuditLogPage.vue'),
    meta: {
      requiresAuth: true,
      title: '审计日志',
      permissionCode: 'sys:audit:query',
    },
  },
];
