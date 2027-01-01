import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import RoleConfigDrawer from '@/views/role/RoleConfigDrawer.vue';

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
  return { code, message, data, traceId: 'trace-role-config' };
}

function detail(version = 2, dataScopeType = 'SELF', customDeptIds: string[] = []) {
  return {
    roleId: '1',
    roleName: '审计管理员',
    roleCode: 'AUDITOR',
    enableStatus: 'ENABLED',
    dataScopeType,
    customDeptIds,
    remark: '说明',
    isBuiltin: false,
    userCount: 1,
    version,
    permissionItems: [{
      menuId: '2', parentId: '0', menuName: '角色管理', menuType: 'MENU', permissionCode: 'sys:role:list',
    }],
  };
}

function menus() {
  return {
    menus: [{
      menuId: '1', parentId: '0', menuName: '用户管理', menuType: 'MENU',
      permissionCode: 'sys:user:list', displayOrder: 1, enableStatus: 'ENABLED', version: 0,
      createTime: '2027-01-01T10:00:00+08:00',
      children: [{
        menuId: '3', parentId: '1', menuName: '新增用户', menuType: 'BUTTON',
        permissionCode: 'sys:user:create', displayOrder: 1, enableStatus: 'ENABLED', version: 0,
        createTime: '2027-01-01T10:01:00+08:00', children: [],
      }],
    }, {
      menuId: '2', parentId: '0', menuName: '角色管理', menuType: 'MENU',
      permissionCode: 'sys:role:list', displayOrder: 2, enableStatus: 'ENABLED', version: 0,
      createTime: '2027-01-01T10:02:00+08:00', children: [],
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

async function mountDrawer(permissions?: string[]) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(RoleConfigDrawer, {
    props: { roleId: '1', permissions },
    global: { plugins: [pinia] },
  });
  await flushPromises();
  return wrapper;
}

function clickButton(wrapper: ReturnType<typeof mount>, text: string) {
  const button = wrapper.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  return button!;
}

describe('RoleConfigDrawer 配置角色抽屉', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('三标签独立保存：权限项保存提交全量集合与最新 version 并提示即时生效', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      if (config.url === '/v1/roles/1/menus') {
        return response(envelope(0, 'success', { roleId: '1', version: 3 }), 200);
      }
      return response(envelope(0, 'success', detail(3)), 200);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);

    expect(wrapper.text()).toContain('配置角色「审计管理员」');
    expect(wrapper.findAll('[role="tab"]')[0].text()).toBe('基本信息');
    await clickButton(wrapper, '权限项').trigger('click');
    expect(wrapper.find('input[data-menu-id="1"]').element).toBeTruthy();
    await wrapper.find('input[data-menu-id="3"]').setValue(true);
    await clickButton(wrapper, '保存权限项').trigger('click');
    await flushPromises();

    const put = calls.find((call) => call.method?.toLowerCase() === 'put' && call.url === '/v1/roles/1/menus');
    expect(put).toBeTruthy();
    expect(JSON.parse(String(put!.data))).toEqual({ menuIds: ['1', '2', '3'], version: 2 });
    expect(wrapper.emitted('status')?.[0]?.[0]).toBe('权限项已保存，对关联用户后续访问立即生效。');
  });

  it('缺少写权限的标签只读回显并提示缺少权限，不显示保存按钮', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', {}), 200);
    };
    const wrapper = await mountDrawer(['sys:role:list', 'sys:role:update']);

    expect(wrapper.findAll('button').some((button) => button.text() === '保存基本信息')).toBe(true);
    await clickButton(wrapper, '权限项').trigger('click');
    expect(wrapper.text()).toContain('缺少权限项分配权限（sys:role:assign-permissions），仅可查看权限项。');
    expect(wrapper.findAll('button').some((button) => button.text() === '保存权限项')).toBe(false);
    await clickButton(wrapper, '数据范围').trigger('click');
    expect(wrapper.text()).toContain('缺少数据范围配置权限（sys:role:data-scope），仅可查看数据范围。');
    expect(wrapper.findAll('button').some((button) => button.text() === '保存数据范围')).toBe(false);
  });

  it('保存遇 100005 显示刷新数据按钮，刷新后重新加载详情', async () => {
    const calls: AxiosRequestConfig[] = [];
    let detailCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/roles/1') {
        detailCalls += 1;
        return response(envelope(0, 'success', detail(detailCalls)), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(100005, '资源状态冲突', null), 409);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);

    await clickButton(wrapper, '数据范围').trigger('click');
    await clickButton(wrapper, '保存数据范围').trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。');
    await clickButton(wrapper, '刷新数据').trigger('click');
    await flushPromises();
    expect(detailCalls).toBe(2);
    expect(calls.filter((call) => call.url === '/v1/roles/1').length).toBe(2);
  });

  it('菜单树不可用时权限项保存禁用并提示局部错误；数据范围自定义部门可保存', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(100003, '无操作权限', null), 403);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', {
        roleId: '1', dataScopeType: 'CUSTOM', customDeptIds: ['2'], version: 3,
      }), 200);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);

    await clickButton(wrapper, '权限项').trigger('click');
    expect(wrapper.text()).toContain('菜单树加载失败或无菜单查询权限，暂不可配置权限项。');
    expect(wrapper.text()).toContain('部分数据加载失败：菜单树或部门树暂不可用，对应标签暂不可保存。');
    expect(clickButton(wrapper, '保存权限项').attributes('disabled')).toBeDefined();
    await clickButton(wrapper, '数据范围').trigger('click');
    await wrapper.find('input[type="radio"][value="CUSTOM"]').setValue(true);
    await wrapper.find('input[data-dept-id="2"]').setValue(true);
    await clickButton(wrapper, '保存数据范围').trigger('click');
    await flushPromises();

    const put = calls.find((call) => call.method?.toLowerCase() === 'put' && call.url === '/v1/roles/1/data-scope');
    expect(put).toBeTruthy();
    expect(JSON.parse(String(put!.data))).toEqual({
      dataScopeType: 'CUSTOM', customDeptIds: ['2'], version: 2,
    });
    expect(wrapper.emitted('status')?.[0]?.[0]).toBe('数据范围已保存，对关联用户后续访问立即生效。');
  });

  it('菜单树失败后重试成功保留原已分配权限项且保存不丢失', async () => {
    const calls: AxiosRequestConfig[] = [];
    let menuCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        menuCalls += 1;
        if (menuCalls === 1) {
          return response(envelope(100003, '无操作权限', null), 403);
        }
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '1', version: 3 }), 200);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);

    await clickButton(wrapper, '权限项').trigger('click');
    expect(wrapper.text()).toContain('菜单树加载失败或无菜单查询权限，暂不可配置权限项。');
    const retry = wrapper.find('.local-error button');
    await retry.trigger('click');
    await flushPromises();

    expect(wrapper.find('input[data-menu-id="2"]').element).toBeTruthy();
    expect((wrapper.find('input[data-menu-id="2"]').element as HTMLInputElement).checked).toBe(true);
    await clickButton(wrapper, '保存权限项').trigger('click');
    await flushPromises();
    const put = calls.find((call) => call.method?.toLowerCase() === 'put' && call.url === '/v1/roles/1/menus');
    expect(JSON.parse(String(put!.data))).toEqual({ menuIds: ['2'], version: 2 });
  });

  it('已分配的停用权限项可取消勾选并保存，不提交无效项', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', {
          ...detail(),
          permissionItems: [{
            menuId: '3', parentId: '1', menuName: '新增用户', menuType: 'BUTTON',
            permissionCode: 'sys:user:create',
          }],
        }), 200);
      }
      if (config.url === '/v1/menus') {
        const payload = menus();
        payload.menus[0].children[0].enableStatus = 'DISABLED';
        return response(envelope(0, 'success', payload), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '1', version: 3 }), 200);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);
    await clickButton(wrapper, '权限项').trigger('click');
    const checkbox = wrapper.find('input[data-menu-id="3"]');
    expect((checkbox.element as HTMLInputElement).checked).toBe(true);
    expect(checkbox.attributes('disabled')).toBeUndefined();
    await checkbox.setValue(false);
    await clickButton(wrapper, '保存权限项').trigger('click');
    await flushPromises();
    const put = calls.find((call) => call.method?.toLowerCase() === 'put' && call.url === '/v1/roles/1/menus');
    expect(JSON.parse(String(put!.data))).toEqual({ menuIds: [], version: 2 });
  });

  it('失焦只校验当前字段且不抢焦点，提交失败后聚焦错误摘要', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '1', version: 3 }), 200);
    };
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleConfigDrawer, {
      props: { roleId: '1' },
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();
    await wrapper.find('#roleName').setValue('');
    await wrapper.find('#roleName').trigger('blur');
    await flushPromises();
    expect(wrapper.text()).toContain('请输入角色名称。');
    expect(wrapper.find('.form-error-summary').exists()).toBe(true);
    expect(document.activeElement?.classList.contains('form-error-summary')).toBe(false);
    await clickButton(wrapper, '保存基本信息').trigger('click');
    await flushPromises();
    expect(document.activeElement?.classList.contains('form-error-summary')).toBe(true);
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('保存基本信息提交中按钮禁用并带 aria-busy 与加载文案', async () => {
    let release: () => void = () => undefined;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return new Promise<AxiosResponse>((resolve) => {
        release = () => resolve(response(envelope(0, 'success', { roleId: '1', version: 3 }), 200));
      });
    };
    const wrapper = await mountDrawer(['sys:role:list', 'sys:role:update']);
    await clickButton(wrapper, '保存基本信息').trigger('click');
    await flushPromises();
    const saving = wrapper.findAll('button').find((button) => button.text() === '保存中…');
    expect(saving).toBeTruthy();
    expect(saving!.attributes('disabled')).toBeDefined();
    expect(saving!.attributes('aria-busy')).toBe('true');
    expect(wrapper.find('#roleName').attributes('disabled')).toBeDefined();
    expect(wrapper.findAll('[role="tab"]')[1].attributes('disabled')).toBeDefined();
    release();
    await flushPromises();
  });

  it('未修改时取消按钮关闭抽屉', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', detail(3)), 200);
    };
    const wrapper = await mountDrawer(['sys:role:list', 'sys:role:update']);
    await clickButton(wrapper, '取消').trigger('click');
    await flushPromises();
    expect(wrapper.emitted('close')).toBeTruthy();
  });

  it('标签页支持方向键切换与 aria 关联，打开时焦点进入标题', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', detail(3)), 200);
    };
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(RoleConfigDrawer, {
      props: { roleId: '1' },
      global: { plugins: [pinia] },
      attachTo: document.body,
    });
    await flushPromises();

    expect(document.activeElement?.id).toBe('role-config-title');
    const tabs = wrapper.findAll('[role="tab"]');
    expect(tabs[0].attributes('aria-controls')).toBe('role-tabpanel-basic');
    expect(wrapper.find('#role-tabpanel-basic').attributes('aria-labelledby')).toBe('role-tab-basic');
    expect(wrapper.find('#role-tabpanel-basic h3').text()).toBe('基本信息');
    await tabs[0].trigger('keydown', { key: 'ArrowRight' });
    expect(wrapper.findAll('[role="tab"]')[1].attributes('aria-selected')).toBe('true');
    expect(wrapper.find('#role-tabpanel-permission').attributes('aria-labelledby')).toBe('role-tab-permission');
    await wrapper.findAll('[role="tab"]')[1].trigger('keydown', { key: 'End' });
    expect(wrapper.findAll('[role="tab"]')[2].attributes('aria-selected')).toBe('true');
    wrapper.unmount();
    document.body.innerHTML = '';
  });

  it('保存基本信息后同步更新抽屉标题与详情', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/roles/1' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', detail()), 200);
      }
      if (config.url === '/v1/menus') {
        return response(envelope(0, 'success', menus()), 200);
      }
      if (config.url === '/v1/depts') {
        return response(envelope(0, 'success', depts()), 200);
      }
      return response(envelope(0, 'success', { roleId: '1', version: 3 }), 200);
    };
    const wrapper = await mountDrawer([
      'sys:role:list', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope',
    ]);
    await wrapper.find('#roleName').setValue('审计管理员新');
    await clickButton(wrapper, '保存基本信息').trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('配置角色「审计管理员新」');
    expect(wrapper.find('#roleName').element).toHaveProperty('value', '审计管理员新');
  });
});
