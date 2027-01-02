import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { createMemoryHistory, createRouter } from 'vue-router';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { apiClient, getMemoryToken, setMemoryToken } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import { useAuditStore } from '@/stores/audit';
import AuditLogPage from '@/views/audit/AuditLogPage.vue';
import {
  csvBlob,
  headerOf,
  jsonBlob,
  response,
  stubDownload,
} from './testHelpers';

const operationPage = {
  total: 1,
  totalCapped: false,
  list: [{
    logId: '2000000000000000001',
    operateTime: '2026-12-02T08:00:00+08:00',
    operatorId: '1',
    operatorAccount: 'a***n',
    sourceIp: '10.0.0.4',
    moduleType: 'USER' as const,
    operationType: 'CREATE' as const,
    targetType: 'USER' as const,
    targetId: '101',
    targetName: '张*',
    resultStatus: 'SUCCESS' as const,
    changeBefore: '',
    changeAfter: '',
    extraInfo: '',
    failureReason: '',
  }],
  nextCursor: null,
};

const loginPage = {
  total: 1,
  totalCapped: false,
  list: [{
    logId: '3000000000000000001',
    operateTime: '2026-12-01T10:00:00+08:00',
    loginAccount: 'z***n',
    eventType: 'LOGIN_FAILURE' as const,
    sourceIp: '10.0.0.1',
    resultStatus: 'FAILURE' as const,
    failureReason: '密码错误',
    operatorId: '0',
    operatorAccount: '',
  }],
  nextCursor: null,
};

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
  return { wrapper, router, pinia };
}

function defaultAdapter(calls: AxiosRequestConfig[]) {
  return async (config: AxiosRequestConfig): Promise<AxiosResponse> => {
    calls.push(config);
    if (config.url === '/v1/audit/operation-logs') {
      return response({ code: 0, message: 'success', data: operationPage, traceId: 't-op' }, 200);
    }
    if (config.url === '/v1/audit/login-logs') {
      return response({ code: 0, message: 'success', data: loginPage, traceId: 't-login' }, 200);
    }
    if (config.url === '/v1/audit/operation-logs/export') {
      return response(csvBlob('logId\r\n'), 200, {
        'content-type': 'text/csv; charset=UTF-8',
        'content-disposition': 'attachment; filename="operation-logs.csv"',
      });
    }
    if (config.url === '/v1/audit/login-logs/export') {
      return response(csvBlob('logId\r\n'), 200, {
        'content-type': 'text/csv; charset=UTF-8',
        'content-disposition': 'attachment; filename="login-logs.csv"',
      });
    }
    return response({ code: 0, message: 'success', data: null, traceId: 't' }, 200);
  };
}

describe('P11A/P11B 审计日志导出页面交互', () => {
  let restoreDownload: (() => void) | null = null;

  afterEach(() => {
    vi.useRealTimers();
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
    restoreDownload?.();
    restoreDownload = null;
    document.body.innerHTML = '';
  });

  it('仅具备 sys:audit:export 时显示页头导出 CSV 主按钮', async () => {
    apiClient.defaults.adapter = defaultAdapter([]);
    const without = await setupPage(['sys:audit:query']);
    expect(without.wrapper.findAll('button').some((button) => button.text() === '导出 CSV')).toBe(false);
    without.wrapper.unmount();

    const withPermission = await setupPage(['sys:audit:query', 'sys:audit:export']);
    expect(withPermission.wrapper.findAll('button').some((button) => button.text() === '导出 CSV')).toBe(true);
    withPermission.wrapper.unmount();
  });

  it('操作审计导出按当前筛选发送空/非空条件并成功下载与显示提示', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = defaultAdapter(calls);
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:audit:export']);
    await wrapper.find('#auditOperatorAccountFilter').setValue(' admin ');
    await wrapper.find('#auditModuleFilter').setValue('USER');
    await wrapper.find('#auditResultStatusFilter').setValue('SUCCESS');

    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!;
    await exportButton.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('导出操作审计记录？');
    expect(wrapper.text()).toContain('操作人账号：admin；模块：用户管理；结果：成功');
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();

    const exportCall = calls.find((call) => call.url === '/v1/audit/operation-logs/export')!;
    expect(exportCall).toBeDefined();
    expect(JSON.parse(String(exportCall.data))).toEqual({
      operatorAccount: 'admin',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    });
    expect(headerOf(exportCall, 'Idempotency-Key')).toBeUndefined();
    expect(stub.downloads).toEqual(['operation-logs.csv']);
    expect(wrapper.text()).toContain('导出已开始，文件将自动下载；已记录导出审计。');
    expect(wrapper.text()).not.toContain('导出操作审计记录？');
    wrapper.unmount();
  });

  it('成功轻提示 4 秒后自动消失', async () => {
    vi.useFakeTimers();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = defaultAdapter(calls);
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:audit:export']);
    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();
    expect(wrapper.findAll('[role="status"]').some((node) => node.text().includes('导出已开始，文件将自动下载；已记录导出审计。'))).toBe(true);

    await vi.advanceTimersByTimeAsync(4000);
    await flushPromises();
    expect(wrapper.text()).not.toContain('导出已开始，文件将自动下载；已记录导出审计。');
    wrapper.unmount();
  });

  it('导出成功轻提示在卸载时清理 store，已有提示重入挂载后重新计时 4 秒', async () => {
    vi.useFakeTimers();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = defaultAdapter(calls);
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const { wrapper, router, pinia } = await setupPage(['sys:audit:query', 'sys:audit:export']);
    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();
    const store = useAuditStore();
    expect(store.exportNotice).toBe('导出已开始，文件将自动下载；已记录导出审计。');

    wrapper.unmount();
    expect(store.exportNotice).toBe('');

    store.exportNotice = '重入保留提示';
    const reentered = mount(AuditLogPage, { global: { plugins: [pinia, router] } });
    await flushPromises();
    expect(reentered.text()).toContain('重入保留提示');
    await vi.advanceTimersByTimeAsync(3999);
    await flushPromises();
    expect(reentered.text()).toContain('重入保留提示');
    await vi.advanceTimersByTimeAsync(1);
    await flushPromises();
    expect(store.exportNotice).toBe('');
    expect(reentered.text()).not.toContain('重入保留提示');
    reentered.unmount();
  });

  it('登录日志标签导出使用登录筛选与 login-logs.csv', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = defaultAdapter(calls);
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:audit:export']);
    const loginTab = wrapper.findAll('[role="tab"]').find((tab) => tab.text() === '登录日志')!;
    await loginTab.trigger('click');
    await flushPromises();
    await wrapper.find('#auditLoginAccountFilter').setValue('zhangsan');
    await wrapper.find('#auditEventTypeFilter').setValue('LOGIN_SUCCESS');

    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('导出登录日志？');
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();

    const exportCall = calls.find((call) => call.url === '/v1/audit/login-logs/export')!;
    expect(JSON.parse(String(exportCall.data))).toEqual({
      loginAccount: 'zhangsan',
      eventType: 'LOGIN_SUCCESS',
    });
    expect(stub.downloads).toEqual(['login-logs.csv']);
    wrapper.unmount();
  });

  it('无权限/并发超限/导出失败/流中断展示对应持久错误并支持重试与关闭', async () => {
    const calls: AxiosRequestConfig[] = [];
    let exportAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/audit/operation-logs') {
        return response({ code: 0, message: 'success', data: operationPage, traceId: 't-op' }, 200);
      }
      if (config.url === '/v1/audit/operation-logs/export') {
        exportAttempt += 1;
        if (exportAttempt === 1) {
          return response(
            jsonBlob({ code: 100003, message: '无操作权限', data: null, traceId: 't-100003' }),
            403,
            { 'content-type': 'application/json' },
          );
        }
        if (exportAttempt === 2) {
          return response(
            jsonBlob({ code: 170004, message: '导出并发超限，请稍后重试', data: null, traceId: 't-170004' }),
            429,
            { 'content-type': 'application/json' },
          );
        }
        if (exportAttempt === 3) {
          return response(
            jsonBlob({ code: 170003, message: '导出失败', data: null, traceId: 't-170003' }),
            500,
            { 'content-type': 'application/json' },
          );
        }
        throw new Error('connection reset');
      }
      return response({ code: 0, message: 'success', data: loginPage, traceId: 't-login' }, 200);
    };
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:audit:export']);

    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();
    const confirm = () => wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm().trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="alert"]').text()).toContain('无导出权限，未生成文件；本次尝试将记录失败操作审计。');

    await wrapper.findAll('button').find((button) => button.text() === '重试')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="alert"]').text()).toBe('导出并发超限，请稍后重试。');

    await wrapper.findAll('button').find((button) => button.text() === '重试')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="alert"]').text()).toBe('导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。');

    await wrapper.findAll('button').find((button) => button.text() === '重试')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="alert"]').text())
      .toBe('导出中断，文件可能不完整；系统将尝试追加失败审计，请重新导出。');

    await wrapper.findAll('button').find((button) => button.text() === '关闭')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).not.toContain('导出操作审计记录？');
    wrapper.unmount();
  });

  it('时间范围单边或非法时显示字段错误且不发起导出请求', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = defaultAdapter(calls);
    const { wrapper } = await setupPage(['sys:audit:query', 'sys:audit:export']);
    await wrapper.find('#auditStartTimeFilter').setValue('2026-12-02T00:00');
    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('开始时间与结束时间必须同时提供或同时省略。');
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();
    expect(calls.filter((call) => call.url === '/v1/audit/operation-logs/export')).toHaveLength(0);
    wrapper.unmount();
  });

  it('导出返回 100002 时清理令牌并跳转登录保留当前地址', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/audit/operation-logs') {
        return response({ code: 0, message: 'success', data: operationPage, traceId: 't-op' }, 200);
      }
      if (config.url === '/v1/audit/operation-logs/export') {
        return response(
          jsonBlob({ code: 100002, message: '未认证或凭证已过期', data: null, traceId: 't-100002' }),
          401,
          { 'content-type': 'application/json' },
        );
      }
      return response({ code: 0, message: 'success', data: loginPage, traceId: 't-login' }, 200);
    };
    setMemoryToken('expired-token');
    const { wrapper, router } = await setupPage(['sys:audit:query', 'sys:audit:export']);

    await wrapper.findAll('button').find((button) => button.text() === '导出 CSV')!.trigger('click');
    await flushPromises();
    const confirm = wrapper.findAll('button').filter((button) => button.text() === '导出 CSV').at(-1)!;
    await confirm.trigger('click');
    await flushPromises();

    expect(getMemoryToken()).toBeNull();
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/audit');
    const store = useAuditStore();
    expect(store.exportErrorCode).toBeNull();
    expect(store.exportError).toBe('');
    expect(store.exportOpen).toBe(false);
    expect(store.exportLoading).toBe(false);
    expect(store.exportNotice).toBe('');
    expect(store.operation.ready).toBe(false);
    expect(store.operation.list).toEqual([]);
    wrapper.unmount();
  });
});
