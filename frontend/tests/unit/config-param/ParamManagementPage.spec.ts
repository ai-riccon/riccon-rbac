import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import ParamManagementPage from '@/views/config/param/ParamManagementPage.vue';

const PARAM = {
  paramId: '12',
  paramCode: 'sys.upload.limit',
  paramName: '上传限制',
  paramValue: '10',
  enableStatus: 'ENABLED',
  remark: '备注',
  version: 0,
};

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
  return { code, message, data, traceId: 'trace-p10' };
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

async function mountPage(permissions: string[] = [
  'sys:param:list',
  'sys:param:create',
  'sys:param:update',
  'sys:param:status',
  'sys:param:delete',
]) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authz = useAuthzStore();
  authz.$patch({ loaded: true, permissionCodes: permissions });
  const wrapper = mount(ParamManagementPage, { global: { plugins: [pinia] } });
  return { wrapper, authz };
}

async function clickButton(root: VueWrapper, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}

describe('P10 参数管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('首次渲染展示启动态并加载参数列表字段与排序说明', async () => {
    let resolveList: () => void = () => undefined;
    let listCallCount = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/params') {
        listCallCount += 1;
        if (listCallCount === 1) {
          await new Promise<void>((resolve) => {
            resolveList = resolve;
          });
        }
        return response(envelope(0, 'success', { total: 1, list: [PARAM] }), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };

    const { wrapper } = await mountPage();
    expect(wrapper.text()).toContain('正在校验会话并加载权限…');
    resolveList();
    await flushPromises();

    expect(wrapper.find('h1').text()).toBe('参数管理');
    expect(wrapper.text()).toContain(
      '按参数编码维护配置值；停用后按编码读取将返回参数已停用且不返回值。名称、编码筛选为精确匹配。',
    );
    expect(wrapper.text()).toContain('排序：创建时间降序');
    expect(wrapper.text()).toContain('共 1 条');
    expect(wrapper.find('table').text()).toContain('上传限制');
    expect(wrapper.find('table').text()).toContain('sys.upload.limit');
    expect(wrapper.find('table').text()).toContain('10');
    expect(wrapper.find('table').text()).toContain('启用');
    expect(wrapper.find('table').text()).toContain('备注');
  });

  it('按名称、编码与状态筛选展示 chips 并支持清除全部筛选', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [PARAM] }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('#paramNameFilter').setValue('上传限制');
    await wrapper.find('#paramCodeFilter').setValue('sys.upload.limit');
    await wrapper.find('#paramEnableStatusFilter').setValue('ENABLED');
    await clickButton(wrapper, '查询');
    expect(calls.at(-1)?.params).toMatchObject({
      paramName: '上传限制',
      paramCode: 'sys.upload.limit',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
    expect(wrapper.text()).toContain('参数名称：上传限制');
    expect(wrapper.text()).toContain('参数编码：sys.upload.limit');
    expect(wrapper.text()).toContain('状态：启用');
    await clickButton(wrapper, '清除全部筛选');
    expect(calls.at(-1)?.params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('新增参数抽屉提交携带幂等键与默认启用并刷新列表', async () => {
    const calls: AxiosRequestConfig[] = [];
    let created = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post' && config.url === '/v1/params') {
        created = true;
        return response(envelope(0, 'success', { paramId: '30', version: 0 }), 200);
      }
      const list = created ? [PARAM, { ...PARAM, paramId: '30', paramCode: 'sys.new.param', paramName: '新参数' }] : [PARAM];
      return response(envelope(0, 'success', { total: list.length, list }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await clickButton(wrapper, '新增参数');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true);
    expect(wrapper.text()).toContain('新增参数');
    await wrapper.find('#paramCode').setValue('sys.new.param');
    await wrapper.find('#paramName').setValue('新参数');
    await wrapper.find('#paramValue').setValue('20');
    await clickButton(wrapper, '创建参数');

    const postCall = calls.find((call) => call.method?.toLowerCase() === 'post');
    expect(postCall?.url).toBe('/v1/params');
    expect(headerOf(postCall!, 'Idempotency-Key')).toBeTruthy();
    expect(JSON.parse(String(postCall!.data))).toEqual({
      paramCode: 'sys.new.param',
      paramName: '新参数',
      paramValue: '20',
      enableStatus: 'ENABLED',
      remark: '',
    });
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(wrapper.text()).toContain('已创建参数');
    expect(wrapper.text()).toContain('新参数');
  });

  it('编辑参数 100005 展示刷新数据并回填最新版本与值', async () => {
    let putAttempt = 0;
    let latest = { ...PARAM };
    const putBodies: Record<string, unknown>[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/params' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', { total: 1, list: [latest] }), 200);
      }
      if (config.url === '/v1/params/12' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', latest), 200);
      }
      if (config.url === '/v1/params/12' && config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        putBodies.push(JSON.parse(String(config.data)) as Record<string, unknown>);
        if (putAttempt === 1) {
          return response(envelope(100005, '资源状态冲突', null), 409);
        }
        latest = { ...latest, paramName: '更新后的名称', paramValue: '25', version: 2 };
        return response(envelope(0, 'success', { paramId: '12', version: 2 }), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await clickButton(wrapper, '编辑');
    await wrapper.find('#paramName').setValue('上传限制');
    await clickButton(wrapper, '保存修改');
    expect(wrapper.find('[role="dialog"]').text()).toContain('数据状态已变化');
    expect(wrapper.text()).toContain('你的输入已保留');
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(true);

    latest = { ...latest, paramName: '最新名称', version: 1 };
    await clickButton(wrapper, '刷新数据');
    expect((wrapper.find('#paramName').element as HTMLInputElement).value).toBe('最新名称');
    await clickButton(wrapper, '保存修改');
    expect(putAttempt).toBe(2);
    expect(putBodies[1]).toMatchObject({ paramName: '最新名称', version: 1 });
    expect(putBodies[1].enableStatus).toBeUndefined();
    expect(putBodies[1].paramCode).toBeUndefined();
    expect(wrapper.text()).toContain('已保存参数');
  });

  it('停用参数经确认框提交状态与版本并刷新', async () => {
    const calls: AxiosRequestConfig[] = [];
    let disabled = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/params/12/status') {
        disabled = true;
        return response(envelope(0, 'success', { paramId: '12', enableStatus: 'DISABLED', version: 1 }), 200);
      }
      return response(envelope(0, 'success', {
        total: 1,
        list: [{ ...PARAM, enableStatus: disabled ? 'DISABLED' : 'ENABLED', version: disabled ? 1 : 0 }],
      }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await clickButton(wrapper, '停用');
    expect(wrapper.find('[role="dialog"]').text()).toContain('停用参数「上传限制」？');
    expect(wrapper.find('[role="dialog"]').text()).toContain(
      '停用后按编码读取将返回参数已停用且不返回参数值；可稍后重新启用。',
    );
    await clickButton(wrapper, '停用参数');
    const statusCall = calls.find((call) => call.url === '/v1/params/12/status');
    expect(statusCall?.method?.toLowerCase()).toBe('put');
    expect(JSON.parse(String(statusCall!.data))).toEqual({ enableStatus: 'DISABLED', version: 0 });
    expect(headerOf(statusCall!, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已停用参数，按编码读取将不再返回参数值。');
    await clickButton(wrapper, '启用');
    expect(wrapper.text()).toContain('已启用参数');
  });

  it('删除参数经确认框携带 version 查询参数与幂等键', async () => {
    const calls: AxiosRequestConfig[] = [];
    let deleted = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        deleted = true;
        return response(envelope(0, 'success', null), 200);
      }
      const list = deleted ? [] : [PARAM];
      return response(envelope(0, 'success', { total: list.length, list }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await clickButton(wrapper, '删除');
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.text()).toContain('删除参数「上传限制」？');
    expect(dialog.text()).toContain('删除后按编码读取该参数将返回未找到结果，此操作不可撤销。');
    await clickButton(wrapper, '删除参数');
    const deleteCall = calls.find((call) => call.method?.toLowerCase() === 'delete');
    expect(deleteCall?.url).toBe('/v1/params/12');
    expect(deleteCall?.params).toEqual({ version: 0 });
    expect(headerOf(deleteCall!, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已删除参数');
    expect(wrapper.text()).toContain('暂无参数');
    expect(wrapper.text()).toContain('创建参数后可供业务按编码读取。');
  });

  it('403 展示无权限视图与返回/退出入口且只读模式隐藏写操作', async () => {
    apiClient.defaults.adapter = async () => response(envelope(100003, '无操作权限', null), 403);
    const forbidden = await mountPage();
    await flushPromises();
    expect(forbidden.wrapper.text()).toContain('无权限访问');
    expect(forbidden.wrapper.text()).toContain('sys:param:list');
    await clickButton(forbidden.wrapper, '返回上一个可用页面');
    expect(forbidden.wrapper.emitted('back')).toHaveLength(1);
    await clickButton(forbidden.wrapper, '退出登录');
    expect(forbidden.wrapper.emitted('logout')).toHaveLength(1);

    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/params') {
        return response(envelope(0, 'success', { total: 1, list: [PARAM] }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const readOnly = await mountPage(['sys:param:list']);
    await flushPromises();
    expect(readOnly.wrapper.text()).toContain('只读模式：仅可查看参数列表。');
    expect(readOnly.wrapper.findAll('button').some((button) => button.text() === '新增参数')).toBe(false);
    expect(readOnly.wrapper.findAll('button').some((button) => button.text() === '编辑')).toBe(false);
    expect(readOnly.wrapper.findAll('button').some((button) => button.text() === '停用')).toBe(false);
    expect(readOnly.wrapper.findAll('button').some((button) => button.text() === '删除')).toBe(false);
  });

  it('列表加载失败展示错误卡并可重试，空态区分无筛选与有筛选', async () => {
    let fail = true;
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (fail) {
        return response(envelope(100500, '系统内部错误', null), 500);
      }
      if (config.params?.paramName === '不存在') {
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    expect(wrapper.text()).toContain('参数列表加载失败。请稍后重试，或检查网络连接。');
    expect(wrapper.findAll('button').some((button) => button.text() === '重试')).toBe(true);
    fail = false;
    await clickButton(wrapper, '重试');
    expect(wrapper.text()).toContain('暂无参数');
    expect(wrapper.text()).toContain('创建参数后可供业务按编码读取。');
    await wrapper.find('#paramNameFilter').setValue('不存在');
    await clickButton(wrapper, '查询');
    expect(calls.at(-1)?.params).toMatchObject({ paramName: '不存在' });
    expect(wrapper.text()).toContain('没有符合筛选条件的参数');
    expect(wrapper.findAll('button').some((button) => button.text() === '清除全部筛选')).toBe(true);
  });
});
