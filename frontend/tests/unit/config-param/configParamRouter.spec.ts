import type { RouteComponent } from 'vue-router';
import { createMemoryHistory, createRouter } from 'vue-router';
import { describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/authz';
import { buildNavItems, firstVisibleLeafRoute } from '@/layout/navigation';
import { routes } from '@/router';
import { configParamRoutes } from '@/router/modules/config-param';

describe('参数管理路由与导航映射', () => {
  it('提供 /params 路由并声明认证、标题与 sys:param:list 权限元数据', async () => {
    expect(configParamRoutes).toHaveLength(1);
    const route = configParamRoutes[0];
    expect(route.path).toBe('/params');
    expect(route.name).toBe('ParamManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '参数管理',
      permissionCode: 'sys:param:list',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });

  it('管理端路由表挂载 /params 且导航将 sys:param:list 映射到 /params', () => {
    const router = createRouter({ history: createMemoryHistory(), routes });
    expect(router.resolve('/params').name).toBe('ParamManagement');
    const menu: MenuTreeNode = {
      menuId: '91',
      parentId: '0',
      menuName: '参数管理',
      menuType: 'MENU',
      permissionCode: 'sys:param:list',
      displayOrder: 2,
      enableStatus: 'ENABLED',
      version: 0,
      createTime: '2027-01-02T10:00:00+08:00',
      children: [],
    };
    const items = buildNavItems([menu], ['sys:param:list']);
    expect(items).toHaveLength(1);
    expect(items[0]).toMatchObject({ label: '参数管理', routePath: '/params' });
    expect(firstVisibleLeafRoute([menu], ['sys:param:list'])).toBe('/params');
    expect(buildNavItems([menu], ['sys:other:list'])).toEqual([]);
  });
});
