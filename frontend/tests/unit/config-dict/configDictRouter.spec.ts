import type { RouteComponent } from 'vue-router';
import { createMemoryHistory, createRouter } from 'vue-router';
import { describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/authz';
import { buildNavItems, firstVisibleLeafRoute } from '@/layout/navigation';
import { routes } from '@/router';
import { configDictRoutes } from '@/router/modules/config-dict';

describe('字典管理路由与导航映射', () => {
  it('提供 /dicts 路由并声明认证、标题与 sys:dict:list 权限元数据', async () => {
    expect(configDictRoutes).toHaveLength(1);
    const route = configDictRoutes[0];
    expect(route.path).toBe('/dicts');
    expect(route.name).toBe('DictManagement');
    expect(route.meta).toMatchObject({
      requiresAuth: true,
      title: '字典管理',
      permissionCode: 'sys:dict:list',
    });
    expect(typeof route.component).toBe('function');
    const component = await (route.component as () => Promise<{ default: RouteComponent }>)();
    expect(component.default).toBeTruthy();
  });

  it('管理端路由表挂载 /dicts 且导航将 sys:dict:list 映射到 /dicts', () => {
    const router = createRouter({ history: createMemoryHistory(), routes });
    expect(router.resolve('/dicts').name).toBe('DictManagement');
    const menu: MenuTreeNode = {
      menuId: '90',
      parentId: '0',
      menuName: '字典管理',
      menuType: 'MENU',
      permissionCode: 'sys:dict:list',
      displayOrder: 1,
      enableStatus: 'ENABLED',
      version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [],
    };
    const items = buildNavItems([menu], ['sys:dict:list']);
    expect(items).toHaveLength(1);
    expect(items[0]).toMatchObject({ label: '字典管理', routePath: '/dicts' });
    expect(firstVisibleLeafRoute([menu], ['sys:dict:list'])).toBe('/dicts');
    expect(buildNavItems([menu], ['sys:other:list'])).toEqual([]);
  });
});
