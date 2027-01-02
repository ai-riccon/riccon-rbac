import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { nextTick } from 'vue';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import DictManagementPage from '@/views/config/dict/DictManagementPage.vue';
import DictItemTable from '@/views/config/dict/DictItemTable.vue';
import DictTypePanel from '@/views/config/dict/DictTypePanel.vue';

const TYPE = {
  dictTypeId: '12',
  dictCode: 'user_status',
  dictName: '用户状态',
  enableStatus: 'ENABLED' as const,
  remark: '状态备注',
  version: 0,
};

const ITEM = {
  dictItemId: '21',
  dictTypeId: '12',
  itemValue: '1',
  itemLabel: '启用',
  displayOrder: 1,
  enableStatus: 'ENABLED' as const,
  version: 0,
};

const LATEST_ITEM = {
  ...ITEM,
  itemLabel: '启用最新',
  displayOrder: 5,
  version: 7,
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
  return { code, message, data, traceId: 'trace-p09-remediation' };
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

describe('P09 字典管理遗留修复', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('字典项编辑 100005 刷新按 itemValue 精确定位并回填最新版本，20,000 容量下以最新 version 提交成功', async () => {
    const calls: AxiosRequestConfig[] = [];
    let putAttempt = 0;
    const putBodies: Record<string, unknown>[] = [];
    const adapter = async (config: AxiosRequestConfig): Promise<AxiosResponse> => {
      calls.push(config);
      if (config.url === '/v1/dict-types' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.url === '/v1/dict-types/12/items' && config.method?.toLowerCase() === 'get') {
        const params = (config.params ?? {}) as Record<string, unknown>;
        if (params.itemValue === '1' && params.pageSize === 200) {
          return response(envelope(0, 'success', { total: 20000, list: [LATEST_ITEM] }), 200);
        }
        if (params.pageSize === 1) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        if (params.itemLabel === '不存在') {
          return response(envelope(0, 'success', { total: 0, list: [] }), 200);
        }
        return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
      }
      if (config.url === '/v1/dict-items/21' && config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        putBodies.push(JSON.parse(String(config.data)) as Record<string, unknown>);
        if (putAttempt === 1) {
          return response(envelope(100005, '资源状态冲突', null), 409);
        }
        return response(envelope(0, 'success', { dictItemId: '21', version: 8 }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };

    apiClient.defaults.adapter = adapter;
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    const editButton = wrapper.find('.dict-item-table').findAll('button').find((b) => b.text() === '编辑')!;
    await editButton.trigger('click');
    await flushPromises();
    await clickButton(wrapper, '保存修改');
    expect(wrapper.find('[role="dialog"]').text()).toContain('数据状态已变化');
    expect(wrapper.findAll('button').some((b) => b.text() === '刷新数据')).toBe(true);

    await wrapper.find('#dictItemLabelFilter').setValue('不存在');
    const query = wrapper.find('.item-filter-form').findAll('button').find((b) => b.text() === '查询')!;
    await query.trigger('click');
    await flushPromises();
    expect(wrapper.find('.dict-item-panel').text()).toContain('没有符合筛选条件的字典项');

    await clickButton(wrapper, '刷新数据');
    expect(wrapper.find('#dictItemLabel').element).toHaveProperty('value', '启用最新');
    expect(wrapper.find('#dictItemDisplayOrder').element).toHaveProperty('value', '5');
    const exactCalls = calls.filter((call) => {
      const params = (call.params ?? {}) as Record<string, unknown>;
      return call.url === '/v1/dict-types/12/items' && params.itemValue === '1';
    });
    expect(exactCalls).toHaveLength(1);
    expect(exactCalls[0].params).toMatchObject({ itemValue: '1', pageNum: 1, pageSize: 200 });

    await clickButton(wrapper, '保存修改');
    expect(putAttempt).toBe(2);
    expect(putBodies[1]).toMatchObject({
      itemValue: '1',
      itemLabel: '启用最新',
      displayOrder: 5,
      enableStatus: 'ENABLED',
      version: 7,
    });
    expect(wrapper.text()).toContain('已保存');
  });

  it('字典项 100005 刷新精确查询未命中时兜底扫描至合法第 51 页定位并回填最新版本', async () => {
    let putAttempt = 0;
    const fallbackPages: number[] = [];
    const adapter = async (config: AxiosRequestConfig): Promise<AxiosResponse> => {
      if (config.url === '/v1/dict-types' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.url === '/v1/dict-types/12/items' && config.method?.toLowerCase() === 'get') {
        const params = (config.params ?? {}) as Record<string, unknown>;
        if (params.itemValue === '1' && params.pageSize === 200) {
          return response(envelope(0, 'success', { total: 0, list: [] }), 200);
        }
        if (params.pageSize === 1) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        if (params.pageSize === 200 && params.itemValue === undefined && params.itemLabel === undefined) {
          const pageNum = Number(params.pageNum);
          fallbackPages.push(pageNum);
          if (pageNum === 51) {
            return response(envelope(0, 'success', { total: 10200, list: [LATEST_ITEM] }), 200);
          }
          const rows = Array.from({ length: 200 }, (_, index) => ({
            ...ITEM,
            dictItemId: String(100000 + pageNum * 1000 + index),
            itemValue: `v-${pageNum}-${index}`,
            itemLabel: `项-${pageNum}-${index}`,
          }));
          return response(envelope(0, 'success', { total: 10200, list: rows }), 200);
        }
        return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
      }
      if (config.url === '/v1/dict-items/21' && config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        if (putAttempt === 1) {
          return response(envelope(100005, '资源状态冲突', null), 409);
        }
        return response(envelope(0, 'success', { dictItemId: '21', version: 8 }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    apiClient.defaults.adapter = adapter;
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    const editButton = wrapper.find('.dict-item-table').findAll('button').find((b) => b.text() === '编辑')!;
    await editButton.trigger('click');
    await flushPromises();
    await clickButton(wrapper, '保存修改');
    await clickButton(wrapper, '刷新数据');
    expect(fallbackPages.at(-1)).toBe(51);
    expect(fallbackPages.every((pageNum) => pageNum <= 51)).toBe(true);
    expect(wrapper.find('#dictItemLabel').element).toHaveProperty('value', '启用最新');
  });

  it('字典项 100005 刷新找不到目标时展示明确错误并刷新列表，不静默保留旧 version', async () => {
    let putAttempt = 0;
    let itemListCalls = 0;
    const adapter = async (config: AxiosRequestConfig): Promise<AxiosResponse> => {
      if (config.url === '/v1/dict-types' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', { total: 1, list: [TYPE] }), 200);
      }
      if (config.url === '/v1/dict-types/12/items' && config.method?.toLowerCase() === 'get') {
        itemListCalls += 1;
        const params = (config.params ?? {}) as Record<string, unknown>;
        if (params.itemValue === '1') {
          return response(envelope(0, 'success', { total: 0, list: [] }), 200);
        }
        if (params.pageSize === 1 || params.pageSize === 20) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      if (config.url === '/v1/dict-items/21' && config.method?.toLowerCase() === 'put') {
        putAttempt += 1;
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    apiClient.defaults.adapter = adapter;
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await flushPromises();
    const editButton = wrapper.find('.dict-item-table').findAll('button').find((b) => b.text() === '编辑')!;
    await editButton.trigger('click');
    await flushPromises();
    await clickButton(wrapper, '保存修改');
    expect(putAttempt).toBe(1);
    expect(wrapper.find('[role="dialog"]').text()).toContain('数据状态已变化');
    const beforeRefresh = itemListCalls;
    await clickButton(wrapper, '刷新数据');
    expect(wrapper.find('[role="dialog"]').text()).toContain('目标资源不存在或已被删除，请刷新列表后重试。');
    expect(wrapper.findAll('button').some((b) => b.text() === '刷新数据')).toBe(false);
    expect(itemListCalls).toBeGreaterThanOrEqual(beforeRefresh + 2);
    expect(wrapper.text()).not.toContain('已保存');
  });

  it('P09 右面板加载时声明 aria-busy，挂起写请求时全部写按钮禁用、aria-busy 且显示处理中', async () => {
    let resolveItems: () => void = () => undefined;
    let resolvePut: () => void = () => undefined;
    let disabledRequested = false;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig): Promise<AxiosResponse> => {
      if (config.url === '/v1/dict-types' && config.method?.toLowerCase() === 'get') {
        const status = disabledRequested ? 'DISABLED' : 'ENABLED';
        return response(envelope(0, 'success', {
          total: 1,
          list: [{ ...TYPE, enableStatus: status, version: disabledRequested ? 1 : 0 }],
        }), 200);
      }
      if (config.url === '/v1/dict-types/12/items' && config.method?.toLowerCase() === 'get') {
        const params = (config.params ?? {}) as Record<string, unknown>;
        if (params.pageSize === 1) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        if (params.pageSize === 200) {
          return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
        }
        await new Promise<void>((resolve) => {
          resolveItems = resolve;
        });
        return response(envelope(0, 'success', { total: 1, list: [ITEM] }), 200);
      }
      if (config.url === '/v1/dict-types/12' && config.method?.toLowerCase() === 'put') {
        disabledRequested = true;
        await new Promise<void>((resolve) => {
          resolvePut = resolve;
        });
        return response(envelope(0, 'success', { dictTypeId: '12', version: 1 }), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const { wrapper } = await mountPage();
    await flushPromises();
    await wrapper.find('.dict-type-item').trigger('click');
    await nextTick();
    const panel = wrapper.find('.dict-item-panel');
    expect(panel.attributes('aria-busy')).toBe('true');
    expect(panel.find('[role="status"]').attributes('aria-busy')).toBe('true');
    resolveItems();
    await flushPromises();
    expect(wrapper.find('.dict-item-panel').attributes('aria-busy')).toBeUndefined();

    const disableButton = wrapper.find('.item-type-actions').findAll('button')
      .find((button) => button.text() === '停用类型')!;
    await disableButton.trigger('click');
    await flushPromises();
    const confirm = wrapper.find('.dict-dialog');
    const confirmButton = confirm.findAll('button').find((button) => button.text() === '停用')!;
    await confirmButton.trigger('click');
    await nextTick();
    await Promise.resolve();
    expect(wrapper.find('.dict-item-panel').attributes('aria-busy')).toBe('true');
    const writeButtons = [
      ...wrapper.findAll('.item-type-actions button'),
      ...wrapper.findAll('.row-actions button'),
    ];
    expect(writeButtons.length).toBeGreaterThan(0);
    for (const button of writeButtons) {
      expect(button.attributes('disabled')).toBeDefined();
      expect(button.attributes('aria-busy')).toBe('true');
      expect(button.text()).toBe('处理中…');
    }
    resolvePut();
    await flushPromises();
    expect(wrapper.find('.dict-item-panel').attributes('aria-busy')).toBeUndefined();
  });

  it('P09 空态新增字典类型按钮提交中显示处理中并带 aria-busy', async () => {
    const wrapper = mount(DictTypePanel, {
      props: {
        types: [],
        total: 0,
        pageNum: 1,
        pageSize: 20,
        loading: false,
        filters: { dictName: '', dictCode: '', enableStatus: 'ALL' },
        selectedTypeId: null,
        canCreate: true,
        submitting: true,
      },
    });
    const button = wrapper.findAll('button').find((item) => item.text() === '处理中…');
    expect(button).toBeDefined();
    expect(button!.attributes('disabled')).toBeDefined();
    expect(button!.attributes('aria-busy')).toBe('true');
  });

  it('P09 空态新增字典项按钮提交中显示处理中并带 aria-busy', async () => {
    const wrapper = mount(DictItemTable, {
      props: {
        items: [],
        total: 0,
        pageNum: 1,
        pageSize: 20,
        loading: false,
        errorMessage: '',
        filters: { itemLabel: '', itemValue: '' },
        canCreate: true,
        canUpdate: true,
        canDelete: true,
        submitting: true,
      },
    });
    const button = wrapper.findAll('button').find((item) => item.text() === '处理中…');
    expect(button).toBeDefined();
    expect(button!.attributes('disabled')).toBeDefined();
    expect(button!.attributes('aria-busy')).toBe('true');
  });
});
