import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { nextTick } from 'vue';

import { apiClient } from '@/api/http';
import RoleManagementPage from '@/views/role/RoleManagementPage.vue';

function response(data: unknown, status: number): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: {} as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-role-page' };
}

function role(overrides: Record<string, unknown> = {}) {
  return {
    roleId: '2',
    roleName: '运营',
    roleCode: 'OPERATOR',
    enableStatus: 'ENABLED',
    dataScopeType: 'SELF',
    customDeptIds: [],
    remark: '负责运营',
    isBuiltin: false,
    userCount: 0,
    version: 0,
    ...overrides,
  };
}

function sampleRoles() {
  return [
    role({
      roleId: '1', roleName: '超级管理员', roleCode: 'SUPER_ADMIN', isBuiltin: true,
      dataScopeType: 'ALL', userCount: 1, remark: '内置角色',
    }),
    role({ roleId: '2', roleName: '运营', roleCode: 'OPERATOR', userCount: 1 }),
    role({
      roleId: '3', roleName: '审计', roleCode: 'AUDITOR', enableStatus: 'DISABLED',
      dataScopeType: 'CUSTOM', customDeptIds: ['1', '2'], version: 3,
    }),
  ];
}

async function mountPage(props: Record<string, unknown> = {}) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(RoleManagementPage, { props, global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

function findRow(wrapper: ReturnType<typeof mount>, name: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.role-name').text() === name);
}

describe('P04 角色管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载展示页头、排序说明、角色列、内置与关联用户禁用原因', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { total: 3, list: sampleRoles() }), 200);
    const wrapper = await mountPage();

    expect(wrapper.find('h1').text()).toBe('角色管理');
    expect(wrapper.text()).toContain('角色是权限项与数据范围的集合；变更对关联用户后续访问立即生效，无需重新登录。');
    expect(wrapper.text()).toContain('排序：创建时间降序');
    expect(wrapper.text()).toContain('共 3 条');
    expect(wrapper.text()).toContain('角色名称（精确匹配）');
    expect(wrapper.text()).toContain('角色编码（精确匹配）');
    expect(wrapper.find('#rolePageSize').element).toBeTruthy();
    for (const header of ['角色', '状态', '数据范围', '操作']) {
      expect(wrapper.find('thead').text()).toContain(header);
    }
    const builtinRow = findRow(wrapper, '超级管理员')!;
    expect(builtinRow.text()).toContain('内置');
    expect(builtinRow.text()).toContain('内置角色：不可编辑、停用、删除或修改权限项');
    expect(builtinRow.findAll('button').every((button) => button.attributes('disabled') !== undefined)).toBe(true);
    const operatorRow = findRow(wrapper, '运营')!;
    expect(operatorRow.text()).toContain('存在关联用户，不可删除');
    expect(operatorRow.findAll('button').find((button) => button.text() === '删除')!.attributes('disabled'))
      .toBeDefined();
    const auditorRow = findRow(wrapper, '审计')!;
    expect(auditorRow.find('.status-badge').text()).toBe('停用');
    expect(auditorRow.text()).toContain('自定义部门（2 个）');
  });

  it('筛选查询与清除全部筛选向接口传递精确匹配参数', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [role()] }), 200);
    };
    const wrapper = await mountPage();

    await wrapper.find('#roleNameFilter').setValue('运营');
    await wrapper.find('#roleCodeFilter').setValue('OPERATOR');
    await wrapper.find('#enableStatusFilter').setValue('ENABLED');
    const query = wrapper.findAll('button').find((button) => button.text() === '查询');
    await query!.trigger('click');
    await flushPromises();

    expect(calls.at(-1)?.params).toEqual({
      roleName: '运营', roleCode: 'OPERATOR', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20,
    });
    expect(wrapper.text()).toContain('已选条件：');
    expect(wrapper.findAll('.filter-chip')).toHaveLength(3);
    const removeCode = wrapper.find('.filter-chip button[aria-label*="角色编码"]');
    await removeCode.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toEqual({
      roleName: '运营', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20,
    });
    const clear = wrapper.findAll('button').find((button) => button.text() === '清除全部筛选');
    await clear!.trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('支持每页条数切换并按有无筛选区分空态', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    expect(wrapper.text()).toContain('暂无角色');
    expect(wrapper.text()).toContain('创建角色以分配权限项与数据范围。');
    await wrapper.find('#roleNameFilter').setValue('不存在');
    const query = wrapper.findAll('button').find((button) => button.text() === '查询');
    await query!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('没有符合筛选条件的角色');
    const clear = wrapper.findAll('button').find((button) => button.text() === '清除全部筛选');
    await clear!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('暂无角色');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [role()] }), 200);
    };
    const queryAgain = wrapper.findAll('button').find((button) => button.text() === '查询');
    await queryAgain!.trigger('click');
    await flushPromises();
    await wrapper.find('#rolePageSize').setValue('50');
    await flushPromises();
    expect(calls.at(-1)?.params).toEqual({ pageNum: 1, pageSize: 50 });
  });

  it('只读属性或仅 list 权限时隐藏写操作并显示只读提示', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { total: 1, list: [role()] }), 200);
    const readOnlyWrapper = await mountPage({ readOnly: true });
    expect(readOnlyWrapper.text()).toContain('只读模式：当前账号仅可查看角色列表，创建与配置入口已隐藏。');
    expect(readOnlyWrapper.findAll('button').some((button) => button.text() === '新增角色')).toBe(false);
    expect(readOnlyWrapper.findAll('tbody button').some((button) => button.text() === '配置')).toBe(false);

    const limitedWrapper = await mountPage({ permissions: ['sys:role:list'] });
    expect(limitedWrapper.text()).toContain('只读模式');
    expect(limitedWrapper.findAll('button').some((button) => button.text() === '新增角色')).toBe(false);
  });

  it('首次加载显示骨架，失败展示错误并可重试，403 展示无权限与退出事件', async () => {
    let resolveFirst: () => void = () => undefined;
    apiClient.defaults.adapter = () =>
      new Promise<AxiosResponse>((resolve) => {
        resolveFirst = () => resolve(response(envelope(100500, '系统内部错误', null), 500));
      });
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleManagementPage, { global: { plugins: [pinia] } });
    await nextTick();
    expect(wrapper.text()).toContain('正在校验会话并加载权限…');
    expect(wrapper.findAll('.skeleton-row')).toHaveLength(6);
    expect(wrapper.find('.skeleton-card').attributes('aria-busy')).toBe('true');
    resolveFirst();
    await flushPromises();
    expect(wrapper.text()).toContain('角色列表加载失败。请稍后重试，或联系管理员检查服务状态。');
    expect(wrapper.text()).toContain('重试');

    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.params?.pageNum === 1) {
        return response(envelope(0, 'success', { total: 1, list: [role()] }), 200);
      }
      return response(envelope(0, 'success', { total: 1, list: [role()] }), 200);
    };
    const retry = wrapper.findAll('button').find((button) => button.text() === '重试');
    await retry!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('运营');

    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const forbidden = await mountPage();
    expect(forbidden.text()).toContain('无权限访问');
    expect(forbidden.text()).toContain('缺少角色管理查询权限（sys:role:list）');
    const logout = forbidden.findAll('button').find((button) => button.text() === '退出登录');
    await logout!.trigger('click');
    expect(forbidden.emitted('logout')).toBeTruthy();
  });
});
