import { mount, flushPromises, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import { createMemoryHistory, type Router } from 'vue-router';

import { apiClient, clearMemoryToken, getMemoryToken } from '@/api/http';
import { createAppRouter } from '@/router';
import { useAuthStore } from '@/stores/auth';
import LoginPage from '@/views/login/LoginPage.vue';

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-login' };
}

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function captchaData(captchaId: string) {
  return {
    captchaId,
    imageBase64: captchaId === 'cap-1' ? 'AAAA' : 'BBBB',
    expireSeconds: 300,
  };
}

interface LoginScenario {
  captchaResults?: Array<{ ok: boolean; captchaId?: string }>;
  loginResult: { status: number; code: number; message: string; data?: unknown };
}

interface MountedLogin {
  wrapper: VueWrapper;
  router: Router;
  store: ReturnType<typeof useAuthStore>;
  loginCalls: Array<Record<string, unknown>>;
  captchaCalls: () => number;
}

async function mountLogin(
  scenario: LoginScenario,
  options?: { attachTo?: HTMLElement },
): Promise<MountedLogin> {
  const pinia = createPinia();
  setActivePinia(pinia);
  const router = createAppRouter(createMemoryHistory());
  let captchaCallCount = 0;
  const loginCalls: Array<Record<string, unknown>> = [];
  apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
    if (config.url === '/v1/auth/captcha') {
      const index = captchaCallCount;
      captchaCallCount += 1;
      const defaultCaptchaId = `cap-${(index % 2) + 1}`;
      const result = scenario.captchaResults?.[index] ?? { ok: true, captchaId: defaultCaptchaId };
      if (!result.ok) {
        return response(envelope(100007, '系统繁忙，请稍后重试', null), 500);
      }
      return response(envelope(0, 'success', captchaData(result.captchaId ?? defaultCaptchaId)), 200);
    }
    if (config.url === '/v1/auth/login') {
      loginCalls.push(JSON.parse(String(config.data)) as Record<string, unknown>);
      const loginResult = scenario.loginResult;
      return response(
        envelope(loginResult.code, loginResult.message, loginResult.data ?? null),
        loginResult.status,
      );
    }
    throw new Error(`未预期的请求: ${config.url}`);
  };
  await router.push('/login');
  await router.isReady();
  const wrapper = mount(LoginPage, {
    global: { plugins: [pinia, router] },
    attachTo: options?.attachTo,
  });
  await flushPromises();
  return {
    wrapper,
    router,
    store: useAuthStore(),
    loginCalls,
    captchaCalls: () => captchaCallCount,
  };
}

async function fillForm(
  wrapper: VueWrapper,
  values: { account?: string; password?: string; captcha?: string; agreed?: boolean },
): Promise<void> {
  if (values.account !== undefined) await wrapper.find('#loginAccount').setValue(values.account);
  if (values.password !== undefined) await wrapper.find('#password').setValue(values.password);
  if (values.captcha !== undefined) await wrapper.find('#captchaCode').setValue(values.captcha);
  if (values.agreed !== undefined) await wrapper.find('#agreePrivacy').setValue(values.agreed);
}

describe('P01 登录页', () => {
  afterEach(() => {
    clearMemoryToken();
    apiClient.defaults.adapter = undefined;
  });

  it('进入页面展示准备状态并加载验证码图片', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const router = createAppRouter(createMemoryHistory());
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', captchaData('cap-1')), 200);
    await router.push('/login');
    await router.isReady();
    const wrapper = mount(LoginPage, { global: { plugins: [pinia, router] } });

    expect(wrapper.text()).toContain('正在准备登录环境…');
    await flushPromises();

    expect(wrapper.text()).toContain('使用你的账号访问 Riccon RBAC 管理端。');
    const image = wrapper.find('img[alt="图形验证码，点击刷新"]');
    expect(image.exists()).toBe(true);
    expect(image.attributes('src')).toBe('data:image/png;base64,AAAA');
  });

  it('点击图片与刷新按钮会获取新的 captchaId 并更新图片', async () => {
    const { wrapper } = await mountLogin({
      loginResult: { status: 200, code: 0, message: 'success', data: {} },
    });

    await wrapper.find('button[aria-label="图形验证码，点击刷新"]').trigger('click');
    await flushPromises();
    expect(wrapper.find('img[alt="图形验证码，点击刷新"]').attributes('src')).toBe(
      'data:image/png;base64,BBBB',
    );

    const refreshButtons = wrapper.findAll('button').filter((button) => button.text() === '刷新图形验证码');
    await refreshButtons[0].trigger('click');
    await flushPromises();
    expect(wrapper.find('img[alt="图形验证码，点击刷新"]').attributes('src')).toBe(
      'data:image/png;base64,AAAA',
    );
  });

  it('验证码加载失败时展示错误占位并支持重新加载', async () => {
    const { wrapper } = await mountLogin({
      captchaResults: [{ ok: false }, { ok: true, captchaId: 'cap-1' }],
      loginResult: { status: 200, code: 0, message: 'success', data: {} },
    });

    expect(wrapper.text()).toContain('图形验证码加载失败，请检查网络后重试。');
    const retryButton = wrapper.findAll('button').find((button) => button.text() === '重新加载验证码');
    expect(retryButton).toBeDefined();
    await retryButton?.trigger('click');
    await flushPromises();
    expect(wrapper.find('img[alt="图形验证码，点击刷新"]').exists()).toBe(true);
  });

  it('未勾选告知时登录按钮禁用并显示原因，提交空表单给出字段错误且不发请求', async () => {
    const { wrapper, loginCalls } = await mountLogin({
      loginResult: { status: 200, code: 0, message: 'success' },
    });
    const submitButton = wrapper.find('button[type="submit"]');
    expect(submitButton.attributes('disabled')).toBeDefined();
    expect(wrapper.text()).toContain('请先阅读并勾选同意《个人信息处理告知》。');

    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(loginCalls).toHaveLength(0);

    await fillForm(wrapper, { agreed: false, account: 'zhangsan', password: 'secret', captcha: 'AB12' });
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(loginCalls).toHaveLength(0);
    expect(wrapper.text()).toContain('请先阅读并勾选同意《个人信息处理告知》。');

    await fillForm(wrapper, { agreed: true, account: '', password: '', captcha: '' });
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('请输入登录账号。');
    expect(wrapper.text()).toContain('请输入密码。');
    expect(wrapper.text()).toContain('请输入图形验证码。');
    expect(loginCalls).toHaveLength(0);
  });

  it('登录成功保存内存令牌并跳转到首页', async () => {
    const scenario: LoginScenario = {
      loginResult: {
        status: 200,
        code: 0,
        message: 'success',
        data: {
          token: 'token-success',
          expiresAt: '2027-01-01T18:00:00+08:00',
          passwordChangeRequired: false,
          passwordExpired: false,
          user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
        },
      },
    };
    const { wrapper, router, store, loginCalls } = await mountLogin(scenario);
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'secret-value', captcha: 'AB12' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(loginCalls).toEqual([
      { loginAccount: 'zhangsan', password: 'secret-value', captchaId: 'cap-1', captchaCode: 'AB12' },
    ]);
    expect(store.isAuthenticated).toBe(true);
    expect(getMemoryToken()).toBe('token-success');
    expect(localStorage.length).toBe(0);
    const storedValues = Array.from({ length: sessionStorage.length }, (_, index) =>
      sessionStorage.getItem(sessionStorage.key(index) ?? ''),
    );
    expect(storedValues.some((value) => value?.includes('token-success'))).toBe(false);
    expect(router.currentRoute.value.path).toBe('/');
  });

  it('登录成功后按 redirect 查询参数返回原地址', async () => {
    const scenario: LoginScenario = {
      loginResult: {
        status: 200,
        code: 0,
        message: 'success',
        data: {
          token: 'token-redirect',
          expiresAt: '2027-01-01T18:00:00+08:00',
          passwordChangeRequired: false,
          passwordExpired: false,
          user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
        },
      },
    };
    const { wrapper, router } = await mountLogin(scenario);
    await router.push('/login?redirect=%2F%3Ftab%3Droles');
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'secret-value', captcha: 'AB12' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(router.currentRoute.value.fullPath).toBe('/?tab=roles');
  });

  it('110002 提示账号或密码错误并清空密码与验证码后刷新验证码', async () => {
    const { wrapper, loginCalls, captchaCalls } = await mountLogin({
      loginResult: { status: 401, code: 110002, message: '账号或密码错误' },
    });
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'wrong-secret', captcha: 'ZZ99' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(loginCalls).toHaveLength(1);
    expect(wrapper.text()).toContain('账号或密码错误，请重新输入。');
    expect((wrapper.find('#loginAccount').element as HTMLInputElement).value).toBe('zhangsan');
    expect((wrapper.find('#password').element as HTMLInputElement).value).toBe('');
    expect((wrapper.find('#captchaCode').element as HTMLInputElement).value).toBe('');
    expect(captchaCalls()).toBe(2);
    expect(wrapper.find('img[alt="图形验证码，点击刷新"]').attributes('src')).toBe(
      'data:image/png;base64,BBBB',
    );
  });

  it('110001 保留账号密码并清空验证码刷新验证码', async () => {
    const { wrapper, captchaCalls } = await mountLogin({
      loginResult: { status: 400, code: 110001, message: '验证码无效或已过期' },
    });
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'secret-value', captcha: 'ZZ99' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.text()).toContain('验证码无效或已过期，请重新输入并刷新验证码。');
    expect((wrapper.find('#loginAccount').element as HTMLInputElement).value).toBe('zhangsan');
    expect((wrapper.find('#password').element as HTMLInputElement).value).toBe('secret-value');
    expect((wrapper.find('#captchaCode').element as HTMLInputElement).value).toBe('');
    expect(captchaCalls()).toBe(2);
  });

  it('110004 显示服务端剩余分钟数并刷新验证码', async () => {
    const { wrapper, captchaCalls } = await mountLogin({
      loginResult: { status: 401, code: 110004, message: '账号已锁定，剩余 12 分钟' },
    });
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'secret-value', captcha: 'AB12' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.text()).toContain('账号已锁定，剩余 12 分钟，请稍后再试。');
    expect(captchaCalls()).toBe(2);
  });

  it('110005 保留账号密码验证码输入与当前 captchaId 且不刷新验证码', async () => {
    const { wrapper, captchaCalls } = await mountLogin({
      loginResult: { status: 429, code: 110005, message: '请求过于频繁，请稍后重试' },
    });
    await fillForm(wrapper, { agreed: true, account: 'zhangsan', password: 'secret-value', captcha: 'AB12' });

    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.text()).toContain('请求过于频繁，请稍后重试。');
    expect((wrapper.find('#loginAccount').element as HTMLInputElement).value).toBe('zhangsan');
    expect((wrapper.find('#password').element as HTMLInputElement).value).toBe('secret-value');
    expect((wrapper.find('#captchaCode').element as HTMLInputElement).value).toBe('AB12');
    expect(captchaCalls()).toBe(1);
    expect(wrapper.find('img[alt="图形验证码，点击刷新"]').attributes('src')).toBe(
      'data:image/png;base64,AAAA',
    );
  });

  it('显示密码切换按钮更新输入类型与 aria-pressed', async () => {
    const { wrapper } = await mountLogin({
      loginResult: { status: 200, code: 0, message: 'success', data: {} },
    });
    expect(wrapper.find('#password').attributes('type')).toBe('password');
    const toggle = wrapper.findAll('button').find((button) => button.text() === '显示密码');
    expect(toggle).toBeDefined();

    await toggle?.trigger('click');
    expect(wrapper.find('#password').attributes('type')).toBe('text');
    expect(wrapper.find('button[aria-pressed="true"]').text()).toBe('隐藏密码');

    await wrapper.find('button[aria-pressed="true"]').trigger('click');
    expect(wrapper.find('#password').attributes('type')).toBe('password');
  });

  it('个人信息处理告知弹窗展示五条摘要并可关闭', async () => {
    const { wrapper } = await mountLogin({
      loginResult: { status: 200, code: 0, message: 'success', data: {} },
    });
    const privacyTrigger = wrapper.findAll('button').find((button) => button.text() === '《个人信息处理告知》');
    expect(privacyTrigger).toBeDefined();

    await privacyTrigger?.trigger('click');
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('个人信息处理告知（摘要）');
    expect(dialog.text()).toContain('完整告知以企业正式发布的文本为准。');
    expect(dialog.findAll('ol li')).toHaveLength(5);

    const closeButton = wrapper.find('button[aria-label="关闭对话框"]');
    await closeButton.trigger('click');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
  });

  it('准备态与加载完成态均只有一个 h1，且标题层级顺序正确', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const router = createAppRouter(createMemoryHistory());
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', captchaData('cap-1')), 200);
    await router.push('/login');
    await router.isReady();
    const wrapper = mount(LoginPage, { global: { plugins: [pinia, router] } });

    expect(wrapper.findAll('h1')).toHaveLength(1);
    expect(wrapper.find('h1').text()).toBe('登录');
    await flushPromises();
    expect(wrapper.findAll('h1')).toHaveLength(1);
    expect(wrapper.find('h1').text()).toBe('登录');
    expect(wrapper.findAll('h2')).toHaveLength(0);
    expect(wrapper.find('.brand-title').element.tagName).toBe('P');

    const privacyTrigger = wrapper.findAll('button').find((button) => button.text() === '《个人信息处理告知》');
    await privacyTrigger?.trigger('click');
    const headings = wrapper.findAll('h1, h2').map((heading) => heading.element.tagName);
    expect(headings).toEqual(['H1', 'H2']);
  });

  it('必填控件具备 required 与 aria-required 且有可访问标签', async () => {
    const { wrapper } = await mountLogin({
      loginResult: { status: 200, code: 0, message: 'success', data: {} },
    });

    for (const selector of ['#loginAccount', '#password', '#captchaCode', '#agreePrivacy']) {
      const control = wrapper.find(selector);
      expect(control.exists(), selector).toBe(true);
      expect(control.attributes('required'), selector).toBeDefined();
      expect(control.attributes('aria-required'), selector).toBe('true');
    }
    expect(wrapper.find('label[for="loginAccount"]').exists()).toBe(true);
    expect(wrapper.find('label[for="password"]').exists()).toBe(true);
    expect(wrapper.find('label[for="captchaCode"]').exists()).toBe(true);
    expect(wrapper.find('label[for="agreePrivacy"]').exists()).toBe(true);
    const image = wrapper.find('img[alt="图形验证码，点击刷新"]');
    expect(image.attributes('alt')).toBe('图形验证码，点击刷新');

    const privacyTrigger = wrapper.findAll('button').find((button) => button.text() === '《个人信息处理告知》');
    await privacyTrigger?.trigger('click');
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.attributes('aria-modal')).toBe('true');
    expect(dialog.attributes('aria-labelledby')).toBe('privacy-title');
    expect(wrapper.find('#privacy-title').text()).toBe('个人信息处理告知（摘要）');
  });

  it('告知弹窗具备焦点陷阱、背景 inert/aria-hidden 与关闭后焦点恢复', async () => {
    const { wrapper } = await mountLogin(
      {
        loginResult: { status: 200, code: 0, message: 'success', data: {} },
      },
      { attachTo: document.body },
    );
    const privacyTrigger = wrapper
      .findAll('button')
      .find((button) => button.text() === '《个人信息处理告知》');
    expect(privacyTrigger).toBeDefined();
    const triggerElement = privacyTrigger!.element as HTMLElement;
    triggerElement.focus();
    expect(document.activeElement).toBe(triggerElement);
    const background = wrapper.find('.login-background');
    expect(background.attributes('inert')).toBeUndefined();
    expect(background.attributes('aria-hidden')).toBeUndefined();

    await privacyTrigger!.trigger('click');
    expect(background.attributes('inert')).toBeDefined();
    expect(background.attributes('aria-hidden')).toBe('true');
    const dialog = wrapper.find('[role="dialog"]');
    const closeButton = dialog.find('button[aria-label="关闭对话框"]');
    const confirmButton = dialog.findAll('button').find((button) => button.text() === '我已了解');
    expect(document.activeElement).toBe(closeButton.element);

    (confirmButton!.element as HTMLElement).focus();
    await dialog.trigger('keydown', { key: 'Tab' });
    expect(document.activeElement).toBe(closeButton.element);

    await dialog.trigger('keydown', { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(confirmButton!.element);

    await dialog.trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(background.attributes('inert')).toBeUndefined();
    expect(background.attributes('aria-hidden')).toBeUndefined();
    expect(document.activeElement).toBe(triggerElement);
    wrapper.unmount();
  });
});
