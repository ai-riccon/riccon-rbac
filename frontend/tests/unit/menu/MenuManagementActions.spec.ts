import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';

import type { MenuTreeNode } from '@/api/menu';
import { apiClient } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import MenuManagementPage from '@/views/menu/MenuManagementPage.vue';

function response(data: unknown, status: number, headers: Record<string, string> = {}): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-p05-actions' };
}

function deepCopy<T>(value: T): T {
  return JSON.parse(JSON.stringify(value)) as T;
}

function sampleTree(): MenuTreeNode[] {
  return [{
    menuId: '1',
    parentId: '0',
    menuName: '系统管理',
    menuType: 'DIRECTORY',
    permissionCode: null,
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [
      {
        menuId: '2',
        parentId: '1',
        menuName: '菜单管理',
        menuType: 'MENU',
        permissionCode: 'sys:menu',
        displayOrder: 1,
        enableStatus: 'ENABLED',
        version: 0,
        createTime: '2027-01-01T10:01:00+08:00',
        children: [],
      },
      {
        menuId: '3',
        parentId: '1',
        menuName: '角色管理',
        menuType: 'MENU',
        permissionCode: 'sys:role',
        displayOrder: 2,
        enableStatus: 'ENABLED',
        version: 0,
        createTime: '2027-01-01T10:02:00+08:00',
        children: [],
      },
    ],
  }];
}

function treeResponse(menus: MenuTreeNode[]): AxiosResponse {
  return response(envelope(0, 'success', { menus: deepCopy(menus) }), 200);
}

function headerOf(config: AxiosRequestConfig, name: string): string | undefined {
  const headers = config.headers as unknown as Record<string, unknown> | undefined;
  if (!headers) {
    return undefined;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower) {
      return value === undefined || value === null ? undefined : String(value);
    }
  }
  return undefined;
}

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(MenuManagementPage, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

function findRow(wrapper: VueWrapper, menuName: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.menu-name').text() === menuName);
}

async function clickButton(root: VueWrapper | ReturnType<VueWrapper['find']>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeTruthy();
  await button!.trigger('click');
  await flushPromises();
}

describe('P05 菜单管理写操作与异常处理', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('新增、编辑、启停与删除幂等重放均展示重放提示而非新操作成功文案', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      const replayHeaders = { 'Idempotent-Replay': 'true' };
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(0, 'success', { menuId: '8', version: 0 }), 200, replayHeaders);
      }
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { menuId: '2', enableStatus: 'DISABLED', version: 1 }), 200, replayHeaders);
      }
      if (config.method?.toLowerCase() === 'put') {
        return response(envelope(0, 'success', { menuId: '2', version: 1 }), 200, replayHeaders);
      }
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', { affectedRoleCount: 1 }), 200, replayHeaders);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();

    await clickButton(wrapper, '新增菜单节点');
    await wrapper.find('#menuParentId').setValue('1');
    await wrapper.find('#menuType').setValue('MENU');
    await wrapper.find('#menuName').setValue('新菜单');
    await wrapper.find('#permissionCode').setValue('sys:new:menu');
    await wrapper.find('#displayOrder').setValue('1');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已创建菜单节点「新菜单」。');

    await clickButton(findRow(wrapper, '菜单管理')!, '编辑');
    await wrapper.find('#menuName').setValue('菜单管理改');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已保存菜单节点「菜单管理改」。');

    await clickButton(findRow(wrapper, '菜单管理')!, '停用');
    await clickButton(wrapper.find('[role="dialog"]'), '停用菜单节点');
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已停用菜单节点「菜单管理」。');

    await clickButton(findRow(wrapper, '角色管理')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除菜单节点');
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('同步清理 1 个角色的授权');
  });

  it('删除返回 100002 时清理认证状态并跳转登录页保留原地址', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/menus', component: { template: '<div />' } },
        { path: '/login', component: { template: '<div />' } },
      ],
    });
    await router.push('/menus');
    await router.isReady();
    const pinia = createPinia();
    setActivePinia(pinia);
    const authStore = useAuthStore();
    authStore.$patch({
      token: 'token-1',
      currentUser: { userId: '1', loginAccount: 'a***n', realName: '张*', deptId: '1' },
    });
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(100002, '未认证或凭证已过期', null), 401);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = mount(MenuManagementPage, { global: { plugins: [pinia, router] } });
    await flushPromises();
    await clickButton(findRow(wrapper, '角色管理')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除菜单节点');
    await flushPromises();

    expect(authStore.isAuthenticated).toBe(false);
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/menus');
    expect(wrapper.find('.page-error').text()).toContain('登录状态已失效，请重新登录。');
    wrapper.unmount();
  });

  it('停用与删除无输入操作返回 100005 展示无保留输入冲突文案与刷新数据按钮', async () => {
    let failStatus = true;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status') && failStatus) {
        failStatus = false;
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '菜单管理')!, '停用');
    await clickButton(wrapper.find('[role="dialog"]'), '停用菜单节点');

    expect(wrapper.find('.page-error').text()).toContain(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。',
    );
    expect(wrapper.find('.page-error').text()).not.toContain('你的输入已保留');
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(true);
    await clickButton(wrapper.find('.page-error'), '刷新数据');
    expect(wrapper.find('.page-error').exists()).toBe(false);
    expect(calls.filter((call) => call.method?.toLowerCase() === 'get').length).toBeGreaterThanOrEqual(2);
  });

  it('新增返回 100005 使用无 version 文案且不显示刷新数据按钮并保留输入', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(wrapper, '新增菜单节点');
    await wrapper.find('#menuParentId').setValue('1');
    await wrapper.find('#menuType').setValue('MENU');
    await wrapper.find('#menuName').setValue('新菜单');
    await wrapper.find('#permissionCode').setValue('sys:new:menu');
    await wrapper.find('#displayOrder').setValue('1');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.find('.form-error-summary').text()).toContain(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。',
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(false);
    expect((wrapper.find('#menuName').element as HTMLInputElement).value).toBe('新菜单');
  });

  it('按类型筛选后仍有原始子节点的行删除禁用并展示原因', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage();
    await wrapper.find('#menuTypeFilter').setValue('DIRECTORY');
    await flushPromises();

    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual(['系统管理']);
    const dirRow = findRow(wrapper, '系统管理')!;
    const deleteButton = dirRow.findAll('button').find((button) => button.text() === '删除')!;
    expect(deleteButton.attributes('disabled')).toBeDefined();
    expect(dirRow.text()).toContain('存在子节点，不可删除');
  });

  it('停用网络失败后页内重试复用同一幂等键与请求体并成功', async () => {
    let statusAttempt = 0;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
        statusAttempt += 1;
        if (statusAttempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { menuId: '2', enableStatus: 'DISABLED', version: 1 }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '菜单管理')!, '停用');
    await clickButton(wrapper.find('[role="dialog"]'), '停用菜单节点');

    expect(wrapper.find('.page-error').text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const firstStatusCall = calls.find((call) => call.url?.endsWith('/status'))!;
    await clickButton(wrapper.find('.page-error'), '重试');
    const statusCalls = calls.filter((call) => call.url?.endsWith('/status'));
    expect(statusCalls).toHaveLength(2);
    expect(headerOf(statusCalls[1], 'Idempotency-Key')).toBe(headerOf(firstStatusCall, 'Idempotency-Key'));
    expect(JSON.parse(String(statusCalls[1].data))).toEqual(JSON.parse(String(firstStatusCall.data)));
    expect(wrapper.find('.page-error').exists()).toBe(false);
    expect(wrapper.text()).toContain('已停用菜单节点「菜单管理」。');
  });

  it('启用直调网络失败后页内重试复用同一幂等键与请求体并成功', async () => {
    let statusAttempt = 0;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
        statusAttempt += 1;
        if (statusAttempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { menuId: '3', enableStatus: 'ENABLED', version: 1 }), 200);
      }
      const tree = sampleTree();
      tree[0].children[1].enableStatus = 'DISABLED';
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '角色管理')!, '启用');

    expect(wrapper.find('.page-error').text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const firstStatusCall = calls.find((call) => call.url?.endsWith('/status'))!;
    await clickButton(wrapper.find('.page-error'), '重试');
    const statusCalls = calls.filter((call) => call.url?.endsWith('/status'));
    expect(statusCalls).toHaveLength(2);
    expect(headerOf(statusCalls[1], 'Idempotency-Key')).toBe(headerOf(firstStatusCall, 'Idempotency-Key'));
    expect(JSON.parse(String(statusCalls[1].data))).toEqual({ enableStatus: 'ENABLED', version: 0 });
    expect(wrapper.find('.page-error').exists()).toBe(false);
    expect(wrapper.text()).toContain('已启用菜单节点「角色管理」。');
  });

  it('删除业务冲突展示页内错误，网络失败保留幂等键并支持页内重试', async () => {
    let deleteAttempt = 0;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        deleteAttempt += 1;
        if (deleteAttempt === 1) {
          return response(envelope(140010, '存在子节点，不可删除', null), 409);
        }
        if (deleteAttempt === 2) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { affectedRoleCount: 0 }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();

    await clickButton(findRow(wrapper, '角色管理')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除菜单节点');
    expect(wrapper.find('.page-error').text()).toContain('存在子节点，不可删除。');

    await clickButton(findRow(wrapper, '角色管理')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除菜单节点');
    expect(wrapper.find('.page-error').text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const deleteCalls = calls.filter((call) => call.method?.toLowerCase() === 'delete');
    expect(deleteCalls).toHaveLength(2);
    await clickButton(wrapper.find('.page-error'), '重试');
    const retried = calls.filter((call) => call.method?.toLowerCase() === 'delete');
    expect(retried).toHaveLength(3);
    expect(JSON.parse(String(retried[2].data ?? 'null'))).toBeNull();
    expect(retried[2].params).toEqual(retried[1].params);
    const keyOf = (config: AxiosRequestConfig) => {
      const headers = config.headers as Record<string, unknown> | undefined;
      return headers?.['Idempotency-Key'];
    };
    expect(keyOf(retried[2])).toBe(keyOf(retried[1]));
    expect(wrapper.text()).toContain('已删除菜单节点「角色管理」，同步清理 0 个角色的授权。');
  });

  it('状态与删除权限或参数失败展示页内错误提示', async () => {
    let statusCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
        statusCalls += 1;
        return response(envelope(100003, '无操作权限', null), 403);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    const enableRow = findRow(wrapper, '菜单管理')!;
    const statusButton = enableRow.findAll('button').find((button) => button.text() === '停用')!;
    await statusButton.trigger('click');
    await flushPromises();
    await clickButton(wrapper.find('[role="dialog"]'), '停用菜单节点');
    expect(statusCalls).toBe(1);
    expect(wrapper.find('.page-error').text()).toContain('无权限执行该操作。');
  });

  it('轻提示在 4 秒后自动消失', async () => {
    let timerCallback: (() => void) | null = null;
    const originalSetTimeout = globalThis.setTimeout;
    const originalClearTimeout = globalThis.clearTimeout;
    globalThis.setTimeout = ((callback: () => void) => {
      timerCallback = callback;
      return 1 as unknown as ReturnType<typeof setTimeout>;
    }) as typeof setTimeout;
    globalThis.clearTimeout = (() => undefined) as typeof clearTimeout;
    try {
      apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
        if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
          return response(envelope(0, 'success', { menuId: '2', enableStatus: 'DISABLED', version: 1 }), 200);
        }
        return treeResponse(sampleTree());
      };
      const wrapper = await mountPage();
      await clickButton(findRow(wrapper, '菜单管理')!, '停用');
      await clickButton(wrapper.find('[role="dialog"]'), '停用菜单节点');
      expect(wrapper.text()).toContain('已停用菜单节点「菜单管理」。');
      expect(timerCallback).not.toBeNull();
      timerCallback!();
      await flushPromises();
      expect(wrapper.text()).not.toContain('已停用菜单节点「菜单管理」。');
    } finally {
      globalThis.setTimeout = originalSetTimeout;
      globalThis.clearTimeout = originalClearTimeout;
    }
  });
});
