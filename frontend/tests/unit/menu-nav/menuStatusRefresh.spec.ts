import { flushPromises } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { apiClient } from '@/api/http';
import { useMenuStore } from '@/stores/menu';
import { useAuthzStore } from '@/stores/authz';
import {
  menuNavAdapter,
  menuNode,
  mountAppAt,
} from './testHelpers';

function countCalls(calls: { url?: string }[], url: string): number {
  return calls.filter((call) => call.url === url).length;
}

const MENU_LIST_PERMISSION = ['sys:menu:list'];

const MENU_TREE = [
  menuNode({
    menuId: '1',
    menuName: '菜单管理',
    permissionCode: 'sys:menu:list',
    displayOrder: 1,
  }),
  menuNode({
    menuId: '2',
    menuName: '用户管理',
    permissionCode: 'sys:user:list',
    displayOrder: 2,
    children: [
      menuNode({
        menuId: '21',
        parentId: '2',
        menuName: '新增用户',
        menuType: 'BUTTON',
        permissionCode: 'sys:user:create',
        displayOrder: 1,
      }),
    ],
  }),
];

describe('菜单状态变更后的导航与权限显示联动', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('P05 仅具备菜单查询权限时按只读模式渲染并隐藏写操作入口', async () => {
    apiClient.defaults.adapter = menuNavAdapter({
      permissionCodes: MENU_LIST_PERMISSION,
      menus: [menuNode({ menuId: '1', menuName: '菜单管理', permissionCode: 'sys:menu:list' })],
      menuTree: MENU_TREE,
    });

    const { wrapper, router } = await mountAppAt('/menus');

    expect(router.currentRoute.value.path).toBe('/menus');
    expect(wrapper.find('h1').text()).toBe('菜单管理');
    expect(wrapper.text()).toContain('只读模式：仅可查看菜单树与权限标识。');
    expect(wrapper.findAll('button').some((button) => button.text() === '新增菜单节点')).toBe(false);
    wrapper.unmount();
  });

  it('P05 具备菜单写权限时显示写操作入口且不进入只读模式', async () => {
    apiClient.defaults.adapter = menuNavAdapter({
      permissionCodes: [...MENU_LIST_PERMISSION, 'sys:menu:status'],
      menus: [menuNode({ menuId: '1', menuName: '菜单管理', permissionCode: 'sys:menu:list' })],
      menuTree: MENU_TREE,
    });

    const { wrapper } = await mountAppAt('/menus');

    expect(wrapper.text()).not.toContain('只读模式：仅可查看菜单树与权限标识。');
    expect(wrapper.findAll('button').some((button) => button.text() === '新增菜单节点')).toBe(true);
    wrapper.unmount();
  });

  it('菜单停用写操作成功后自动刷新当前用户权限集合与可见菜单', async () => {
    const calls: { url?: string }[] = [];
    apiClient.defaults.adapter = menuNavAdapter({
      permissionCodes: [...MENU_LIST_PERMISSION, 'sys:menu:status', 'sys:user:list', 'sys:user:create'],
      menus: MENU_TREE,
      menuTree: MENU_TREE,
      calls,
    });
    const { wrapper } = await mountAppAt('/menus');
    expect(countCalls(calls, '/v1/authz/permissions')).toBe(1);
    expect(countCalls(calls, '/v1/authz/menus')).toBe(1);

    const menuStore = useMenuStore();
    await menuStore.updateMenuStatus('2', { enableStatus: 'DISABLED', version: 0 });
    await flushPromises();
    await vi.waitFor(() => {
      expect(countCalls(calls, '/v1/authz/permissions')).toBe(2);
      expect(countCalls(calls, '/v1/authz/menus')).toBe(2);
    });
    wrapper.unmount();
  });

  it('菜单写操作失败不刷新授权且卸载后解除刷新订阅', async () => {
    const calls: { url?: string }[] = [];
    apiClient.defaults.adapter = menuNavAdapter({
      permissionCodes: [...MENU_LIST_PERMISSION, 'sys:menu:status'],
      menus: MENU_TREE,
      menuTree: MENU_TREE,
      menuStatusError: true,
      calls,
    });
    const { wrapper } = await mountAppAt('/menus');
    const menuStore = useMenuStore();

    await expect(
      menuStore.updateMenuStatus('2', { enableStatus: 'DISABLED', version: 0 }),
    ).rejects.toMatchObject({ code: 100005 });
    await flushPromises();
    expect(countCalls(calls, '/v1/authz/permissions')).toBe(1);
    expect(countCalls(calls, '/v1/authz/menus')).toBe(1);

    wrapper.unmount();
    const authzStore = useAuthzStore();
    const permissionCallsBefore = countCalls(calls, '/v1/authz/permissions');
    apiClient.defaults.adapter = menuNavAdapter({
      permissionCodes: [...MENU_LIST_PERMISSION, 'sys:menu:status'],
      menus: MENU_TREE,
      menuTree: MENU_TREE,
      calls,
    });
    await menuStore.updateMenuStatus('2', { enableStatus: 'DISABLED', version: 0 });
    await flushPromises();
    expect(countCalls(calls, '/v1/authz/permissions')).toBe(permissionCallsBefore);
    expect(authzStore.permissionCodes).toContain('sys:menu:list');
  });
});
