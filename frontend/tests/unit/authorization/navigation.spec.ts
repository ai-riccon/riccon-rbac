import { describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/authz';
import {
  buildBreadcrumb,
  buildNavItems,
  firstVisibleLeafRoute,
} from '@/layout/navigation';
import { menuNode } from './testHelpers';

function nestedMenus(): MenuTreeNode[] {
  return [
    menuNode({
      menuId: '30',
      menuName: '认证与会话',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 4,
      children: [
        menuNode({
          menuId: '31',
          parentId: '30',
          menuName: '安全策略',
          permissionCode: 'sys:security-policy:view',
          displayOrder: 2,
        }),
        menuNode({
          menuId: '32',
          parentId: '30',
          menuName: '在线会话',
          permissionCode: 'sys:session:list',
          displayOrder: 1,
        }),
      ],
    }),
    menuNode({
      menuId: '10',
      menuName: '用户管理',
      permissionCode: 'sys:user:list',
      displayOrder: 1,
      children: [
        menuNode({
          menuId: '11',
          parentId: '10',
          menuName: '新增用户',
          menuType: 'BUTTON',
          permissionCode: 'sys:user:create',
          displayOrder: 1,
        }),
        menuNode({
          menuId: '12',
          parentId: '10',
          menuName: '删除用户',
          menuType: 'BUTTON',
          permissionCode: 'sys:user:delete',
          displayOrder: 2,
        }),
      ],
    }),
    menuNode({
      menuId: '20',
      menuName: '空目录',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 2,
      children: [
        menuNode({
          menuId: '21',
          parentId: '20',
          menuName: '停用菜单',
          permissionCode: 'sys:off:list',
          enableStatus: 'DISABLED',
          displayOrder: 1,
        }),
      ],
    }),
    menuNode({
      menuId: '40',
      menuName: '角色管理',
      permissionCode: 'sys:role:list',
      displayOrder: 3,
    }),
  ];
}

describe('管理端导航投影纯函数', () => {
  it('按显示顺序排序并过滤停用节点、按钮节点、空目录与无权限菜单', () => {
    const items = buildNavItems(nestedMenus(), [
      'sys:user:list',
      'sys:user:create',
      'sys:session:list',
      'sys:security-policy:view',
    ]);
    expect(items.map((item) => item.label)).toEqual(['用户管理', '认证与会话']);
    expect(items[0].routePath).toBe('/users');
    expect(items[0].children).toEqual([]);
    expect(items[1].routePath).toBeNull();
    expect(items[1].children.map((child) => child.label)).toEqual(['在线会话', '安全策略']);
    expect(items[1].children.map((child) => child.routePath)).toEqual(['/sessions', '/security-policy']);
    expect(JSON.stringify(items)).not.toContain('新增用户');
    expect(JSON.stringify(items)).not.toContain('停用菜单');
    expect(JSON.stringify(items)).not.toContain('空目录');

    const noUserPermission = buildNavItems(nestedMenus(), ['sys:role:list']);
    expect(noUserPermission.map((item) => item.label)).toEqual(['角色管理']);
    expect(noUserPermission[0].routePath).toBe('/roles');
  });

  it('同级按 displayOrder、createTime、menuId 升序稳定排序', () => {
    const menus = [
      menuNode({ menuId: '102', menuName: '大编号', permissionCode: 'sys:user:list', displayOrder: 1, createTime: '2027-01-01T10:00:00+08:00' }),
      menuNode({ menuId: '99', menuName: '小编号', permissionCode: 'sys:role:list', displayOrder: 1, createTime: '2027-01-01T10:00:00+08:00' }),
      menuNode({ menuId: '50', menuName: '后显示', permissionCode: 'sys:menu:list', displayOrder: 2, createTime: '2027-01-01T09:00:00+08:00' }),
      menuNode({ menuId: '60', menuName: '先显示', permissionCode: 'sys:dept:list', displayOrder: 1, createTime: '2027-01-01T10:00:00+08:00' }),
      menuNode({ menuId: '61', menuName: '晚创建', permissionCode: 'sys:session:list', displayOrder: 1, createTime: '2027-01-02T10:00:00+08:00' }),
    ];
    const items = buildNavItems(menus, [
      'sys:user:list', 'sys:role:list', 'sys:menu:list', 'sys:dept:list', 'sys:session:list',
    ]);
    expect(items.map((item) => item.label)).toEqual(['先显示', '小编号', '大编号', '晚创建', '后显示']);
  });

  it('计算首个可见叶子菜单与面包屑', () => {
    const menus = nestedMenus();
    const permissions = ['sys:user:list', 'sys:session:list', 'sys:security-policy:view'];
    const items = buildNavItems(menus, permissions);
    expect(firstVisibleLeafRoute(menus, permissions)).toBe('/users');
    expect(firstVisibleLeafRoute(menus, ['sys:session:list'])).toBe('/sessions');

    expect(buildBreadcrumb(items, '/sessions', '在线会话')).toBe('Riccon RBAC / 认证与会话 / 在线会话');
    expect(buildBreadcrumb(items, '/users', '用户管理')).toBe('Riccon RBAC / 用户管理');
    expect(buildBreadcrumb(items, '/unknown', '首页')).toBe('Riccon RBAC / 首页');
  });
});
