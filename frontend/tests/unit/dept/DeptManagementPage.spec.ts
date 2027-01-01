import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';
import type { DeptTreeNode } from '@/api/dept';
import { apiClient } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import DeptManagementPage from '@/views/dept/DeptManagementPage.vue';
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
  return { code, message, data, traceId: 'trace-p06' };
}
function deepCopy<T>(value: T): T {
  return JSON.parse(JSON.stringify(value)) as T;
}
function sampleTree(): DeptTreeNode[] {
  return [{
    deptId: '1',
    parentId: '0',
    deptName: '根部门',
    displayOrder: 1,
    remark: '',
    isRoot: true,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [
      {
        deptId: '2',
        parentId: '1',
        deptName: '部门A',
        displayOrder: 1,
        remark: '备注A',
        isRoot: false,
        version: 0,
        createTime: '2027-01-01T10:01:00+08:00',
        children: [{
          deptId: '4',
          parentId: '2',
          deptName: '部门A1',
          displayOrder: 1,
          remark: '',
          isRoot: false,
          version: 0,
          createTime: '2027-01-01T10:02:00+08:00',
          children: [],
        }],
      },
      {
        deptId: '3',
        parentId: '1',
        deptName: '部门B',
        displayOrder: 2,
        remark: '部门B备注',
        isRoot: false,
        version: 0,
        createTime: '2027-01-01T10:03:00+08:00',
        children: [],
      },
    ],
  }];
}
function treeResponse(depts: DeptTreeNode[]): AxiosResponse {
  return response(envelope(0, 'success', { depts: deepCopy(depts) }), 200);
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
  const wrapper = mount(DeptManagementPage, {
    props: options.readOnly === undefined ? {} : { readOnly: options.readOnly },
    global: { plugins: [pinia] },
    attachTo: options.attachTo,
  });
  await flushPromises();
  return wrapper;
}
function findRow(wrapper: VueWrapper, deptName: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.dept-name').text() === deptName);
}
async function clickButton(root: VueWrapper | ReturnType<VueWrapper['find']>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}
describe('P06 部门管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });
  it('加载部门树展示页头、排序说明、树表字段与展开收起', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage();
    expect(wrapper.find('h1').text()).toBe('部门管理');
    expect(wrapper.text()).toContain('维护部门树，用于用户归属与数据范围计算；根部门受保护。');
    expect(wrapper.text()).toContain('排序：同级按显示顺序升序，其次按创建时间升序');
    expect(wrapper.text()).toContain('共 4 个部门；可搜索定位（保留上级路径）。');
    for (const header of ['部门', '显示顺序', '备注', '操作']) {
      expect(wrapper.find('thead').text()).toContain(header);
    }
    expect(wrapper.text()).toContain('根部门');
    expect(wrapper.text()).toContain('下级 2 个');
    expect(wrapper.text()).toContain('部门A1');
    expect(wrapper.text()).toContain('备注A');
    expect(wrapper.find('.dept-tree-scroll').exists()).toBe(true);
    const rows = wrapper.findAll('tbody tr');
    expect(rows.map((row) => row.find('.dept-name').text())).toEqual([
      '根部门', '部门A', '部门A1', '部门B',
    ]);
    await wrapper.find('button[aria-label="收起部门A"]').trigger('click');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.dept-name').text())).toEqual([
      '根部门', '部门A', '部门B',
    ]);
    await wrapper.find('button[aria-label="展开部门A"]').trigger('click');
    expect(wrapper.text()).toContain('部门A1');
  });
  it('本地搜索保留祖先路径并展示搜索空态与初始化空态', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage();
    await wrapper.find('#deptSearch').setValue('部门A');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.dept-name').text())).toEqual([
      '根部门', '部门A', '部门A1',
    ]);
    expect(wrapper.findAll('button').some((button) => button.text() === '清除搜索')).toBe(true);
    await wrapper.find('#deptSearch').setValue('不存在的部门');
    expect(wrapper.text()).toContain('没有符合筛选条件的部门');
    expect(wrapper.findAll('tbody tr')).toHaveLength(0);
    await clickButton(wrapper, '清除搜索');
    expect(wrapper.text()).toContain('部门B');
    apiClient.defaults.adapter = async () => treeResponse([]);
    const emptyWrapper = await mountPage();
    expect(emptyWrapper.text()).toContain('暂无部门');
    expect(emptyWrapper.text()).toContain('创建部门以建立部门层级。');
  });
  it('加载态展示 6 行骨架且禁用搜索，失败可重试，403 展示无权限与退出入口', async () => {
    let resolveRequest: () => void = () => undefined;
    apiClient.defaults.adapter = () => new Promise<AxiosResponse>((resolve) => {
      resolveRequest = () => resolve(treeResponse(sampleTree()));
    });
    const loadingWrapper = await mount(DeptManagementPage, {
      global: { plugins: [createPinia()] },
    });
    await loadingWrapper.vm.$nextTick();
    expect(loadingWrapper.find('[aria-label="正在加载部门树…"]').exists()).toBe(true);
    expect(loadingWrapper.findAll('.skeleton-row')).toHaveLength(6);
    expect((loadingWrapper.find('#deptSearch').element as HTMLInputElement).disabled).toBe(true);
    resolveRequest();
    await flushPromises();
    expect(loadingWrapper.text()).toContain('部门A');
    let listAttempt = 0;
    apiClient.defaults.adapter = async () => {
      listAttempt += 1;
      if (listAttempt === 1) {
        return response(envelope(100500, '系统内部错误', null), 500);
      }
      return treeResponse(sampleTree());
    };
    const failedWrapper = await mountPage();
    expect(failedWrapper.text()).toContain('部门树加载失败。请检查网络连接后重试。');
    await clickButton(failedWrapper, '返回上一个可用页面');
    expect(failedWrapper.emitted('back')).toHaveLength(1);
    await clickButton(failedWrapper, '重试');
    expect(failedWrapper.text()).toContain('部门A');
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const forbiddenWrapper = await mountPage();
    expect(forbiddenWrapper.text()).toContain('无权限访问。');
    expect(forbiddenWrapper.text()).toContain('sys:dept:list');
    await clickButton(forbiddenWrapper, '返回上一个可用页面');
    expect(forbiddenWrapper.emitted('back')).toHaveLength(1);
    await clickButton(forbiddenWrapper, '退出登录');
    expect(forbiddenWrapper.emitted('logout')).toHaveLength(1);
    expect(findRow(forbiddenWrapper, '部门A')).toBeUndefined();
  });
  it('首次渲染展示校验会话与加载权限启动态，再进入加载骨架', async () => {
    let resolveRequest: () => void = () => undefined;
    apiClient.defaults.adapter = () => new Promise<AxiosResponse>((resolve) => {
      resolveRequest = () => resolve(treeResponse(sampleTree()));
    });
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(DeptManagementPage, { global: { plugins: [pinia] } });
    expect(wrapper.text()).toContain('正在校验会话并加载权限…');
    await wrapper.vm.$nextTick();
    expect(wrapper.text()).toContain('正在加载部门树…');
    expect(wrapper.findAll('.skeleton-row')).toHaveLength(6);
    resolveRequest();
    await flushPromises();
    expect(wrapper.text()).toContain('部门A');
  });
  it('只读模式显示只读提示并隐藏新增、编辑、删除入口', async () => {
    apiClient.defaults.adapter = async () => treeResponse(sampleTree());
    const wrapper = await mountPage({ readOnly: true });
    expect(wrapper.text()).toContain('只读模式：仅可查看部门树。');
    expect(wrapper.findAll('button').some((button) => button.text() === '新增部门')).toBe(false);
    expect(wrapper.findAll('tbody button')).toHaveLength(2);
    expect(wrapper.findAll('tbody button').every((button) => button.attributes('aria-label')?.includes('部'))).toBe(true);
  });
  it('新增部门抽屉默认上级为根部门，提交携带幂等键并成功刷新树', async () => {
    let tree = sampleTree();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post') {
        tree = sampleTree();
        tree[0].children.push({
          deptId: '8',
          parentId: '1',
          deptName: '新部门',
          displayOrder: 2,
          remark: '新备注',
          isRoot: false,
          version: 0,
          createTime: '2027-01-01T11:00:00+08:00',
          children: [],
        });
        return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200);
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(wrapper, '新增部门');
    expect(wrapper.find('[role="dialog"]').text()).toContain('新增部门');
    expect((wrapper.find('#deptParentId').element as HTMLSelectElement).value).toBe('1');
    await wrapper.find('#deptName').setValue('新部门');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('#remark').setValue('新备注');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    const postCall = calls.find((call) => call.method?.toLowerCase() === 'post')!;
    expect(JSON.parse(String(postCall.data))).toEqual({
      parentId: '1',
      deptName: '新部门',
      displayOrder: 2,
      remark: '新备注',
    });
    expect(headerOf(postCall, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已创建部门「新部门」。');
    expect(wrapper.find('.dept-drawer').exists()).toBe(false);
    expect(wrapper.text()).toContain('新部门');
  });
  it('新增同名冲突在字段旁提示并保留输入，网络失败重试复用同一幂等键', async () => {
    let postCount = 0;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post') {
        postCount += 1;
        if (postCount === 1) {
          return response(envelope(150001, '同级部门名称已存在', null), 409);
        }
        if (postCount === 2) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200);
      }
      if (postCount >= 3) {
        const tree = sampleTree();
        tree[0].children.push({
          deptId: '8', parentId: '1', deptName: '部门A', displayOrder: 2, remark: '',
          isRoot: false, version: 0, createTime: '2027-01-01T11:00:00+08:00', children: [],
        });
        return treeResponse(tree);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(wrapper, '新增部门');
    await wrapper.find('#deptName').setValue('部门A');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('同级部门名称已存在，请更换。');
    expect((wrapper.find('#deptName').element as HTMLInputElement).value).toBe('部门A');
    const firstKey = headerOf(calls.find((call) => call.method?.toLowerCase() === 'post')!, 'Idempotency-Key');
    await wrapper.find('#deptName').setValue('部门A新');
    await wrapper.find('#displayOrder').setValue('3');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    expect(wrapper.findAll('button').some((button) => button.text() === '重试')).toBe(true);
    const postCallsBeforeRetry = calls.filter((call) => call.method?.toLowerCase() === 'post');
    expect(headerOf(postCallsBeforeRetry.at(-1)!, 'Idempotency-Key')).not.toBe(firstKey);
    await clickButton(wrapper, '重试');
    const postCalls = calls.filter((call) => call.method?.toLowerCase() === 'post');
    expect(headerOf(postCalls[1], 'Idempotency-Key')).toBe(headerOf(postCalls[2], 'Idempotency-Key'));
    expect(JSON.parse(String(postCalls[2].data))).toEqual(JSON.parse(String(postCalls[1].data)));
    expect(wrapper.text()).toContain('已创建部门「部门A新」。');
  });
  it('搜索过滤后编辑部门仍从完整树排除隐藏的自身与全部后代候选', async () => {
    const fullTree = sampleTree();
    fullTree[0].children[0].children.push({
      deptId: '5',
      parentId: '2',
      deptName: '部门A2',
      displayOrder: 2,
      remark: '',
      isRoot: false,
      version: 0,
      createTime: '2027-01-01T10:03:00+08:00',
      children: [],
    });
    apiClient.defaults.adapter = async () => treeResponse(fullTree);
    const wrapper = await mountPage();
    await wrapper.find('#deptSearch').setValue('部门A1');
    expect(wrapper.findAll('tbody tr').map((row) => row.find('.dept-name').text())).toEqual([
      '根部门', '部门A', '部门A1',
    ]);
    await clickButton(findRow(wrapper, '部门A')!, '编辑');
    const optionValues = wrapper
      .findAll('#deptParentId option')
      .map((option) => option.attributes('value'))
      .filter((value) => value !== '');
    expect(optionValues).toEqual(['1', '3']);
    expect(optionValues).not.toContain('2');
    expect(optionValues).not.toContain('4');
    expect(optionValues).not.toContain('5');
  });
  it('创建与删除幂等重放时展示 C-G-11 重放提示而非新操作成功文案', async () => {
    let tree = sampleTree();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(0, 'success', { deptId: '8', version: 0 }), 200, {
          'Idempotent-Replay': 'true',
        });
      }
      if (config.method?.toLowerCase() === 'delete') {
        tree = sampleTree();
        tree[0].children = tree[0].children.filter((item) => item.deptId !== '3');
        return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(wrapper, '新增部门');
    await wrapper.find('#deptName').setValue('新部门');
    await wrapper.find('#displayOrder').setValue('1');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已创建部门「新部门」。');
    await wrapper.find('#deptSearch').setValue('');
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除部门');
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已删除部门「部门B」。');
    expect(calls.filter((call) => call.method?.toLowerCase() === 'delete')).toHaveLength(1);
  });
  it('编辑幂等重放时展示 C-G-11 重放提示并保留刷新结果', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put') {
        return response(envelope(0, 'success', { deptId: '2', version: 1 }), 200, {
          'Idempotent-Replay': 'true',
        });
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '部门A')!, '编辑');
    await wrapper.find('#deptName').setValue('部门A改');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(calls.filter((call) => call.method?.toLowerCase() === 'put')).toHaveLength(1);
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).not.toContain('已保存部门「部门A改」。');
  });
  it('删除返回 100002 时清理认证状态并跳转登录页保留原地址', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/depts', component: { template: '<div />' } },
        { path: '/login', component: { template: '<div />' } },
      ],
    });
    await router.push('/depts');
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
    const wrapper = mount(DeptManagementPage, {
      global: { plugins: [pinia, router] },
    });
    await flushPromises();
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除部门');
    await flushPromises();
    expect(authStore.isAuthenticated).toBe(false);
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/depts');
    expect(wrapper.find('.page-error').text()).toContain('登录状态已失效，请重新登录。');
    wrapper.unmount();
  });
  it('编辑非根部门排除自身与子树并提交 version，100005 展示刷新数据按钮', async () => {
    const calls: AxiosRequestConfig[] = [];
    let putAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        if (putAttempt === 1) {
          return response(
            envelope(
              100005,
              '资源状态冲突',
              null,
            ),
            409,
          );
        }
        return response(envelope(0, 'success', { deptId: '2', version: 1 }), 200);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    const rowA = findRow(wrapper, '部门A')!;
    await clickButton(rowA, '编辑');
    expect(wrapper.find('.dept-drawer').text()).toContain('编辑部门「部门A」');
    expect(wrapper.text()).toContain('不可移动到自身或下级部门');
    const optionValues = wrapper
      .findAll('#deptParentId option')
      .map((option) => option.attributes('value'))
      .filter((value) => value !== '');
    expect(optionValues).toEqual(['1', '3']);
    await wrapper.find('#deptName').setValue('部门A改');
    await wrapper.find('#displayOrder').setValue('2');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(true);
    expect((wrapper.find('#deptName').element as HTMLInputElement).value).toBe('部门A改');
    const putCall = calls.find((call) => call.method?.toLowerCase() === 'put')!;
    expect(putCall.url).toBe('/v1/depts/2');
    expect(JSON.parse(String(putCall.data))).toEqual({
      parentId: '1', deptName: '部门A改', displayOrder: 2, remark: '备注A', version: 0,
    });
    await clickButton(wrapper, '刷新数据');
    expect(calls.filter((call) => call.method?.toLowerCase() === 'get').length).toBeGreaterThanOrEqual(2);
  });
});
