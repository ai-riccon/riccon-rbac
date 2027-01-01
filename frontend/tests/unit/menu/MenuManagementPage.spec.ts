import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/menu';
import { apiClient } from '@/api/http';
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
  return { code, message, data, traceId: 'trace-p05' };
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
        children: [{
          menuId: '4',
          parentId: '2',
          menuName: '新增菜单',
          menuType: 'BUTTON',
          permissionCode: 'sys:menu:create',
          displayOrder: 1,
          enableStatus: 'ENABLED',
          version: 0,
          createTime: '2027-01-01T10:02:00+08:00',
          children: [],
        }],
      },
      {
        menuId: '3',
        parentId: '1',
        menuName: '角色管理',
        menuType: 'MENU',
        permissionCode: 'sys:role',
        displayOrder: 2,
        enableStatus: 'DISABLED',
        version: 0,
        createTime: '2027-01-01T10:03:00+08:00',
        children: [{
          menuId: '6',
          parentId: '3',
          menuName: '新增角色',
          menuType: 'BUTTON',
          permissionCode: 'sys:role:create',
          displayOrder: 1,
          enableStatus: 'ENABLED',
          version: 0,
          createTime: '2027-01-01T10:04:00+08:00',
          children: [],
        }],
      },
      {
        menuId: '5',
        parentId: '1',
        menuName: '用户管理',
        menuType: 'MENU',
        permissionCode: 'sys:user',
        displayOrder: 3,
        enableStatus: 'ENABLED',
        version: 0,
        createTime: '2027-01-01T10:05:00+08:00',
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

async function mountPage(options: { readOnly?: boolean; attachTo?: HTMLElement } = {}) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(MenuManagementPage, {
    props: options.readOnly === undefined ? {} : { readOnly: options.readOnly },
    global: { plugins: [pinia] },
    attachTo: options.attachTo,
  });
  await flushPromises();
  return wrapper;
}

function findRow(wrapper: VueWrapper, menuName: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.menu-name').text() === menuName);
}

async function clickButton(root: VueWrapper | ReturnType<VueWrapper['find']>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}

describe('P05 菜单管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('加载菜单树展示页头、排序说明、类型徽标、有效状态与展开收起', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage();

    expect(wrapper.find('h1').text()).toBe('菜单管理');
    expect(wrapper.text()).toContain('维护目录、菜单与按钮权限项；停用节点后其自身及全部下级不生效。');
    expect(wrapper.text()).toContain('排序：同级按显示顺序升序，其次按创建时间升序');
    expect(wrapper.text()).toContain('共 6 个节点；列表较长，可使用搜索定位（保留上级路径）。');
    for (const header of ['节点名称', '显示顺序', '状态', '操作']) {
      expect(wrapper.find('thead').text()).toContain(header);
    }
    expect(wrapper.find('.menu-tree-scroll').exists()).toBe(true);
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual([
      '系统管理', '菜单管理', '新增菜单', '角色管理', '新增角色', '用户管理',
    ]);
    const menuRow = findRow(wrapper, '菜单管理')!;
    expect(menuRow.find('.menu-type-badge').text()).toBe('菜单');
    expect(menuRow.find('.permission-code').text()).toBe('sys:menu');
    expect(menuRow.find('.status-badge').text()).toBe('启用');
    expect(findRow(wrapper, '角色管理')!.find('.status-badge').text()).toBe('停用（不生效）');
    expect(findRow(wrapper, '新增角色')!.find('.status-badge').text()).toBe('自身启用 · 上级停用（不生效）');
    expect(findRow(wrapper, '系统管理')!.find('.menu-type-badge').text()).toBe('目录');
    expect(findRow(wrapper, '新增菜单')!.find('.menu-type-badge').text()).toBe('按钮');
    const buttonRow = findRow(wrapper, '新增菜单')!;
    expect(buttonRow.findAll('button').some((button) => button.text() === '新增下级')).toBe(false);
    expect(buttonRow.text()).toContain('按钮不可包含子节点');
    const dirRow = findRow(wrapper, '系统管理')!;
    const deleteButton = dirRow.findAll('button').find((button) => button.text() === '删除')!;
    expect(deleteButton.attributes('disabled')).toBeDefined();
    expect(dirRow.text()).toContain('存在子节点，不可删除');

    await wrapper.find('button[aria-label="收起菜单管理"]').trigger('click');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual([
      '系统管理', '菜单管理', '角色管理', '新增角色', '用户管理',
    ]);
    await wrapper.find('button[aria-label="展开菜单管理"]').trigger('click');
    expect(wrapper.text()).toContain('新增菜单');
  });

  it('本地搜索匹配名称或权限标识保留祖先路径，并支持类型、状态筛选与清除条件', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage();

    await wrapper.find('#menuSearch').setValue('sys:menu:create');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual([
      '系统管理', '菜单管理', '新增菜单',
    ]);
    expect(wrapper.text()).toContain('已选条件');
    expect(wrapper.findAll('button').some((button) => button.text() === '清除筛选')).toBe(true);
    await wrapper.find('#menuSearch').setValue('');
    await wrapper.find('#menuTypeFilter').setValue('BUTTON');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual([
      '系统管理', '菜单管理', '新增菜单', '角色管理', '新增角色',
    ]);
    await wrapper.find('#menuStatusFilter').setValue('DISABLED');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.menu-name').text())).toEqual([
      '系统管理', '角色管理', '新增角色',
    ]);
    await wrapper.find('#menuSearch').setValue('不存在');
    expect(wrapper.text()).toContain('没有符合筛选条件的节点');
    await clickButton(wrapper.find('.state-card'), '清除筛选');
    expect(wrapper.text()).toContain('用户管理');

    apiClient.defaults.adapter = async () => treeResponse([]);
    const emptyWrapper = await mountPage();
    expect(emptyWrapper.text()).toContain('暂无菜单节点');
    expect(emptyWrapper.text()).toContain('创建目录、菜单与按钮权限项，作为授权与导航的基础。');
  });

  it('首次渲染展示启动态，加载展示 8 行骨架并禁用筛选，失败可重试，403 展示无权限与退出入口', async () => {
    let resolveRequest: () => void = () => undefined;
    apiClient.defaults.adapter = () => new Promise<AxiosResponse>((resolve) => {
      resolveRequest = () => resolve(treeResponse(sampleTree()));
    });
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(MenuManagementPage, { global: { plugins: [pinia] } });
    expect(wrapper.text()).toContain('正在校验会话并加载权限…');
    await wrapper.vm.$nextTick();
    expect(wrapper.find('[aria-label="正在加载菜单树…"]').exists()).toBe(true);
    expect(wrapper.findAll('.skeleton-row')).toHaveLength(8);
    expect((wrapper.find('#menuSearch').element as HTMLInputElement).disabled).toBe(true);
    resolveRequest();
    await flushPromises();
    expect(wrapper.text()).toContain('菜单管理');

    let attempts = 0;
    apiClient.defaults.adapter = async () => {
      attempts += 1;
      if (attempts === 1) {
        return response(envelope(100500, '系统内部错误', null), 500);
      }
      return treeResponse(sampleTree());
    };
    const failed = await mountPage();
    expect(failed.text()).toContain('菜单树加载失败。请检查网络或稍后重试。');
    await clickButton(failed, '返回上一个可用页面');
    expect(failed.emitted('back')).toHaveLength(1);
    await clickButton(failed, '重试');
    expect(failed.text()).toContain('用户管理');

    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const forbidden = await mountPage();
    expect(forbidden.text()).toContain('无权限访问。当前账号缺少菜单管理查询权限（sys:menu:list）。');
    await clickButton(forbidden, '返回上一个可用页面');
    expect(forbidden.emitted('back')).toHaveLength(1);
    await clickButton(forbidden, '退出登录');
    expect(forbidden.emitted('logout')).toHaveLength(1);
    expect(findRow(forbidden, '菜单管理')).toBeUndefined();
  });

  it('只读模式显示只读提示并隐藏新增、编辑、启停与删除入口', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage({ readOnly: true });

    expect(wrapper.text()).toContain('只读模式：仅可查看菜单树与权限标识。');
    expect(wrapper.findAll('button').some((button) => button.text() === '新增菜单节点')).toBe(false);
    expect(wrapper.findAll('tbody button').every((button) => button.attributes('aria-label')?.includes('管理') === true
      || button.attributes('aria-label')?.includes('角色') === true
      || button.attributes('aria-label')?.includes('菜单') === true
      || button.attributes('aria-label')?.includes('用户') === true
      || button.attributes('aria-label')?.includes('新增') === true)).toBe(true);
    expect(wrapper.findAll('tbody button').some((button) => ['新增下级', '编辑', '停用', '启用', '删除'].includes(button.text()))).toBe(false);
  });

  it('新增下级菜单抽屉按上级联动类型并提交幂等请求与刷新树', async () => {
    let tree = sampleTree();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post') {
        tree = sampleTree();
        tree[0].children[0].children.push({
          menuId: '8', parentId: '2', menuName: '导出菜单', menuType: 'BUTTON',
          permissionCode: 'sys:menu:export', displayOrder: 2, enableStatus: 'ENABLED',
          version: 0, createTime: '2027-01-01T11:00:00+08:00', children: [],
        });
        return response(envelope(0, 'success', { menuId: '8', version: 0 }), 200);
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '菜单管理')!, '新增下级');

    expect(wrapper.find('[role="dialog"]').text()).toContain('新增菜单节点');
    expect((wrapper.find('#menuParentId').element as HTMLSelectElement).value).toBe('2');
    expect((wrapper.find('#menuType').element as HTMLSelectElement).value).toBe('BUTTON');
    await wrapper.find('#menuName').setValue('导出菜单');
    await wrapper.find('#permissionCode').setValue('sys:menu:export');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    const postCall = calls.find((call) => call.method?.toLowerCase() === 'post')!;
    expect(JSON.parse(String(postCall.data))).toEqual({
      parentId: '2',
      menuName: '导出菜单',
      menuType: 'BUTTON',
      permissionCode: 'sys:menu:export',
      displayOrder: 2,
      enableStatus: 'ENABLED',
    });
    expect(headerOf(postCall, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已创建菜单节点「导出菜单」。');
    expect(wrapper.find('.menu-drawer').exists()).toBe(false);
    expect(wrapper.text()).toContain('导出菜单');
  });

  it('新增同名冲突字段提示并保留输入，网络失败重试复用同一幂等键', async () => {
    let postCount = 0;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post') {
        postCount += 1;
        if (postCount === 1) {
          return response(envelope(140002, '权限标识已存在', null), 409);
        }
        if (postCount === 2) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { menuId: '8', version: 0 }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(wrapper, '新增菜单节点');
    await wrapper.find('#menuParentId').setValue('1');
    await wrapper.find('#menuType').setValue('MENU');
    await wrapper.find('#menuName').setValue('新增菜单');
    await wrapper.find('#permissionCode').setValue('sys:menu:create');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('权限标识已存在，请更换。');
    expect((wrapper.find('#permissionCode').element as HTMLInputElement).value).toBe('sys:menu:create');

    await wrapper.find('#menuName').setValue('新增菜单二');
    await wrapper.find('#permissionCode').setValue('sys:menu:create2');
    await wrapper.find('#displayOrder').setValue('3');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const postsBeforeRetry = calls.filter((call) => call.method?.toLowerCase() === 'post');
    expect(postsBeforeRetry).toHaveLength(2);
    expect(headerOf(postsBeforeRetry[1], 'Idempotency-Key')).not.toBe(headerOf(postsBeforeRetry[0], 'Idempotency-Key'));
    await clickButton(wrapper, '重试');
    const posts = calls.filter((call) => call.method?.toLowerCase() === 'post');
    expect(posts).toHaveLength(3);
    expect(headerOf(posts[2], 'Idempotency-Key')).toBe(headerOf(posts[1], 'Idempotency-Key'));
    expect(JSON.parse(String(posts[2].data))).toEqual(JSON.parse(String(posts[1].data)));
    expect(wrapper.text()).toContain('已创建菜单节点「新增菜单二」。');
  });

  it('编辑菜单只读类型与状态、排除自身与子树候选并提交 version，100005 展示刷新数据按钮', async () => {
    const calls: AxiosRequestConfig[] = [];
    let putAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        if (putAttempt === 1) {
          return response(envelope(100005, '资源状态冲突', null), 409);
        }
        return response(envelope(0, 'success', { menuId: '2', version: 1 }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '菜单管理')!, '编辑');

    expect(wrapper.find('.menu-drawer').text()).toContain('编辑菜单节点「菜单管理」');
    expect(wrapper.text()).toContain('节点类型创建后不可修改');
    expect(wrapper.text()).toContain('状态变更请在列表中通过启用或停用操作完成');
    expect((wrapper.find('#menuType').element as HTMLSelectElement).disabled).toBe(true);
    expect((wrapper.find('#enableStatus').element as HTMLSelectElement).disabled).toBe(true);
    const optionValues = wrapper
      .findAll('#menuParentId option')
      .map((option) => option.attributes('value'));
    expect(optionValues).toEqual(['0', '1', '3', '6', '5']);
    expect(wrapper.find('#menuParentId option[value="2"]').exists()).toBe(false);
    expect(wrapper.find('#menuParentId option[value="4"]').exists()).toBe(false);
    expect(wrapper.find('#menuParentId option[value="6"]').attributes('disabled')).toBeDefined();
    expect(wrapper.find('#menuParentId option[value="6"]').text()).toContain('按钮不可包含子节点');

    await wrapper.find('#menuName').setValue('菜单管理改');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(true);
    expect((wrapper.find('#menuName').element as HTMLInputElement).value).toBe('菜单管理改');
    const putCall = calls.find((call) => call.method?.toLowerCase() === 'put')!;
    expect(putCall.url).toBe('/v1/menus/2');
    expect(JSON.parse(String(putCall.data))).toEqual({
      parentId: '1',
      menuName: '菜单管理改',
      menuType: 'MENU',
      permissionCode: 'sys:menu',
      displayOrder: 2,
      enableStatus: 'ENABLED',
      version: 0,
    });
    await clickButton(wrapper, '刷新数据');
    expect(calls.filter((call) => call.method?.toLowerCase() === 'get').length).toBeGreaterThanOrEqual(2);
  });

  it('停用弹出确认框默认焦点取消，启用直接调用状态接口并反馈轻提示', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put' && config.url?.endsWith('/status')) {
        const body = JSON.parse(String(config.data));
        return response(envelope(0, 'success', {
          menuId: config.url.includes('/2/') ? '2' : '3',
          enableStatus: body.enableStatus,
          version: 1,
        }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage({ attachTo: document.body });
    const disableButton = findRow(wrapper, '菜单管理')!.findAll('button').find((button) => button.text() === '停用')!;
    await disableButton.trigger('click');
    await flushPromises();

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.text()).toContain('停用菜单节点「菜单管理」？');
    expect(dialog.text()).toContain(
      '停用后该节点及其全部下级立即不生效，不再参与权限校验与导航显示；关联用户无需重新登录即失去对应权限。重新启用后，状态为启用的下级恢复生效。',
    );
    expect(document.activeElement?.textContent).toContain('取消');
    await dialog.findAll('button').find((button) => button.text() === '停用菜单节点')!.trigger('click');
    await flushPromises();
    const disableCall = calls.find((call) => call.method?.toLowerCase() === 'put')!;
    expect(disableCall.url).toBe('/v1/menus/2/status');
    expect(JSON.parse(String(disableCall.data))).toEqual({ enableStatus: 'DISABLED', version: 0 });
    expect(headerOf(disableCall, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已停用菜单节点「菜单管理」。');

    await clickButton(findRow(wrapper, '角色管理')!, '启用');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    const statusCalls = calls.filter((call) => call.url?.endsWith('/status'));
    expect(statusCalls).toHaveLength(2);
    expect(statusCalls[1].url).toBe('/v1/menus/3/status');
    expect(JSON.parse(String(statusCalls[1].data))).toEqual({ enableStatus: 'ENABLED', version: 0 });
    expect(wrapper.text()).toContain('已启用菜单节点「角色管理」。');
    wrapper.unmount();
  });

  it('删除二次确认按受影响角色数提示并刷新树，目录删除使用目录文案', async () => {
    const calls: AxiosRequestConfig[] = [];
    let deleted = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        deleted = true;
        return response(envelope(0, 'success', { affectedRoleCount: 2 }), 200);
      }
      const tree = sampleTree();
      if (deleted) {
        tree[0].children = tree[0].children.filter((item) => item.menuId !== '5');
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '用户管理')!, '删除');

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.text()).toContain('删除菜单节点「用户管理」？');
    expect(dialog.text()).toContain('删除后将同步移除全部角色对该节点的权限分配，此操作不可撤销。');
    await dialog.findAll('button').find((button) => button.text() === '删除菜单节点')!.trigger('click');
    await flushPromises();
    const deleteCall = calls.find((call) => call.method?.toLowerCase() === 'delete')!;
    expect(deleteCall.url).toBe('/v1/menus/5');
    expect(deleteCall.params).toEqual({ version: 0 });
    expect(headerOf(deleteCall, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已删除菜单节点「用户管理」，同步清理 2 个角色的授权。');
    expect(findRow(wrapper, '用户管理')).toBeUndefined();
  });
});
