import type { RouteComponent } from 'vue-router';
import { describe, expect, it } from 'vitest';

import { roleRoutes } from '@/router/modules/role';

describe('角色管理路由模块', () => {
  it('提供 /roles 路由并声明认证、标题与 sys:role:list 权限元数据', async () => {
    expect(roleRoutes).toHaveLength(1);
    const route = roleRoutes[0];
    expect(route.path).toBe('/roles');
    expect(route.name).toBe('RoleManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '角色管理',
      permissionCode: 'sys:role:list',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });
});
