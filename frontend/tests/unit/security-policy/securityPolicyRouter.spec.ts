import type { RouteComponent } from 'vue-router';
import { describe, expect, it } from 'vitest';

import { securityPolicyRoutes } from '@/router/modules/security-policy';

describe('安全策略路由模块', () => {
  it('提供 /security-policy 路由并声明认证、标题与 sys:security-policy:view 权限元数据', async () => {
    expect(securityPolicyRoutes).toHaveLength(1);
    const route = securityPolicyRoutes[0];
    expect(route.path).toBe('/security-policy');
    expect(route.name).toBe('SecurityPolicyConfig');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '安全策略',
      permissionCode: 'sys:security-policy:view',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });
});
