import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import RoleCreateDrawer from '@/views/role/RoleCreateDrawer.vue';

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
  return { code, message, data, traceId: 'trace-role-create' };
}

function menus() {
  return {
    menus: [{
      menuId: '1', parentId: '0', menuName: '用户管理', menuType: 'MENU',
      permissionCode: 'sys:user:list', displayOrder: 1, enableStatus: 'ENABLED', version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [{
        menuId: '2', parentId: '1', menuName: '新增用户', menuType: 'BUTTON',
        permissionCode: 'sys:user:create', displayOrder: 1, enableStatus: 'ENABLED', version: 0,
        createTime: '2027-01-01T10:01:00+08:00', children: [],
      }],
    }],
  };
}

function depts() {
  return {
    depts: [{
      deptId: '1', parentId: '0', deptName: '根部门', displayOrder: 1, remark: '',
      isRoot: true, version: 0, createTime: '2027-01-01T10:00:00+08:00',
      children: [{
        deptId: '2', parentId: '1', deptName: '研发部', displayOrder: 1, remark: '',
        isRoot: false, version: 0, createTime: '2027-01-01T10:00:00+08:00', children: [],
      }],
    }],
  };
}

async function mountDrawer() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(RoleCreateDrawer, { global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

describe('RoleCreateDrawer 新增角色抽屉', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('单页三分区提交一次创建请求并发出 created 事件', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '9', version: 0 }), 200);
    };
    const wrapper = await mountDrawer();

    expect(wrapper.text()).toContain('新增角色');
    expect(wrapper.text()).toContain('设置角色基本信息、权限项与数据范围；创建后默认启用。');
    expect(wrapper.find('[role="tab"]').exists()).toBe(false);
    await wrapper.find('#roleName').setValue('测试角色');
    await wrapper.find('#roleCode').setValue('TEST_ROLE');
    await wrapper.find('input[data-menu-id="1"]').setValue(true);
    await wrapper.find('input[data-menu-id="2"]').setValue(true);
    await wrapper.find('input[type="radio"][value="CUSTOM"]').setValue(true);
    await wrapper.find('input[data-dept-id="2"]').setValue(true);
    const submit = wrapper.findAll('button').find((button) => button.text() === '创建角色');
    await submit!.trigger('click');
    await flushPromises();

    const post = calls.find((call) => call.method?.toLowerCase() === 'post');
    expect(post).toBeTruthy();
    expect(JSON.parse(String(post!.data))).toEqual({
      roleName: '测试角色',
      roleCode: 'TEST_ROLE',
      enableStatus: 'ENABLED',
      dataScopeType: 'CUSTOM',
      customDeptIds: ['2'],
      remark: '',
      menuIds: ['1', '2'],
    });
    expect(wrapper.emitted('created')?.[0]?.[0]).toMatchObject({ replay: false, roleName: '测试角色' });
  });

  it('必填校验阻止提交并展示字段错误', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '9', version: 0 }), 200);
    };
    const wrapper = await mountDrawer();

    const submit = wrapper.findAll('button').find((button) => button.text() === '创建角色');
    await submit!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('请输入角色名称。');
    expect(wrapper.text()).toContain('请输入角色编码。');
    expect(calls.some((call) => call.method?.toLowerCase() === 'post')).toBe(false);
  });

  it('菜单树与部门树不可用时降级提示，仍可按空权限项与非自定义范围创建', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/menus' || config.url === '/v1/depts') {
        return response(envelope(100003, '无操作权限', null), 403);
      }
      return response(envelope(0, 'success', { roleId: '10', version: 0 }), 200);
    };
    const wrapper = await mountDrawer();

    expect(wrapper.text()).toContain('菜单树暂不可用，将按空权限项创建角色');
    expect(wrapper.text()).toContain('部门树暂不可用，暂不可选择自定义部门');
    expect(wrapper.find('input[type="radio"][value="CUSTOM"]').attributes('disabled')).toBeDefined();
    await wrapper.find('#roleName').setValue('降级角色');
    await wrapper.find('#roleCode').setValue('DEGRADE_ROLE');
    const submit = wrapper.findAll('button').find((button) => button.text() === '创建角色');
    await submit!.trigger('click');
    await flushPromises();
    const post = calls.find((call) => call.method?.toLowerCase() === 'post');
    expect(JSON.parse(String(post!.data))).toMatchObject({
      roleName: '降级角色', roleCode: 'DEGRADE_ROLE', menuIds: [], dataScopeType: 'SELF',
    });
  });

  it('失焦校验不抢焦点，提交校验失败后焦点进入错误摘要', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '9', version: 0 }), 200);
    };
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleCreateDrawer, {
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();
    expect(document.activeElement?.id).toBe('role-create-title');

    await wrapper.find('#roleName').trigger('blur');
    await flushPromises();
    expect(wrapper.find('.form-error-summary').exists()).toBe(true);
    expect(document.activeElement?.classList.contains('form-error-summary')).toBe(false);

    const submit = wrapper.findAll('button').find((button) => button.text() === '创建角色');
    await submit!.trigger('click');
    await flushPromises();
    expect(document.activeElement?.classList.contains('form-error-summary')).toBe(true);
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('网络失败后重试复用幂等键并在重试提交中显示 aria-busy', async () => {
    const calls: AxiosRequestConfig[] = [];
    const postCalls: AxiosRequestConfig[] = [];
    let release: () => void = () => undefined;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      postCalls.push(config);
      if (postCalls.length === 1) {
        throw new Error('network down');
      }
      return new Promise<AxiosResponse>((resolve) => {
        release = () => resolve(response(envelope(0, 'success', { roleId: '9', version: 0 }), 200));
      });
    };
    const wrapper = await mountDrawer();
    await wrapper.find('#roleName').setValue('重试角色');
    await wrapper.find('#roleCode').setValue('RETRY_ROLE');
    await wrapper.findAll('button').find((button) => button.text() === '创建角色')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const retry = wrapper.findAll('button').find((button) => button.text() === '重试');
    expect(retry).toBeTruthy();
    await retry!.trigger('click');
    await flushPromises();
    const busyRetry = wrapper.findAll('button').find((button) => button.text() === '处理中…');
    expect(busyRetry).toBeTruthy();
    expect(busyRetry!.attributes('aria-busy')).toBe('true');
    expect(busyRetry!.attributes('disabled')).toBeDefined();
    release();
    await flushPromises();
    expect(wrapper.emitted('created')?.[0]?.[0]).toMatchObject({ replay: false, roleName: '重试角色' });
    expect(postCalls).toHaveLength(2);
    const key1 = (postCalls[0].headers as Record<string, string>)['Idempotency-Key'];
    const key2 = (postCalls[1].headers as Record<string, string>)['Idempotency-Key'];
    expect(key1).toBeTruthy();
    expect(key2).toBe(key1);
  });

  it('离开确认框打开时背景 inert 且继续编辑后焦点返回触发元素', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '9', version: 0 }), 200);
    };
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleCreateDrawer, {
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();
    await wrapper.find('#roleName').setValue('未保存角色');
    const cancel = wrapper.findAll('button').find((button) => button.text() === '取消')!;
    (cancel.element as HTMLButtonElement).focus();
    await cancel.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"][aria-labelledby="role-discard-title"]').exists()).toBe(true);
    expect(wrapper.find('.drawer-content').attributes('inert')).toBeDefined();
    await wrapper.findAll('button').find((button) => button.text() === '继续编辑')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('.drawer-content').attributes('inert')).toBeUndefined();
    expect(document.activeElement).toBe(cancel.element);
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('自定义数据范围未选部门时错误通过 aria-describedby 关联控件并阻止提交', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '9', version: 0 }), 200);
    };
    const wrapper = await mountDrawer();
    await wrapper.find('#roleName').setValue('范围角色');
    await wrapper.find('#roleCode').setValue('SCOPE_ROLE');
    await wrapper.find('input[type="radio"][value="CUSTOM"]').setValue(true);
    await wrapper.findAll('button').find((button) => button.text() === '创建角色')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('自定义数据范围至少选择一个部门，请勾选部门后再保存。');
    expect(wrapper.find('input[type="radio"][value="CUSTOM"]').attributes('aria-describedby')).toContain('data-scope-error');
    expect(wrapper.find('input[data-dept-id="2"]').attributes('aria-describedby')).toBe('data-scope-error');
    expect(calls.some((call) => call.method?.toLowerCase() === 'post')).toBe(false);
  });

  it('新建 100005 显示无版本场景提示且不显示刷新数据按钮', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(100005, '资源状态冲突', null), 409);
    };
    const wrapper = await mountDrawer();
    await wrapper.find('#roleName').setValue('冲突角色');
    await wrapper.find('#roleCode').setValue('CONFLICT_ROLE');
    const submit = wrapper.findAll('button').find((button) => button.text() === '创建角色');
    await submit!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。');
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(false);
    expect((wrapper.find('#roleName').element as HTMLInputElement).value).toBe('冲突角色');
  });
});
