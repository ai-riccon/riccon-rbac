import type { RouteRecordRaw } from 'vue-router';

export const securityPolicyRoutes: RouteRecordRaw[] = [
  {
    path: '/security-policy',
    name: 'SecurityPolicyConfig',
    component: () => import('@/views/security-policy/SecurityPolicyPage.vue'),
    meta: {
      requiresAuth: true,
      title: '安全策略',
      permissionCode: 'sys:security-policy:view',
    },
  },
];
