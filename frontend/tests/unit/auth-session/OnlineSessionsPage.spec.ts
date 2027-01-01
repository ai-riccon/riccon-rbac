import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import OnlineSessionsPage from '@/views/sessions/OnlineSessionsPage.vue';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-p07' };
}

const SAMPLE_LIST = [
  {
    userId: '10',
    loginAccount: 'z***n',
    loginTime: '2027-01-01T10:00:00+08:00',
    lastActiveTime: '2027-01-01T10:05:00+08:00',
    sourceIp: '10.0.0.1',
  },
  {
    userId: '11',
    loginAccount: 'l***i',
    loginTime: '2027-01-01T09:00:00+08:00',
    lastActiveTime: '2027-01-01T09:30:00+08:00',
    sourceIp: '10.0.0.2',
  },
];

function envelopeForList(): AxiosResponse {
  return response(envelope(0, 'success', { total: SAMPLE_LIST.length, list: SAMPLE_LIST }), 200);
}

describe('P07 在线会话页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('加载后展示页头、排序说明、脱敏列表字段与强制下线入口', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => envelopeForList();

    const wrapper = await mountPage({ canForceLogout: true });

    expect(wrapper.find('h1').text()).toBe('在线会话');
    expect(wrapper.text()).toContain('查看当前在线会话；强制下线将使用户全部在线会话立即失效。');
    expect(wrapper.text()).toContain('排序：登录时间倒序，其次用户标识升序');
    expect(wrapper.text()).toContain('在线用户');
    expect(wrapper.text()).toContain('登录时间');
    expect(wrapper.text()).toContain('最后活动时间');
    expect(wrapper.text()).toContain('来源地址');
    expect(wrapper.text()).toContain('z***n');
    expect(wrapper.text()).toContain('2027-01-01 10:00:00');
    expect(wrapper.text()).toContain('2027-01-01 10:05:00');
    expect(wrapper.text()).toContain('10.0.0.1');
    expect(wrapper.text()).toContain('共 2 条');
    const rowButtons = wrapper.findAll('tbody button').filter((button) => button.text() === '强制下线');
    expect(rowButtons).toHaveLength(2);
  });

  it('无强制下线权限时展示只读提示并隐藏强制下线入口', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => envelopeForList();

    const wrapper = await mountPage({ canForceLogout: false });

    expect(wrapper.text()).toContain('只读模式：仅可查看在线会话；强制下线入口已隐藏。');
    expect(wrapper.findAll('tbody button').filter((button) => button.text() === '强制下线')).toHaveLength(0);
  });

  it('筛选查询显示 chips，支持单个移除与清除全部筛选', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return envelopeForList();
    };
    const wrapper = await mountPage({ canForceLogout: true });
    await wrapper.find('#sessionLoginAccount').setValue(' zhang ');
    await wrapper.find('#sessionSourceIp').setValue('10.0.0.1');
    await clickButton(wrapper, '查询');

    expect(calls.at(-1)?.params).toEqual({
      loginAccount: 'zhang',
      sourceIp: '10.0.0.1',
      pageNum: 1,
      pageSize: 20,
    });
    expect(wrapper.text()).toContain('登录账号：zhang');
    expect(wrapper.text()).toContain('来源地址：10.0.0.1');

    await wrapper.find('button[aria-label="移除登录账号筛选"]').trigger('click');
    await flushPromises();
    expect(calls.at(-1)?.params).toEqual({ sourceIp: '10.0.0.1', pageNum: 1, pageSize: 20 });
    expect(wrapper.text()).not.toContain('登录账号：zhang');

    await clickButton(wrapper, '清除全部筛选');
    expect(calls.at(-1)?.params).toEqual({ pageNum: 1, pageSize: 20 });
  });

  it('加载失败按 100007 显示认证依赖不可用文案并可重试，无权限显示 403 文案', async () => {
    setActivePinia(createPinia());
    let attempt = 0;
    apiClient.defaults.adapter = async () => {
      attempt += 1;
      if (attempt === 1) {
        return response(envelope(100007, '系统繁忙，请稍后重试', null), 500);
      }
      return envelopeForList();
    };
    const wrapper = await mountPage({ canForceLogout: true });
    expect(wrapper.text()).toContain('在线会话加载失败：认证依赖暂时不可用，请稍后重试。');

    await clickButton(wrapper, '重试');
    expect(wrapper.text()).toContain('z***n');

    apiClient.defaults.adapter = async () =>
      response(envelope(100003, '无操作权限', null), 403);
    const forbiddenWrapper = await mountPage({ canForceLogout: true });
    expect(forbiddenWrapper.text()).toContain('无权限访问。');
    expect(forbiddenWrapper.text()).toContain('sys:session:list');
    expect(forbiddenWrapper.text()).not.toContain('z***n');

    apiClient.defaults.adapter = async () =>
      response(envelope(100001, '请求参数不合法', null), 400);
    const offsetWrapper = await mountPage({ canForceLogout: true });
    expect(offsetWrapper.text()).toContain('分页偏移量超出上限，请缩小筛选范围或减少每页条数。');
  });

  it('加载态展示 5 行表格骨架与无障碍文本', async () => {
    setActivePinia(createPinia());
    let resolveRequest: () => void = () => undefined;
    apiClient.defaults.adapter = () =>
      new Promise((resolve) => {
        resolveRequest = () => resolve(envelopeForList());
      });
    const pinia = createPinia();
    setActivePinia(pinia);
    const wrapper = mount(OnlineSessionsPage, {
      props: { canForceLogout: true },
      global: { plugins: [pinia] },
    });
    await wrapper.vm.$nextTick();

    expect(wrapper.find('[aria-label="正在加载在线会话…"]').exists()).toBe(true);
    expect(wrapper.findAll('.skeleton-row')).toHaveLength(5);
    resolveRequest();
    await flushPromises();
    expect(wrapper.text()).toContain('z***n');
  });

  it('筛选超长时展示字段错误摘要并通过 aria-describedby 关联输入框', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return envelopeForList();
    };
    const wrapper = await mountPage({ canForceLogout: true });
    const initialCalls = calls.length;
    await wrapper.find('#sessionLoginAccount').setValue('x'.repeat(65));
    await clickButton(wrapper, '查询');

    expect(wrapper.find('[role="alert"]').text()).toContain('请修正以下问题后再查询');
    const input = wrapper.find('#sessionLoginAccount');
    expect(input.attributes('aria-invalid')).toBe('true');
    expect(input.attributes('aria-describedby')).toBe('sessionLoginAccount-error');
    expect(wrapper.find('#sessionLoginAccount-error').text()).toContain('64');
    expect(calls).toHaveLength(initialCalls);
  });

  it('无在线会话时显示空状态文案与刷新按钮', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { total: 0, list: [] }), 200);

    const wrapper = await mountPage({ canForceLogout: true });

    expect(wrapper.text()).toContain('当前没有在线会话');
    expect(wrapper.text()).toContain('用户登录后会显示在这里；会话到期或被强制下线后会自动移除。');
    expect(wrapper.findAll('button').filter((button) => button.text() === '刷新列表').length).toBeGreaterThan(0);
  });

  it('强制下线确认框默认焦点取消、Esc 取消并恢复焦点，确认后携带幂等键并显示成功反馈', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/auth/force-offline') {
        return response(envelope(0, 'success', { userId: '10', invalidatedSessionCount: 2 }), 200);
      }
      return envelopeForList();
    };
    const wrapper = await mountPage({ canForceLogout: true, attachTo: document.body });
    const firstAction = wrapper.findAll('tbody button').find((button) => button.text() === '强制下线');
    expect(firstAction).toBeDefined();
    await firstAction!.trigger('click');
    await flushPromises();

    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('强制下线用户「z***n」？');
    expect(dialog.text()).toContain(
      '该用户全部在线会话将立即失效，后续访问需重新登录；操作将同时写入登录日志与操作审计，且不可撤销。',
    );
    const cancelButton = dialog.findAll('button').find((button) => button.text() === '取消');
    expect(cancelButton).toBeDefined();
    expect(document.activeElement?.textContent).toContain('取消');

    await dialog.trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(calls.filter((call) => call.url === '/v1/auth/force-offline')).toHaveLength(0);

    await firstAction!.trigger('click');
    await flushPromises();
    const confirmButton = wrapper
      .find('[role="dialog"]')
      .findAll('button')
      .find((button) => button.text() === '强制下线');
    expect(confirmButton).toBeDefined();
    await confirmButton!.trigger('click');
    await flushPromises();

    const forceCalls = calls.filter((call) => call.url === '/v1/auth/force-offline');
    expect(forceCalls).toHaveLength(1);
    expect(JSON.parse(String(forceCalls[0].data))).toEqual({ userId: '10' });
    const headers = forceCalls[0].headers as Record<string, string>;
    expect(headers['Idempotency-Key']).toBeTruthy();
    expect(wrapper.text()).toContain(
      '已强制下线「z***n」，共失效 2 个会话；已写入登录日志与操作审计。',
    );
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    wrapper.unmount();
  });

  it('强制下线返回 100004 时提示目标已不在线并刷新列表', async () => {
    setActivePinia(createPinia());
    let listCalls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/auth/force-offline') {
        return response(envelope(100004, '资源不存在', null), 404);
      }
      listCalls += 1;
      return envelopeForList();
    };
    const wrapper = await mountPage({ canForceLogout: true });
    const firstAction = wrapper.findAll('tbody button').find((button) => button.text() === '强制下线');
    await firstAction!.trigger('click');
    await flushPromises();
    const confirmButton = wrapper
      .find('[role="dialog"]')
      .findAll('button')
      .find((button) => button.text() === '强制下线');
    await confirmButton!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('该用户已不在线，列表已刷新。');
    expect(listCalls).toBeGreaterThanOrEqual(2);
  });
});

async function mountPage(options: { canForceLogout: boolean; attachTo?: HTMLElement }): Promise<VueWrapper> {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(OnlineSessionsPage, {
    props: { canForceLogout: options.canForceLogout },
    global: { plugins: [pinia] },
    attachTo: options.attachTo,
  });
  await flushPromises();
  return wrapper;
}

async function clickButton(wrapper: VueWrapper, text: string): Promise<void> {
  const button = wrapper.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮: ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}
