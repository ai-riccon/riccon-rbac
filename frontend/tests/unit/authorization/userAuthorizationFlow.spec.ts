import type { AxiosRequestConfig } from 'axios';
import { flushPromises, mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { createMemoryHistory } from 'vue-router';

import App from '@/App.vue';
import { apiClient } from '@/api/http';
import { createAppRouter } from '@/router';
import { useAuthStore } from '@/stores/auth';
import { authzAdapter, menuNode } from './testHelpers';

function signIn() {
  useAuthStore().signIn({
    token: 'token-flow',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: false,
    passwordExpired: false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
}

function userRow(overrides: Record<string, unknown> = {}) {
  return {
    userId: '2',
    loginAccount: 'l***i',
    realName: '李*',
    deptId: '1',
    deptName: '根部门',
    roles: [],
    enableStatus: 'ENABLED',
    isInitialAdmin: false,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    updateTime: '2027-01-01T10:00:00+08:00',
    ...overrides,
  };
}

async function mountAppAt(path: string) {
  const pinia = createPinia();
  setActivePinia(pinia);
  signIn();
  const router = createAppRouter(createMemoryHistory());
  const wrapper = mount(App, { global: { plugins: [pinia, router] } });
  await router.push(path);
  await router.isReady();
  await flushPromises();
  await flushPromises();
  return { wrapper, router };
}

describe('管理端授权端到端组件流', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('有用户查询权限的用户显示用户管理菜单与查询按钮且隐藏新增与删除按钮', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:user:list'],
      menus: [menuNode({ menuId: '1', menuName: '用户管理', permissionCode: 'sys:user:list' })],
      users: [userRow()],
      calls,
    });
    const { wrapper, router } = await mountAppAt('/users');

    expect(router.currentRoute.value.path).toBe('/users');
    expect(wrapper.find('nav').text()).toContain('用户管理');
    expect(wrapper.find('h1').text()).toBe('用户管理');
    const buttonTexts = wrapper.findAll('button').map((button) => button.text());
    expect(buttonTexts).toContain('查询');
    expect(buttonTexts).not.toContain('新增用户');
    expect(buttonTexts).not.toContain('删除');
    expect(wrapper.text()).toContain('只读模式');
    expect(wrapper.text()).not.toContain('无权限访问');
    expect(calls.some((call) => call.url === '/v1/users')).toBe(true);
    wrapper.unmount();
  });

  it('无用户管理菜单权限的用户导航不显示该菜单且直接访问 /users 显示 P12 无权限结果', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:role:list'],
      menus: [menuNode({ menuId: '2', menuName: '角色管理', permissionCode: 'sys:role:list' })],
      calls,
    });
    const { wrapper, router } = await mountAppAt('/users');

    expect(router.currentRoute.value.path).toBe('/forbidden');
    expect(wrapper.find('h1').text()).toBe('无权限访问');
    expect(wrapper.text()).toContain('sys:user:list');
    expect(wrapper.find('nav').text()).not.toContain('用户管理');
    expect(calls.some((call) => call.url === '/v1/users')).toBe(false);
    const buttonTexts = wrapper.findAll('button').map((button) => button.text());
    expect(buttonTexts).not.toContain('新增用户');
    expect(buttonTexts).not.toContain('删除');
    wrapper.unmount();
  });

  it('内置超级管理员显示全部生效菜单与按钮并隐藏停用或非生效节点', async () => {
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: [
        'sys:user:list',
        'sys:user:create',
        'sys:user:update',
        'sys:user:status',
        'sys:user:reset-password',
        'sys:user:delete',
      ],
      menus: [
        menuNode({
          menuId: '1',
          menuName: '用户管理',
          permissionCode: 'sys:user:list',
          displayOrder: 1,
          children: [
            menuNode({ menuId: '11', parentId: '1', menuName: '新增用户', menuType: 'BUTTON', permissionCode: 'sys:user:create' }),
            menuNode({ menuId: '12', parentId: '1', menuName: '删除用户', menuType: 'BUTTON', permissionCode: 'sys:user:delete' }),
          ],
        }),
        menuNode({
          menuId: '2',
          menuName: '停用菜单',
          permissionCode: 'sys:off:list',
          enableStatus: 'DISABLED',
          displayOrder: 2,
        }),
        menuNode({
          menuId: '3',
          menuName: '停用按钮',
          menuType: 'BUTTON',
          permissionCode: 'sys:off:button',
          enableStatus: 'DISABLED',
        }),
      ],
      users: [userRow({ userId: '2', loginAccount: 'l***i', realName: '李*' })],
    });
    const { wrapper, router } = await mountAppAt('/users');

    expect(router.currentRoute.value.path).toBe('/users');
    const navText = wrapper.find('nav').text();
    expect(navText).toContain('用户管理');
    expect(navText).not.toContain('停用菜单');
    expect(navText).not.toContain('停用按钮');

    const buttonTexts = wrapper.findAll('button').map((button) => button.text());
    expect(buttonTexts).toEqual(expect.arrayContaining(['查询', '新增用户', '编辑', '重置密码', '停用', '删除']));
    expect(buttonTexts).not.toContain('停用按钮');
    wrapper.unmount();
  });

  it('已登录访问首页加载权限与菜单后进入首个可见叶子菜单', async () => {
    apiClient.defaults.adapter = authzAdapter({
      permissionCodes: ['sys:user:list'],
      menus: [menuNode({ menuId: '1', menuName: '用户管理', permissionCode: 'sys:user:list' })],
      users: [userRow()],
    });
    const { wrapper, router } = await mountAppAt('/');

    expect(router.currentRoute.value.path).toBe('/users');
    expect(wrapper.find('h1').text()).toBe('用户管理');
    wrapper.unmount();
  });

  it('无任何可见菜单时首页进入全屏 P12 并保留退出登录入口与修改密码链接', async () => {
    apiClient.defaults.adapter = authzAdapter({ permissionCodes: [], menus: [] });
    const { wrapper, router } = await mountAppAt('/');

    expect(router.currentRoute.value.path).toBe('/forbidden');
    expect(wrapper.find('h1').text()).toBe('无权限访问');
    expect(wrapper.text()).toContain('当前账号暂无可访问的管理菜单。你仍可修改本人密码或退出登录。');
    expect(wrapper.find('aside.sidebar').exists()).toBe(false);
    expect(wrapper.findAll('button').some((button) => button.text() === '退出登录')).toBe(true);
    expect(wrapper.findAll('button').some((button) => button.text() === '修改密码')).toBe(true);
    wrapper.unmount();
  });
});
