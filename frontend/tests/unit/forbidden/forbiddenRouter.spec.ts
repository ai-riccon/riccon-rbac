import type { RouteComponent } from 'vue-router';
import { describe, expect, it } from 'vitest';

import { forbiddenRoutes } from '@/router/modules/forbidden';

describe('P12 无权限路由模块', () => {
  it('导出 /forbidden 路由并声明登录要求与标题，不设置固定权限标识', async () => {
    expect(forbiddenRoutes).toHaveLength(1);
    const route = forbiddenRoutes[0];
    expect(route.path).toBe('/forbidden');
    expect(route.name).toBe('Forbidden');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '无权限访问',
    });
    expect(route.meta?.permissionCode).toBeUndefined();
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });
});
