import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import DictManagementPage from '@/views/config/dict/DictManagementPage.vue';

const TYPE = {
  dictTypeId: '12',
  dictCode: 'user_status',
  dictName: '用户状态',
  enableStatus: 'ENABLED',
  remark: '状态备注',
  version: 0,
};

const ITEM = {
  dictItemId: '21',
  dictTypeId: '12',
  itemValue: '1',
  itemLabel: '启用',
  displayOrder: 1,
  enableStatus: 'ENABLED',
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
  return { code, message, data, traceId: 'trace-p09' };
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
  'sys:dict:list',
  'sys:dict:create',
  'sys:dict:update',
  'sys:dict:delete',
]) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authz = useAuthzStore();
  authz.$patch({ loaded: true, permissionCodes: permissions });
  const wrapper = mount(DictManagementPage, { global: { plugins: [pinia] } });
  return { wrapper, authz };
}

async function clickButton(root: VueWrapper, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}

describe('P09 字典管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('首次渲染展示启动态、加载类型列表并选择类型加载存在性与字典项', async () => {
    const calls: AxiosRequestConfig[] = [];
    let resolveTypes: () => void = () => undefined;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/dict-types') {
        if (calls.length === 1) {
          await new Promise<void>((resolve) => {
            resolveTypes = resolve;
          });
        }
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.url === '/v1/dict-types/12/items') {
        if (config.params?.pageSize === 1) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };

    const { wrapper } = await mountPage();
    expect(wrapper.text()).toContain('正在加载字典类型…');
    resolveTypes();
    await flushPromises();

    expect(wrapper.find('h1').text()).toBe('字典管理');
    expect(wrapper.text()).toContain('按类型维护字典项；业务按类型编码读取时仅返回启用类型下的启用项。名称、编码筛选为精确匹配。');
    expect(wrapper.text()).toContain('排序：创建时间降序');
    expect(wrapper.text()).toContain('用户状态');
    expect(wrapper.text()).toContain('user_status');
    expect(wrapper.text()).toContain('请从左侧选择字典类型，查看并维护字典项。');

    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();

    expect(calls.some((call) => call.url === '/v1/dict-types/12/items' && call.params?.pageSize === 1)).toBe(true);
    expect(wrapper.text()).toContain('编辑类型');
    expect(wrapper.text()).toContain('停用类型');
    expect(wrapper.text()).toContain('删除类型');
    expect(wrapper.text()).toContain('新增字典项');
    expect(wrapper.text()).toContain('排序：显示顺序升序');
    expect(wrapper.find('table').text()).toContain('启用');
    expect(wrapper.find('table').text()).toContain('显示顺序');
    const deleteButton = wrapper.findAll('button').find((b) => b.text() === '删除类型')!;
    expect(deleteButton.attributes('disabled')).toBeDefined();
    expect(wrapper.text()).toContain('存在字典项，不可删除');
  });

  it('按名称与状态筛选类型支持 chips 与清除全部筛选', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('#dictTypeNameFilter').setValue('用户状态');
    await wrapper.find('#dictTypeStatusFilter').setValue('ENABLED');
    await clickButton(wrapper, '查询');
    expect(calls.at(-1)?.params).toMatchObject({
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
    expect(wrapper.text()).toContain('字典类型名称：用户状态');
    expect(wrapper.text()).toContain('状态：启用');
    await clickButton(wrapper, '清除全部筛选');
    expect(calls.at(-1)?.params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('新增字典类型打开抽屉、提交携带幂等键并刷新列表', async () => {
    const calls: AxiosRequestConfig[] = [];
    let created = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'post' && config.url === '/v1/dict-types') {
        created = true;
        return response(envelope(0, 'success', { dictTypeId: '30', version: 0 }), 200);
      }
      const list = created
        ? [TYPE, {
          dictTypeId: '30', dictCode: 'new_type', dictName: '新类型', enableStatus: 'ENABLED', remark: '', version: 0,
        }]
        : [TYPE];
      return response(envelope(0, 'success', { total: list.length, list }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await clickButton(wrapper, '新增字典类型');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true);
    await wrapper.find('#dictTypeCode').setValue('new_type');
    await wrapper.find('#dictTypeName').setValue('新类型');
    await clickButton(wrapper, '创建类型');

    const postCall = calls.find((call) => call.method?.toLowerCase() === 'post');
    expect(postCall?.url).toBe('/v1/dict-types');
    expect(headerOf(postCall!, 'Idempotency-Key')).toBeTruthy();
    expect(JSON.parse(String(postCall!.data))).toEqual({
      dictCode: 'new_type',
      dictName: '新类型',
      enableStatus: 'ENABLED',
      remark: '',
    });
    expect(wrapper.text()).toContain('新类型');
    expect(wrapper.text()).toContain('已创建');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
  });

  it('字典项加载失败保留类型列表与选中类型并展示局部错误重试', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/dict-types') {
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.params?.pageSize === 1) {
        return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
      }
      return response(envelope(100500, '系统内部错误', null), 500);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('用户状态');
    expect(wrapper.text()).toContain('字典项加载失败，已显示字典类型列表。');
    expect(wrapper.findAll('button').some((b) => b.text() === '重试加载字典项')).toBe(true);
  });

  it('整页 403 展示无权限文案与返回/退出入口，只读模式隐藏写入口', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const forbidden = await mountPage();
    await flushPromises();
    expect(forbidden.wrapper.text()).toContain('无权限访问');
    expect(forbidden.wrapper.text()).toContain('sys:dict:list');
    await clickButton(forbidden.wrapper, '返回上一个可用页面');
    expect(forbidden.wrapper.emitted('back')).toHaveLength(1);
    await clickButton(forbidden.wrapper, '退出登录');
    expect(forbidden.wrapper.emitted('logout')).toHaveLength(1);

    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/dict-types') {
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.params?.pageSize === 1) {
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const readOnly = await mountPage(['sys:dict:list']);
    await flushPromises();
    expect(readOnly.wrapper.text()).toContain('只读模式：仅可查看字典类型与字典项。');
    expect(readOnly.wrapper.findAll('button').some((b) => b.text() === '新增字典类型')).toBe(false);
    await readOnly.wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    expect(readOnly.wrapper.findAll('button').some((b) => b.text() === '编辑类型')).toBe(false);
    expect(readOnly.wrapper.findAll('button').some((b) => b.text() === '删除类型')).toBe(false);
  });

  it('编辑类型 100005 提供刷新数据并重建抽屉回填最新名称与版本', async () => {
    let putAttempt = 0;
    let latest = { ...TYPE };
    const putBodies: Record<string, unknown>[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/dict-types' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', { total: 1, list: [latest] }), 200);
      }
      if (config.url === '/v1/dict-types/12' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', latest), 200);
      }
      if (config.url === '/v1/dict-types/12' && config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        putBodies.push(JSON.parse(String(config.data)) as Record<string, unknown>);
        if (putAttempt === 1) {
          return response(envelope(100005, '资源状态冲突', null), 409);
        }
        latest = { ...latest, dictName: '最新名称', version: 2 };
        return response(envelope(0, 'success', { dictTypeId: '12', version: 2 }), 200);
      }
      if (config.url === '/v1/dict-types/12/items') {
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      return response(envelope(0, 'success', null), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    await clickButton(wrapper, '编辑类型');
    await wrapper.find('#dictTypeName').setValue('用户状态');
    await clickButton(wrapper, '保存修改');
    expect(wrapper.find('[role="dialog"]').text()).toContain('数据状态已变化');
    expect(wrapper.findAll('button').some((b) => b.text() === '刷新数据')).toBe(true);

    latest = { ...TYPE, dictName: '最新名称', version: 1 };
    await clickButton(wrapper, '刷新数据');
    expect((wrapper.find('#dictTypeName').element as HTMLInputElement).value).toBe('最新名称');
    await clickButton(wrapper, '保存修改');
    expect(putAttempt).toBe(2);
    expect(putBodies[1]).toMatchObject({ dictName: '最新名称', version: 1 });
    expect(wrapper.text()).toContain('已保存');
  });

  it('停用类型经确认框提交当前字段与版本并刷新状态', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/dict-types') {
        const status = calls.some((call) => call.method?.toLowerCase() === 'put') ? 'DISABLED' : 'ENABLED';
        return response(envelope(0, 'success', {
          total: 1, list: [{ ...TYPE, enableStatus: status, version: status === 'DISABLED' ? 1 : 0 }],
        }), 200);
      }
      if (config.url === '/v1/dict-types/12/items') {
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      if (config.method?.toLowerCase() === 'put' && config.url === '/v1/dict-types/12') {
        return response(envelope(0, 'success', { dictTypeId: '12', version: 1 }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    const deleteButton = wrapper.findAll('button').find((b) => b.text() === '删除类型')!;
    expect(deleteButton.attributes('disabled')).toBeUndefined();
    await clickButton(wrapper, '停用类型');
    expect(wrapper.text()).toContain('停用字典类型「用户状态」？');
    await clickButton(wrapper, '停用');
    const putCall = calls.find((call) => call.method?.toLowerCase() === 'put');
    expect(putCall?.url).toBe('/v1/dict-types/12');
    expect(JSON.parse(String(putCall!.data))).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'DISABLED',
      remark: '状态备注',
      version: 0,
    });
    expect(wrapper.text()).toContain('已停用');
  });
});
