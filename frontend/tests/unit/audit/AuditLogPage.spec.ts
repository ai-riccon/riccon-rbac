import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { createMemoryHistory, createRouter } from 'vue-router';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient, getMemoryToken, setMemoryToken } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import { useAuditStore } from '@/stores/audit';
import AuditLogPage from '@/views/audit/AuditLogPage.vue';
import { envelope, fullAccount, loginPage, operationItem, operationPage, response } from './testHelpers';

async function setupPage(permissions: string[] = ['sys:audit:query']) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authz = useAuthzStore();
  authz.permissionCodes = permissions;
  authz.loaded = true;
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div>home</div>' } },
      { path: '/audit', component: AuditLogPage },
      { path: '/login', component: { template: '<div>login</div>' } },
    ],
  });
  await router.push('/audit');
  await router.isReady();
  const wrapper = mount(AuditLogPage, { global: { plugins: [pinia, router] } });
  await flushPromises();
  return { wrapper, router, authz, pinia };
}

describe('P11A/P11B 审计日志页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('加载操作审计列表展示脱敏字段并切换登录日志标签', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/audit/operation-logs') {
        return response(envelope(0, 'success', operationPage()), 200);
      }
      if (config.url === '/v1/audit/login-logs') {
        return response(envelope(0, 'success', loginPage()), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };
    const { wrapper } = await setupPage();
    expect(wrapper.find('h1').text()).toBe('审计日志');
    expect(wrapper.text()).toContain('审计日志仅支持查询与导出，不提供修改或删除（含超级管理员）');
    expect(wrapper.text()).toContain('a***n');
    expect(wrapper.text()).toContain('张*');
    expect(wrapper.text()).not.toContain('查看完整操作人账号');

    const loginTab = wrapper.findAll('[role="tab"]').find((tab) => tab.text() === '登录日志')!;
    await loginTab.trigger('click');
    await flushPromises();
    expect(calls.some((call) => call.url === '/v1/audit/login-logs')).toBe(true);
    expect(wrapper.text()).toContain('z***n');
    expect(wrapper.text()).toContain('密码错误');
  });

  it('筛选时间范围非法时阻止请求并显示字段旁错误，清除筛选恢复默认查询', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', operationPage({ total: 0, list: [] })), 200);
    };
    const { wrapper } = await setupPage();
    expect(wrapper.text()).toContain('暂无操作审计记录');
    await wrapper.find('#auditStartTimeFilter').setValue('2026-12-02T10:00');
    await wrapper.find('#auditEndTimeFilter').setValue('2026-12-02T10:00');
    const before = calls.length;
    await wrapper.findAll('button').find((button) => button.text() === '查询')!.trigger('click');
    await flushPromises();
    expect(calls.length).toBe(before);
    expect(wrapper.text()).toContain('时间范围不合法：结束时间必须晚于开始时间。');
    expect(wrapper.find('#auditStartTimeFilter').attributes('aria-invalid')).toBe('true');

    await wrapper.findAll('button').find((button) => button.text() === '清除全部筛选')!.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toMatchObject({ pageNum: 1, pageSize: 20 });
  });

  it('详情抽屉只读展示字段，具备敏感权限时查看完整账号成功并显示审计提示，关闭清除', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/audit/operation-logs') {
        return response(envelope(0, 'success', operationPage({
          list: [operationItem({ changeAfter: '{"loginAccount":"t***5"}' })],
        })), 200);
      }
      if (config.url === '/v1/audit/full-accounts') {
        return response(envelope(0, 'success', fullAccount({ logType: 'OPERATION_LOG', operatorAccount: 'admin', loginAccount: null })), 200);
      }
      return response(envelope(0, 'success', loginPage()), 200);
    };
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:sensitive-data:view']);
    await wrapper.findAll('button').find((button) => button.text() === '详情')!.trigger('click');
    expect(wrapper.text()).toContain('操作审计详情');
    expect(wrapper.text()).toContain('只读详情：日志不可修改或删除。');
    expect(wrapper.text()).toContain('t***5');
    const fullButton = wrapper.findAll('button').find((button) => button.text() === '查看完整操作人账号')!;
    await fullButton.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('完整账号已显示；本次查看已记录操作审计（操作类型：查看完整信息）。');
    expect(wrapper.text()).toContain('操作人账号：admin');

    await wrapper.findAll('button').find((button) => button.text() === '关闭')!.trigger('click');
    expect(wrapper.text()).not.toContain('操作人账号：admin');
    const store = useAuditStore();
    expect(store.fullAccountData).toBeNull();
  });

  it('无权限与加载失败显示对应状态与操作入口', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/audit/operation-logs') {
        return response(envelope(100003, '无操作权限', null), 403);
      }
      return response(envelope(0, 'success', loginPage()), 200);
    };
    const first = await setupPage();
    expect(first.wrapper.text()).toContain('无权限访问。当前账号缺少审计日志查询权限（sys:audit:query）。');
    expect(first.wrapper.findAll('button').some((button) => button.text() === '返回上一个可用页面')).toBe(true);
    expect(first.wrapper.findAll('button').some((button) => button.text() === '退出登录')).toBe(true);

    apiClient.defaults.adapter = async () => response(envelope(100500, '系统内部错误', null), 500);
    const second = await setupPage();
    expect(second.wrapper.text()).toContain('操作审计加载失败。请稍后重试；若持续失败请联系管理员。');
    expect(second.wrapper.findAll('button').some((button) => button.text() === '重试')).toBe(true);
  });

  it('分页与游标按钮按封顶状态显示并请求下一页', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', operationPage({
        total: 10001,
        totalCapped: true,
        nextCursor: 'cursor-1',
        list: [operationItem()],
      })), 200);
    };
    const { wrapper } = await setupPage();
    expect(wrapper.text()).toContain('共 10,000+ 条（封顶）');
    const next = wrapper.findAll('button').find((button) => button.text() === '下一页（游标）')!;
    await next.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toMatchObject({ cursor: 'cursor-1', pageSize: 20 });
  });

  it('170002 分页错误状态提供回到第 1 页并按第 1 页重新查询', async () => {
    const calls: AxiosRequestConfig[] = [];
    let operationCalls = 0;
    let loginCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/audit/operation-logs') {
        operationCalls += 1;
        return operationCalls === 1
          ? response(envelope(170002, '分页参数不合法', null), 400)
          : response(envelope(0, 'success', operationPage()), 200);
      }
      if (config.url === '/v1/audit/login-logs') {
        loginCalls += 1;
        return loginCalls === 1
          ? response(envelope(170002, '分页参数不合法', null), 400)
          : response(envelope(0, 'success', loginPage()), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };
    const { wrapper } = await setupPage();
    expect(wrapper.text()).toContain('分页参数不合法或游标已失效，请回到第 1 页重新查询。');
    const operationReset = wrapper.findAll('button').find((button) => button.text() === '回到第 1 页');
    expect(operationReset).toBeDefined();
    await operationReset!.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toMatchObject({ pageNum: 1, pageSize: 20 });
    expect(wrapper.text()).toContain('a***n');

    const loginTab = wrapper.findAll('[role="tab"]').find((tab) => tab.text() === '登录日志')!;
    await loginTab.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('分页参数不合法或游标已失效，请回到第 1 页重新查询。');
    const loginReset = wrapper.findAll('button').find((button) => button.text() === '回到第 1 页');
    expect(loginReset).toBeDefined();
    await loginReset!.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toMatchObject({ pageNum: 1 });
    expect(wrapper.text()).toContain('z***n');
  });

  it('完整账号返回 100002 时清理令牌并跳转登录且保留当前地址', async () => {
    setMemoryToken('expired-token');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/audit/operation-logs') {
        return response(envelope(0, 'success', operationPage({ list: [operationItem()] })), 200);
      }
      if (config.url === '/v1/audit/full-accounts') {
        return response(envelope(100002, '未认证或凭证已过期', null), 401);
      }
      return response(envelope(0, 'success', loginPage()), 200);
    };
    const { wrapper, router } = await setupPage(['sys:audit:query', 'sys:sensitive-data:view']);
    await wrapper.findAll('button').find((button) => button.text() === '详情')!.trigger('click');
    const fullButton = wrapper.findAll('button').find((button) => button.text() === '查看完整操作人账号')!;
    await fullButton.trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/audit');
    expect(getMemoryToken()).toBeNull();
  });

  it('100002 重置 audit store，重新登录返回 /audit 自动重新加载且无残留弹窗与错误', async () => {
    setMemoryToken('expired-token');
    let operationCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/audit/operation-logs') {
        operationCalls += 1;
        return response(envelope(0, 'success', operationPage({ list: [operationItem()] })), 200);
      }
      if (config.url === '/v1/audit/login-logs') {
        return response(envelope(0, 'success', loginPage()), 200);
      }
      if (config.url === '/v1/audit/full-accounts') {
        return response(envelope(100002, '未认证或凭证已过期', null), 401);
      }
      return response(envelope(0, 'success', null), 200);
    };
    const { wrapper, router, authz, pinia } = await setupPage(['sys:audit:query', 'sys:sensitive-data:view']);
    await wrapper.findAll('button').find((button) => button.text() === '详情')!.trigger('click');
    const fullButton = wrapper.findAll('button').find((button) => button.text() === '查看完整操作人账号')!;
    await fullButton.trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/login');
    const store = useAuditStore();
    expect(store.fullAccountOpen).toBe(false);
    expect(store.fullAccountLoading).toBe(false);
    expect(store.fullAccountData).toBeNull();
    expect(store.fullAccountError).toBe('');
    expect(store.fullAccountErrorCode).toBeNull();
    expect(store.operation.ready).toBe(false);
    expect(store.operation.list).toEqual([]);
    expect(store.operation.detail).toBeNull();
    wrapper.unmount();

    authz.$patch({ loaded: true, permissionCodes: ['sys:audit:query', 'sys:sensitive-data:view'] });
    await router.push('/audit');
    await router.isReady();
    const before = operationCalls;
    const reentered = mount(AuditLogPage, { global: { plugins: [pinia, router] } });
    await flushPromises();
    expect(operationCalls).toBe(before + 1);
    expect(reentered.text()).toContain('a***n');
    expect(reentered.text()).not.toContain('完整审计账号');
    expect(reentered.find('[role="dialog"]').exists()).toBe(false);
    reentered.unmount();
  });
});
