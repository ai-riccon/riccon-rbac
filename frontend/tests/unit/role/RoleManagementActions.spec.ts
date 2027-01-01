import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import RoleManagementPage from '@/views/role/RoleManagementPage.vue';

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
  return { code, message, data, traceId: 'trace-role-actions' };
}

function baseRole(overrides: Record<string, unknown> = {}) {
  return {
    roleId: '2',
    roleName: '运营',
    roleCode: 'OPERATOR',
    enableStatus: 'ENABLED',
    dataScopeType: 'SELF',
    customDeptIds: [],
    remark: '',
    isBuiltin: false,
    userCount: 0,
    version: 0,
    ...overrides,
  };
}

async function mountPage(roles: ReturnType<typeof baseRole>[], props: Record<string, unknown> = {}) {
  const state = { roles: [...roles] };
  const calls: AxiosRequestConfig[] = [];
  apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
    calls.push(config);
    const method = config.method?.toLowerCase();
    if (method === 'get' && config.url === '/v1/roles') {
      return response(envelope(0, 'success', { total: state.roles.length, list: state.roles }), 200);
    }
    const statusMatch = /^\/v1\/roles\/(\d+)\/status$/.exec(config.url ?? '');
    if (method === 'put' && statusMatch) {
      const body = JSON.parse(String(config.data)) as { enableStatus: string; version: number };
      state.roles = state.roles.map((item) =>
        item.roleId === statusMatch[1]
          ? { ...item, enableStatus: body.enableStatus, version: body.version + 1 }
          : item);
      return response(envelope(0, 'success', {
        roleId: statusMatch[1], enableStatus: body.enableStatus, version: body.version + 1,
      }), 200);
    }
    const deleteMatch = /^\/v1\/roles\/(\d+)$/.exec(config.url ?? '');
    if (method === 'delete' && deleteMatch) {
      state.roles = state.roles.filter((item) => item.roleId !== deleteMatch[1]);
      return response(envelope(0, 'success', null), 200);
    }
    return response(envelope(100500, '系统内部错误', null), 500);
  };
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(RoleManagementPage, {
    props,
    global: { plugins: [pinia] },
    attachTo: document.body,
  });
  await flushPromises();
  return { wrapper, calls };
}

function findRow(wrapper: ReturnType<typeof mount>, name: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.role-name').text() === name);
}

function clickIn(root: ReturnType<typeof mount> | NonNullable<ReturnType<typeof findRow>>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  return button!;
}

describe('P04 角色管理页面操作', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('停用使用确认框且默认焦点取消，确认后提交目标状态与版本并更新列表', async () => {
    const { wrapper, calls } = await mountPage([baseRole()]);
    await clickIn(findRow(wrapper, '运营')!, '停用').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('停用角色「运营」？');
    expect(wrapper.text()).toContain('停用后该角色不再授予任何权限与数据范围，关联用户无需重新登录即立即失去该角色效果；可稍后重新启用。');
    expect(document.activeElement?.textContent?.trim()).toBe('取消');
    await clickIn(wrapper, '取消').trigger('click');
    expect(calls.some((call) => call.method?.toLowerCase() === 'put')).toBe(false);

    await clickIn(findRow(wrapper, '运营')!, '停用').trigger('click');
    await flushPromises();
    await clickIn(wrapper, '停用角色').trigger('click');
    await flushPromises();

    const put = calls.find((call) => call.method?.toLowerCase() === 'put');
    expect(put?.url).toBe('/v1/roles/2/status');
    expect(JSON.parse(String(put!.data))).toEqual({ enableStatus: 'DISABLED', version: 0 });
    expect(findRow(wrapper, '运营')!.find('.status-badge').text()).toBe('停用');
  });

  it('启用直接调用不弹确认框，并按权限隐藏配置与删除操作', async () => {
    const { wrapper, calls } = await mountPage(
      [baseRole({ roleId: '3', roleName: '审计', roleCode: 'AUDITOR', enableStatus: 'DISABLED', version: 2 })],
      { permissions: ['sys:role:list', 'sys:role:status'] },
    );
    const auditRow = findRow(wrapper, '审计')!;
    expect(auditRow.findAll('button').some((button) => button.text() === '配置')).toBe(false);
    expect(auditRow.findAll('button').some((button) => button.text() === '删除')).toBe(false);
    await clickIn(auditRow, '启用').trigger('click');
    await flushPromises();

    expect(wrapper.text()).not.toContain('启用角色「审计」？');
    const put = calls.find((call) => call.method?.toLowerCase() === 'put');
    expect(put?.url).toBe('/v1/roles/3/status');
    expect(JSON.parse(String(put!.data))).toEqual({ enableStatus: 'ENABLED', version: 2 });
    expect(findRow(wrapper, '审计')!.find('.status-badge').text()).toBe('启用');
  });

  it('删除使用确认框，确认后携带 version 查询参数并移除角色', async () => {
    const { wrapper, calls } = await mountPage([baseRole({ roleId: '3', roleName: '审计', version: 2 })]);
    await clickIn(findRow(wrapper, '审计')!, '删除').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('删除角色「审计」？');
    expect(wrapper.text()).toContain('删除后将同步移除该角色的权限项与数据范围配置，此操作不可撤销。');
    await clickIn(wrapper, '删除角色').trigger('click');
    await flushPromises();

    const del = calls.find((call) => call.method?.toLowerCase() === 'delete');
    expect(del?.url).toBe('/v1/roles/3');
    expect(del?.params).toEqual({ version: 2 });
    expect(findRow(wrapper, '审计')).toBeUndefined();
  });

  it('停用提交期间确认按钮与行按钮带 aria-busy 与加载文案', async () => {
    let release: () => void = () => undefined;
    const role = baseRole();
    const pinia = createPinia();
    setActivePinia(pinia);
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'get' && config.url === '/v1/roles') {
        return response(envelope(0, 'success', { total: 1, list: [role] }), 200);
      }
      return new Promise<AxiosResponse>((resolve) => {
        release = () => resolve(response(envelope(0, 'success', {
          roleId: '2', enableStatus: 'DISABLED', version: 1,
        }), 200));
      });
    };
    const wrapper = mount(RoleManagementPage, {
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();
    await findRow(wrapper, '运营')!.findAll('button').find((button) => button.text() === '停用')!.trigger('click');
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '停用角色')!.trigger('click');
    await flushPromises();
    const confirmButton = wrapper.find('.confirm-dialog .danger-button');
    expect(confirmButton.exists()).toBe(true);
    expect(confirmButton.text()).toBe('处理中…');
    expect(confirmButton.attributes('disabled')).toBeDefined();
    expect(confirmButton.attributes('aria-busy')).toBe('true');
    const row = findRow(wrapper, '运营')!;
    expect(row.findAll('button').some((button) => button.attributes('aria-busy') === 'true')).toBe(true);
    release();
    await flushPromises();
    expect(wrapper.find('.confirm-dialog').exists()).toBe(false);
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('启用返回重放标记时展示重放提示，删除 130008 时展示错误并刷新列表', async () => {
    const calls: AxiosRequestConfig[] = [];
    const state = {
      roles: [
        baseRole({ roleId: '3', roleName: '审计', roleCode: 'AUDITOR', enableStatus: 'DISABLED', version: 2 }),
        baseRole({ roleId: '2', roleName: '运营', roleCode: 'OPERATOR', userCount: 0 }),
      ],
    };
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'get' && config.url === '/v1/roles') {
        return response(envelope(0, 'success', { total: state.roles.length, list: state.roles }), 200);
      }
      if (config.method?.toLowerCase() === 'put' && config.url === '/v1/roles/3/status') {
        const body = JSON.parse(String(config.data)) as { enableStatus: string; version: number };
        state.roles = state.roles.map((item) =>
          item.roleId === '3'
            ? { ...item, enableStatus: body.enableStatus, version: body.version + 1 }
            : item);
        return response(envelope(0, 'success', {
          roleId: '3', enableStatus: 'ENABLED', version: 3,
        }), 200, { 'Idempotent-Replay': 'true' });
      }
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(130008, '角色存在关联用户，不可删除', null), 409);
      }
      return response(envelope(100500, '系统内部错误', null), 500);
    };
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleManagementPage, {
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();
    await clickIn(findRow(wrapper, '审计')!, '启用').trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    const getCountBeforeDelete = calls.filter((call) => call.method?.toLowerCase() === 'get').length;
    await clickIn(findRow(wrapper, '运营')!, '删除').trigger('click');
    await flushPromises();
    await clickIn(wrapper, '删除角色').trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('角色存在关联用户，不可删除。');
    expect(calls.filter((call) => call.method?.toLowerCase() === 'get').length)
      .toBeGreaterThan(getCountBeforeDelete);
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('无权限用户新增、配置入口隐藏且内置角色行操作禁用', async () => {
    const { wrapper } = await mountPage(
      [baseRole({ roleId: '1', roleName: '超级管理员', roleCode: 'SUPER_ADMIN', isBuiltin: true })],
      { permissions: ['sys:role:list'] },
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '新增角色')).toBe(false);
    const row = findRow(wrapper, '超级管理员')!;
    expect(row.findAll('button').every((button) => button.attributes('disabled') !== undefined)).toBe(true);
  });
});
