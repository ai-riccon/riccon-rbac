import type { RouteComponent } from 'vue-router';
import { describe, expect, it } from 'vitest';

import { menuRoutes } from '@/router/modules/menu';

describe('菜单管理路由模块', () => {
  it('提供 /menus 路由并声明认证、标题与 sys:menu:list 权限元数据', async () => {
    expect(menuRoutes).toHaveLength(1);
    const route = menuRoutes[0];
    expect(route.path).toBe('/menus');
    expect(route.name).toBe('MenuManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '菜单管理',
      permissionCode: 'sys:menu:list',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });
});
