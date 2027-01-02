import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { nextTick } from 'vue';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import { useAuthzStore } from '@/stores/authz';
import ParamConfirmDialog from '@/views/config/param/ParamConfirmDialog.vue';
import ParamDiscardDialog from '@/views/config/param/ParamDiscardDialog.vue';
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

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-param-overlays' };
}

async function mountPage() {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authz = useAuthzStore();
  authz.$patch({
    loaded: true,
    permissionCodes: ['sys:param:list', 'sys:param:create', 'sys:param:update', 'sys:param:status', 'sys:param:delete'],
  });
  return mount(ParamManagementPage, { global: { plugins: [pinia] }, attachTo: document.body });
}

describe('P10 参数抽屉与对话框', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('新增抽屉校验必填与长度，未保存关闭需确认并保留输入', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    await flushPromises();
    const addButton = wrapper.findAll('button').find((button) => button.text() === '新增参数')!;
    await addButton.trigger('click');
    await flushPromises();
    expect(wrapper.find('#paramCode').attributes('aria-required')).toBe('true');
    expect(wrapper.find('label[for="paramName"] [aria-hidden="true"]').text()).toBe('*');
    await wrapper.find('#paramName').trigger('blur');
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').text()).toContain('请输入参数名称。');
    expect(wrapper.find('[role="dialog"]').text()).not.toContain('请输入参数编码。');
    const submit = wrapper.findAll('button').find((button) => button.text() === '创建参数')!;
    await submit.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').text()).toContain('请输入参数编码。');
    expect(wrapper.find('[role="dialog"]').text()).toContain('请输入参数名称。');
    expect(wrapper.find('[role="dialog"]').text()).toContain('请输入参数值。');
    expect(calls.some((call) => call.method?.toLowerCase() === 'post')).toBe(false);
    expect(document.activeElement?.className).toContain('form-error-summary');

    await wrapper.find('#paramCode').setValue('sys.upload.limit');
    await wrapper.find('#paramName').setValue('上传限制');
    await wrapper.find('#paramValue').setValue('10');
    const cancelButton = wrapper.findAll('button').find((button) => button.text() === '取消')!;
    await cancelButton.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('放弃未保存的修改？');
    expect(document.activeElement?.textContent).toContain('继续编辑');
    const continueButton = wrapper.findAll('button').find((button) => button.text() === '继续编辑')!;
    await continueButton.trigger('click');
    await flushPromises();
    expect(wrapper.find('#paramCode').exists()).toBe(true);
    expect((wrapper.find('#paramCode').element as HTMLInputElement).value).toBe('sys.upload.limit');
    await wrapper.findAll('button').find((button) => button.text() === '取消')!.trigger('click');
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '放弃修改')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
  });

  it('新增参数 100005 按场景②提示并保留输入且不显示刷新数据', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '新增参数')!.trigger('click');
    await flushPromises();
    await wrapper.find('#paramCode').setValue('sys.upload.limit');
    await wrapper.find('#paramName').setValue('上传限制');
    await wrapper.find('#paramValue').setValue('10');
    await wrapper.findAll('button').find((button) => button.text() === '创建参数')!.trigger('click');
    await flushPromises();
    await nextTick();
    expect(wrapper.find('[role="dialog"]').text()).toContain(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试。',
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(false);
    expect((wrapper.find('#paramValue').element as HTMLTextAreaElement).value).toBe('10');
    const summary = wrapper.find('[role="alert"].form-error-summary');
    expect(summary.exists()).toBe(true);
    expect(document.activeElement).toBe(summary.element);
  });

  it('服务端 160009 字段错误展示字段与摘要并聚焦错误摘要且保留输入', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(160009, '参数编码已存在', null), 409);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '新增参数')!.trigger('click');
    await flushPromises();
    await wrapper.find('#paramCode').setValue('sys.upload.limit');
    await wrapper.find('#paramName').setValue('上传限制');
    await wrapper.find('#paramValue').setValue('10');
    await wrapper.findAll('button').find((button) => button.text() === '创建参数')!.trigger('click');
    await flushPromises();
    await nextTick();
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.text()).toContain('参数编码已存在，请更换。');
    const summary = wrapper.find('[role="alert"].form-error-summary');
    expect(summary.exists()).toBe(true);
    expect(summary.text()).toContain('参数编码已存在，请更换。');
    expect(document.activeElement).toBe(summary.element);
    expect((wrapper.find('#paramCode').element as HTMLInputElement).value).toBe('sys.upload.limit');
    expect((wrapper.find('#paramName').element as HTMLInputElement).value).toBe('上传限制');
    expect((wrapper.find('#paramValue').element as HTMLTextAreaElement).value).toBe('10');
  });

  it('编辑抽屉编码只读并提示不可修改，状态只读并提示通过列表启停', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/params') {
        return response(envelope(0, 'success', { total: 1, list: [PARAM] }), 200);
      }
      if (config.url === '/v1/params/12') {
        return response(envelope(0, 'success', PARAM), 200);
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '编辑')!.trigger('click');
    await flushPromises();
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.text()).toContain('编辑参数「上传限制」');
    expect(dialog.text()).toContain('参数编码创建后不可修改');
    expect(dialog.text()).toContain('状态变更可在列表通过停用或启用操作完成');
    const codeInput = wrapper.find('#paramCode');
    expect((codeInput.element as HTMLInputElement).value).toBe('sys.upload.limit');
    expect(codeInput.attributes('disabled')).toBeDefined();
    expect(wrapper.find('#paramEnableStatus').exists()).toBe(false);
  });

  it('网络失败重试复用幂等键并在重放响应时提示重放文案', async () => {
    const keys: string[] = [];
    let postAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'post') {
        postAttempt += 1;
        keys.push(headerOf(config, 'Idempotency-Key') ?? '');
        if (postAttempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { paramId: '20', version: 0 }), 200, {
          'Idempotent-Replay': 'true',
        });
      }
      return response(envelope(0, 'success', { total: 0, list: [] }), 200);
    };
    const wrapper = await mountPage();
    await flushPromises();
    await wrapper.findAll('button').find((button) => button.text() === '新增参数')!.trigger('click');
    await flushPromises();
    await wrapper.find('#paramCode').setValue('sys.upload.limit');
    await wrapper.find('#paramName').setValue('上传限制');
    await wrapper.find('#paramValue').setValue('10');
    await wrapper.findAll('button').find((button) => button.text() === '创建参数')!.trigger('click');
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    expect(wrapper.findAll('button').some((button) => button.text() === '重试')).toBe(true);
    await wrapper.findAll('button').find((button) => button.text() === '重试')!.trigger('click');
    await flushPromises();
    expect(keys[0]).toBeTruthy();
    expect(keys[1]).toBe(keys[0]);
    expect(wrapper.text()).toContain('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
  });

  it('确认对话框默认聚焦取消、Esc 取消，放弃对话框默认聚焦继续编辑', async () => {
    const confirm = mount(ParamConfirmDialog, {
      props: { kind: 'deleteParam', targetName: '上传限制' },
      attachTo: document.body,
    });
    await flushPromises();
    expect(confirm.text()).toContain('删除参数「上传限制」？');
    expect(confirm.text()).toContain('删除参数');
    expect(document.activeElement?.textContent).toContain('取消');
    await confirm.find('.param-dialog-backdrop').trigger('keydown', { key: 'Escape' });
    expect(confirm.emitted('cancel')).toHaveLength(1);

    const discard = mount(ParamDiscardDialog, { attachTo: document.body });
    await flushPromises();
    expect(discard.text()).toContain('放弃未保存的修改？');
    expect(discard.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    expect(document.activeElement?.textContent).toContain('继续编辑');
    await discard.findAll('button').find((button) => button.text() === '放弃修改')!.trigger('click');
    expect(discard.emitted('discard')).toHaveLength(1);
  });
});
