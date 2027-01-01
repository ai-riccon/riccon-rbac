import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { defineComponent, h } from 'vue';
import { createMemoryHistory, createRouter, RouterView } from 'vue-router';

import { apiClient, clearMemoryToken, getMemoryToken } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import SecurityPolicyPage from '@/views/security-policy/SecurityPolicyPage.vue';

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
  return { code, message, data, traceId: 'trace-p08-page' };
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

const POLICY_V0 = {
  passwordMinLength: 8,
  passwordMaxLength: 20,
  passwordRequiredCategories: 3,
  passwordExpireDays: 90,
  sessionIdleMinutes: 30,
  sessionAbsoluteHours: 8,
  captchaExpireMinutes: 5,
  loginFailThreshold: 5,
  loginLockMinutes: 15,
  version: 0,
};

function policyEnvelope(policy = POLICY_V0, status = 200): AxiosResponse {
  return response(envelope(0, 'success', policy), status);
}

const mountedWrappers: VueWrapper[] = [];

function track(wrapper: VueWrapper): VueWrapper {
  mountedWrappers.push(wrapper);
  return wrapper;
}

function unmountTracked(wrapper: VueWrapper): void {
  const index = mountedWrappers.indexOf(wrapper);
  if (index >= 0) {
    mountedWrappers.splice(index, 1);
  }
  wrapper.unmount();
}

describe('P08 安全策略页面', () => {
  afterEach(() => {
    while (mountedWrappers.length > 0) {
      mountedWrappers.pop()?.unmount();
    }
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
    clearMemoryToken();
  });

  it('加载后展示页头、文案、策略版本、信息条、三组 9 项字段及保存按钮', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => policyEnvelope();

    const wrapper = await mountPage({ canUpdate: true });

    expect(wrapper.findAll('h1')).toHaveLength(1);
    expect(wrapper.find('h1').text()).toBe('安全策略');
    expect(wrapper.text()).toContain(
      '配置密码复杂度、密码有效期、登录会话、验证码与登录保护参数；保存后立即对新登录、新改密与新设置密码生效并记录审计。',
    );
    expect(wrapper.text()).toContain('策略版本 v0');
    expect(wrapper.text()).toContain('修改保存后立即生效，并记录变更前后值审计。');
    expect(wrapper.findAll('h2').map((item) => item.text())).toEqual([
      '密码策略',
      '会话与验证码',
      '登录保护',
    ]);
    for (const label of [
      '密码最小长度',
      '密码最大长度',
      '必需字符类别数',
      '密码有效期',
      '会话空闲有效期',
      '会话绝对有效期',
      '图形验证码有效期',
      '连续登录失败阈值',
      '登录锁定时长',
    ]) {
      expect(wrapper.text()).toContain(label);
    }
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '8');
    expect(wrapper.find('#loginLockMinutes').element).toHaveProperty('value', '15');
    expect(wrapper.text()).not.toContain('有未保存的修改');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    expect(saveButton).toBeDefined();
  });

  it('无修改权限时显示只读提示条、隐藏保存按钮且字段 readonly 可复制', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => policyEnvelope();

    const wrapper = await mountPage({ canUpdate: false });

    expect(wrapper.text()).toContain(
      '只读模式：当前账号仅有查看权限（sys:security-policy:view），修改入口已隐藏，表单字段为只读。',
    );
    expect(wrapper.text()).toContain('策略版本 v0');
    expect(wrapper.findAll('button').filter((button) => button.text() === '保存策略')).toHaveLength(0);
    const input = wrapper.find('#passwordMinLength');
    expect(input.attributes('readonly')).toBeDefined();
    expect(input.attributes('disabled')).toBeUndefined();
    expect(input.element).toHaveProperty('value', '8');
  });

  it('加载中展示 3 张分组卡片骨架与无障碍文本「正在加载安全策略…」', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    let resolveRequest: () => void = () => undefined;
    apiClient.defaults.adapter = () =>
      new Promise((resolve) => {
        resolveRequest = () => resolve(policyEnvelope());
      });

    const wrapper = mount(SecurityPolicyPage, {
      props: { canUpdate: true },
      global: { plugins: [pinia] },
    });
    await wrapper.vm.$nextTick();

    const loading = wrapper.find('[aria-label="正在加载安全策略…"]');
    expect(loading.exists()).toBe(true);
    expect(loading.findAll('.policy-skeleton-card')).toHaveLength(3);
    expect(loading.text()).toContain('正在加载安全策略…');

    resolveRequest();
    await flushPromises();
    expect(wrapper.find('#passwordMinLength').exists()).toBe(true);
  });

  it('加载失败展示整页错误卡、重试与返回，无权限展示 403 状态与操作', async () => {
    setActivePinia(createPinia());
    let attempts = 0;
    apiClient.defaults.adapter = async () => {
      attempts += 1;
      if (attempts === 1) {
        return response(envelope(100007, '系统繁忙，请稍后重试', null), 500);
      }
      return policyEnvelope();
    };

    const wrapper = await mountPage({ canUpdate: true });
    expect(wrapper.text()).toContain('安全策略加载失败。请稍后重试，或联系管理员检查服务状态。');
    const retryButton = wrapper.findAll('button').find((button) => button.text() === '重试');
    expect(retryButton).toBeDefined();
    await retryButton!.trigger('click');
    await flushPromises();
    expect(wrapper.find('#passwordMinLength').exists()).toBe(true);

    apiClient.defaults.adapter = async () => response(envelope(100003, '无操作权限', null), 403);
    const forbidden = await mountPage({ canUpdate: true });
    expect(forbidden.text()).toContain(
      '无权限访问。当前账号缺少安全策略查看权限（sys:security-policy:view）。',
    );
    expect(forbidden.findAll('button').map((button) => button.text())).toEqual(
      expect.arrayContaining(['返回上一个可用页面', '退出登录']),
    );
    const backButton = forbidden.findAll('button').find((button) => button.text() === '返回上一个可用页面');
    const logoutButton = forbidden.findAll('button').find((button) => button.text() === '退出登录');
    await backButton!.trigger('click');
    await logoutButton!.trigger('click');
    expect(forbidden.emitted('back')).toHaveLength(1);
    expect(forbidden.emitted('logout')).toHaveLength(1);
  });

  it('失焦校验展示字段内联错误并用 aria-describedby/aria-errormessage 关联输入框', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => policyEnvelope();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true });

    await wrapper.find('#passwordMinLength').setValue('abc');
    await wrapper.find('#passwordMinLength').trigger('blur');

    const input = wrapper.find('#passwordMinLength');
    expect(input.attributes('aria-invalid')).toBe('true');
    expect(input.attributes('aria-describedby')).toBe('passwordMinLength-error');
    expect(input.attributes('aria-errormessage')).toBe('passwordMinLength-error');
    expect(wrapper.find('#passwordMinLength-error').attributes('role')).toBe('alert');
    expect(wrapper.find('#passwordMinLength-error').text()).toBe(
      '密码最小长度必须为整数，请输入范围内的整数。',
    );
    expect(calls.filter((call) => call.method === 'put')).toHaveLength(0);
  });

  it('提交全量校验失败聚焦错误摘要并保留输入，最小长度大于最大长度显示联动错误', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true, attachTo: document.body });
    await wrapper.find('#passwordMinLength').setValue('10');
    await wrapper.find('#passwordMaxLength').setValue('8');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');

    await saveButton!.trigger('click');
    await flushPromises();

    const summary = wrapper.find('#securityPolicyErrorSummary');
    expect(summary.exists()).toBe(true);
    expect(summary.attributes('role')).toBe('alert');
    expect(summary.text()).toContain('安全策略参数不合法，请修正以下 1 项');
    expect(summary.text()).toContain('密码最小长度不能大于密码最大长度，请调整后重试。');
    expect(document.activeElement).toBe(summary.element);
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '10');
    expect(wrapper.find('#passwordMaxLength').element).toHaveProperty('value', '8');
    expect(calls.filter((call) => call.method === 'put')).toHaveLength(0);
  });

  it('保存成功提交全量 9 项与 version，携带幂等键并显示 4 秒成功轻提示与更新版本', async () => {
    setActivePinia(createPinia());
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method === 'put') {
        const payload = JSON.parse(String(config.data)) as Record<string, number>;
        return response(envelope(0, 'success', { ...POLICY_V0, ...payload, version: 1 }), 200);
      }
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true });
    await wrapper.find('#passwordMinLength').setValue('10');
    expect(wrapper.text()).toContain('有未保存的修改');

    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    const putCall = calls.find((call) => call.method === 'put');
    expect(putCall).toBeDefined();
    expect(headerOf(putCall!, 'Idempotency-Key')).toBeTruthy();
    expect(JSON.parse(String(putCall!.data))).toEqual({
      passwordMinLength: 10,
      passwordMaxLength: 20,
      passwordRequiredCategories: 3,
      passwordExpireDays: 90,
      sessionIdleMinutes: 30,
      sessionAbsoluteHours: 8,
      captchaExpireMinutes: 5,
      loginFailThreshold: 5,
      loginLockMinutes: 15,
      version: 0,
    });
    const status = wrapper.find('[role="status"]');
    expect(status.text()).toBe('安全策略已保存，新策略已立即生效，变更已记录审计。');
    expect(wrapper.text()).toContain('策略版本 v1');
    expect(wrapper.text()).not.toContain('有未保存的修改');
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '10');
  });

  it('重放响应展示幂等重放提示且不重复宣称新操作生效', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        return response(envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 10, version: 1 }), 200, {
          'Idempotent-Replay': 'true',
        });
      }
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true });
    await wrapper.find('#passwordMinLength').setValue('10');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    expect(wrapper.find('[role="status"]').text()).toBe('该请求已处理（重放响应），未重复执行操作。');
    expect(wrapper.text()).toContain('策略版本 v1');
  });

  it('110013 服务端校验失败展示具体非法参数并落到对应字段，保留输入', async () => {
    setActivePinia(createPinia());
    const serverMessage = '安全策略参数不合法：passwordExpireDays 须在 1 至 365 范围内';
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        return response(envelope(110013, serverMessage, null), 400);
      }
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true });
    await wrapper.find('#passwordMinLength').setValue('10');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain(serverMessage);
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '10');
    const input = wrapper.find('#passwordExpireDays');
    expect(input.attributes('aria-invalid')).toBe('true');
    expect(wrapper.find('#passwordExpireDays-error').text()).toBe(serverMessage);
    expect(wrapper.text()).not.toContain('安全策略已保存，新策略已立即生效，变更已记录审计。');
  });

  it('100005 版本冲突展示冲突文案与刷新数据按钮，保留输入并刷新后回填最新值', async () => {
    setActivePinia(createPinia());
    let getCount = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        return response(envelope(100005, '资源状态冲突', null), 409);
      }
      getCount += 1;
      if (getCount === 1) {
        return policyEnvelope();
      }
      return policyEnvelope({ ...POLICY_V0, passwordMinLength: 12, version: 2 });
    };
    const wrapper = await mountPage({ canUpdate: true });
    await wrapper.find('#passwordMinLength').setValue('10');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '10');
    const refreshButton = wrapper.findAll('button').find((button) => button.text() === '刷新数据');
    expect(refreshButton).toBeDefined();
    await refreshButton!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('策略版本 v2');
    expect(wrapper.find('#passwordMinLength').element).toHaveProperty('value', '12');
  });

  it('网络异常显示统一网络提示与重试按钮，主保存按钮复键重试并成功', async () => {
    setActivePinia(createPinia());
    const putKeys: string[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        putKeys.push(headerOf(config, 'Idempotency-Key') ?? '');
        if (putKeys.length === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { ...POLICY_V0, passwordMinLength: 10, version: 1 }), 200);
      }
      return policyEnvelope();
    };
    const wrapper = await mountPage({ canUpdate: true });
    await wrapper.find('#passwordMinLength').setValue('10');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    expect(wrapper.text()).toContain('保存失败；你的输入已保留，请按提示修正后重试。');
    expect(wrapper.findAll('button').find((button) => button.text() === '重试')).toBeDefined();
    const mainSaveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await mainSaveButton!.trigger('click');
    await flushPromises();
    expect(putKeys).toHaveLength(2);
    expect(putKeys[1]).toBe(putKeys[0]);
    expect(wrapper.find('[role="status"]').text()).toBe(
      '安全策略已保存，新策略已立即生效，变更已记录审计。',
    );
  });

  it('保存返回 100002 时清理 authStore 与内存令牌并跳转登录页保留当前地址', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const authStore = useAuthStore();
    authStore.signIn({
      token: 'memory-token-p08',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'a***n', realName: '管*', deptId: '1' },
    });
    const RouterHost = defineComponent({
      name: 'RouterHost',
      render: () => h(RouterView),
    });
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        {
          path: '/security-policy',
          name: 'Policy',
          component: SecurityPolicyPage,
          props: { canUpdate: true },
        },
        {
          path: '/login',
          name: 'Login',
          component: defineComponent({ render: () => h('div', 'login') }),
        },
      ],
    });
    await router.push('/security-policy');
    await router.isReady();
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method === 'put') {
        return response(envelope(100002, '未认证或凭证已过期', null), 401);
      }
      return policyEnvelope();
    };
    const wrapper = track(
      mount(RouterHost, {
        global: { plugins: [pinia, router] },
        attachTo: document.body,
      }),
    );
    await flushPromises();
    await wrapper.find('#passwordMinLength').setValue('10');
    const saveButton = wrapper.findAll('button').find((button) => button.text() === '保存策略');
    await saveButton!.trigger('click');
    await flushPromises();

    expect(authStore.isAuthenticated).toBe(false);
    expect(getMemoryToken()).toBeNull();
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe('/security-policy');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
  });

  it('有未保存修改时路由离开弹出确认框：默认焦点继续编辑、Escape 取消、确认放弃后离开', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    apiClient.defaults.adapter = async () => policyEnvelope();
    const RouterHost = defineComponent({
      name: 'RouterHost',
      render: () => h(RouterView),
    });
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        {
          path: '/security-policy',
          name: 'Policy',
          component: SecurityPolicyPage,
          props: { canUpdate: true },
        },
        {
          path: '/other',
          name: 'Other',
          component: defineComponent({ render: () => h('div', 'other') }),
        },
      ],
    });
    await router.push('/security-policy');
    await router.isReady();
    const wrapper = track(
      mount(RouterHost, {
        global: { plugins: [pinia, router] },
        attachTo: document.body,
      }),
    );
    await flushPromises();
    await wrapper.find('#passwordMinLength').setValue('10');

    await router.push('/other');
    await flushPromises();

    expect(router.currentRoute.value.path).toBe('/security-policy');
    let dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('放弃未保存的修改？');
    expect(dialog.text()).toContain('安全策略有尚未保存的修改，离开后修改将丢失。');
    expect(document.activeElement?.textContent).toContain('继续编辑');

    await dialog.trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(router.currentRoute.value.path).toBe('/security-policy');

    await router.push('/other');
    await flushPromises();
    dialog = wrapper.find('[role="dialog"]');
    const discardButton = dialog.findAll('button').find((button) => button.text() === '放弃修改');
    await discardButton!.trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/other');
  });

  it('有未保存修改时 beforeunload 阻止离开，离开页面后清理监听', async () => {
    setActivePinia(createPinia());
    apiClient.defaults.adapter = async () => policyEnvelope();
    const wrapper = await mountPage({ canUpdate: true, trackWrapper: true });
    await wrapper.find('#passwordMinLength').setValue('10');

    const event = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(event);
    expect(event.defaultPrevented).toBe(true);

    unmountTracked(wrapper);
    const afterUnmount = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(afterUnmount);
    expect(afterUnmount.defaultPrevented).toBe(false);
  });
});

async function mountPage(
  options: { canUpdate?: boolean; attachTo?: HTMLElement; trackWrapper?: boolean } = {},
): Promise<VueWrapper> {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(SecurityPolicyPage, {
    props: options.canUpdate === undefined ? {} : { canUpdate: options.canUpdate },
    global: { plugins: [pinia] },
    attachTo: options.attachTo,
  });
  await flushPromises();
  return options.trackWrapper === false ? wrapper : track(wrapper);
}
