import { flushPromises } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import { mountAppAt, menuNavAdapter } from './testHelpers';

function buttonTexts(wrapper: { findAll: (selector: string) => { text: () => string }[] }): string[] {
  return wrapper.findAll('button').map((button) => button.text());
}

describe('停用与重新启用菜单后的管理端导航显示联动', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('停用菜单后原会话触发 100003 刷新权限与菜单，导航隐藏该菜单且下级按钮入口消失', async () => {
    const state = { menuEnabled: true };
    const calls: { url?: string }[] = [];
    apiClient.defaults.adapter = menuNavAdapter({ state, calls });
    const { wrapper } = await mountAppAt('/users');

    expect(wrapper.find('nav').text()).toContain('用户管理');
    expect(buttonTexts(wrapper)).toContain('新增用户');
    expect(buttonTexts(wrapper)).not.toContain('删除');
    const authzMenuCallsBefore = calls.filter((call) => call.url === '/v1/authz/menus').length;

    state.menuEnabled = false;
    const queryButton = wrapper.findAll('button').find((button) => button.text() === '查询');
    expect(queryButton).toBeDefined();
    await queryButton!.trigger('click');
    await flushPromises();
    await vi.waitFor(() => {
      expect(useAuthzStore().permissionCodes).toEqual([]);
      expect(useAuthzStore().menus).toEqual([]);
    });
    await flushPromises();

    expect(calls.filter((call) => call.url === '/v1/authz/menus').length).toBeGreaterThan(
      authzMenuCallsBefore,
    );
    expect(wrapper.find('nav').text()).not.toContain('用户管理');
    expect(buttonTexts(wrapper)).not.toContain('新增用户');
    expect(buttonTexts(wrapper)).not.toContain('删除');
    wrapper.unmount();
  });

  it('重新启用菜单后启用下级 B1 恢复入口显示而停用下级 B2 仍隐藏', async () => {
    const state = { menuEnabled: false };
    const calls: { url?: string }[] = [];
    apiClient.defaults.adapter = menuNavAdapter({ state, calls });
    const { wrapper, router } = await mountAppAt('/users');

    expect(router.currentRoute.value.path).toBe('/forbidden');
    expect(wrapper.find('h1').text()).toBe('无权限访问');
    expect(wrapper.find('nav').exists()).toBe(false);

    state.menuEnabled = true;
    await router.push('/users');
    await flushPromises();
    await flushPromises();

    expect(router.currentRoute.value.path).toBe('/users');
    expect(wrapper.find('nav').text()).toContain('用户管理');
    expect(buttonTexts(wrapper)).toContain('新增用户');
    expect(buttonTexts(wrapper)).not.toContain('删除');
    expect(calls.some((call) => call.url === '/v1/users')).toBe(true);
    wrapper.unmount();
  });
});
