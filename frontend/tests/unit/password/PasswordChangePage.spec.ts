import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { defineComponent, h } from 'vue';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';
import {
  createMemoryHistory,
  createRouter,
  RouterView,
  type RouteRecordRaw,
  type Router,
} from 'vue-router';

import { apiClient, clearMemoryToken, getMemoryToken } from '@/api/http';
import { installPasswordChangeGuard, passwordRoutes } from '@/router/modules/password';
import { useAuthStore } from '@/stores/auth';
import PasswordChangePage from '@/views/password/PasswordChangePage.vue';

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-page' };
}

function response(
  data: unknown,
  status: number,
  headers: Record<string, string> = {},
): AxiosResponse {
  return { data, status, statusText: '', headers, config: {} as AxiosResponse['config'] };
}

function headerValue(config: AxiosRequestConfig, name: string): string {
  const headers = config.headers as
    | { get?: (key: string) => unknown; [key: string]: unknown }
    | undefined;
  if (headers && typeof headers.get === 'function') {
    const value = headers.get(name);
    if (value !== undefined && value !== null) {
      return String(value);
    }
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers ?? {})) {
    if (key.toLowerCase() === lower && value !== undefined && value !== null) {
      return String(value);
    }
  }
  return '';
}

const OLD_PASSWORD = 'Oldp1234';
const NEW_PASSWORD = 'Newp5678';

const wrappers: VueWrapper[] = [];
const track = (wrapper: VueWrapper): VueWrapper => {
  wrappers.push(wrapper);
  return wrapper;
};

interface CallRecord {
  body: Record<string, unknown>;
  key: string;
}

interface MountOptions {
  flags?: { passwordChangeRequired?: boolean; passwordExpired?: boolean };
  route?: string;
  loading?: boolean;
  respond?: (call: CallRecord, attempt: number) => Promise<AxiosResponse> | AxiosResponse;
}

async function mountPage(options: MountOptions = {}) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const authStore = useAuthStore();
  authStore.signIn({
    token: 'memory-token-p02',
    expiresAt: '2027-01-01T18:00:00+08:00',
    passwordChangeRequired: options.flags?.passwordChangeRequired ?? false,
    passwordExpired: options.flags?.passwordExpired ?? false,
    user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
  });
  const routes: RouteRecordRaw[] = [
    { path: '/', name: 'Home', component: { template: '<div>home</div>' } },
    { path: '/users', name: 'Users', component: { template: '<div>users</div>' } },
    {
      path: '/login',
      name: 'Login',
      component: { template: '<div>login</div>' },
      meta: { public: true },
    },
    ...passwordRoutes,
  ];
  const router = createRouter({ history: createMemoryHistory(), routes });
  installPasswordChangeGuard(router);
  await router.push(options.route ?? '/password');
  await router.isReady();
  const calls: CallRecord[] = [];
  apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
    const record: CallRecord = {
      body: JSON.parse(String(config.data ?? '{}')) as Record<string, unknown>,
      key: headerValue(config, 'Idempotency-Key'),
    };
    calls.push(record);
    if (options.respond) {
      return options.respond(record, calls.length);
    }
    return response(envelope(0, 'success', null), 200);
  };
  const wrapper = track(
    mount(PasswordChangePage, {
      props: options.loading === undefined ? {} : { loading: options.loading },
      global: { plugins: [pinia, router] },
      attachTo: document.body,
    }),
  );
  await flushPromises();
  return { wrapper, router, authStore, calls };
}

async function fillForm(wrapper: VueWrapper, values: Partial<Record<string, string>> = {}) {
  await wrapper.find('#oldPassword').setValue(values.oldPassword ?? OLD_PASSWORD);
  await wrapper.find('#newPassword').setValue(values.newPassword ?? NEW_PASSWORD);
  await wrapper.find('#confirmPassword').setValue(values.confirmPassword ?? NEW_PASSWORD);
}

async function submit(wrapper: VueWrapper) {
  await wrapper.find('form').trigger('submit');
  await flushPromises();
}

describe('P02 修改密码页', () => {
  afterEach(() => {
    for (const wrapper of wrappers.splice(0)) {
      wrapper.unmount();
    }
    apiClient.defaults.adapter = undefined;
    clearMemoryToken();
  });

  it('强制改密模式展示警告条、只读密码字段语义与退出登录按钮', async () => {
    const { wrapper } = await mountPage({ flags: { passwordChangeRequired: true } });

    expect(wrapper.findAll('h1')).toHaveLength(1);
    expect(wrapper.find('h1').text()).toBe('修改密码');
    expect(wrapper.text()).toContain(
      '首次登录或密码已被重置，请先修改密码。完成前仅可修改密码与退出登录。',
    );
    expect(wrapper.text()).toContain('请设置符合当前安全策略的新密码；长度与字符类别要求以保存时的校验结果为准。');
    expect(wrapper.find('label[for="oldPassword"]').text()).toContain('原密码');
    expect(wrapper.find('label[for="newPassword"]').text()).toContain('新密码');
    expect(wrapper.find('label[for="confirmPassword"]').text()).toContain('确认新密码');
    for (const selector of ['#oldPassword', '#newPassword', '#confirmPassword']) {
      const control = wrapper.find(selector);
      expect(control.attributes('type')).toBe('password');
      expect(control.attributes('required')).toBeDefined();
      expect(control.attributes('aria-required')).toBe('true');
    }
    expect(wrapper.find('#oldPassword').attributes('autocomplete')).toBe('current-password');
    expect(wrapper.find('#newPassword').attributes('autocomplete')).toBe('new-password');
    expect(wrapper.findAll('button').some((button) => button.text() === '退出登录')).toBe(true);
    expect(wrapper.findAll('button').some((button) => button.text() === '返回上一个可用页面')).toBe(false);
  });

  it('密码过期模式展示密码过期警告条', async () => {
    const { wrapper } = await mountPage({ flags: { passwordExpired: true } });

    expect(wrapper.text()).toContain('密码已过期，请先修改密码。完成前仅可修改密码与退出登录。');
  });

  it('主动模式展示默认说明与返回按钮，点击返回发出 back 事件', async () => {
    const { wrapper } = await mountPage({ route: '/password' });

    expect(wrapper.text()).toContain(
      '修改本人密码；修改成功后当前会话保持有效，你的其他在线会话将立即失效。',
    );
    expect(wrapper.text()).not.toContain('首次登录或密码已被重置');
    const backButton = wrapper.findAll('button').find((button) => button.text() === '返回上一个可用页面');
    expect(backButton).toBeDefined();
    await backButton!.trigger('click');
    expect(wrapper.emitted('back')).toHaveLength(1);
  });

  it('loading 为 true 时展示居中卡片骨架与正在加载文案', async () => {
    const { wrapper } = await mountPage({ loading: true });

    expect(wrapper.find('h1').text()).toBe('修改密码');
    expect(wrapper.text()).toContain('正在加载…');
    expect(wrapper.find('form').exists()).toBe(false);
    expect(wrapper.find('[aria-busy="true"]').exists()).toBe(true);
  });

  it('必填与两次新密码不一致时阻止提交并聚焦错误摘要与字段 aria 关联', async () => {
    const { wrapper, calls } = await mountPage();
    await wrapper.find('#newPassword').setValue(NEW_PASSWORD);
    await wrapper.find('#confirmPassword').setValue('Other5678');

    await submit(wrapper);

    expect(calls).toHaveLength(0);
    const summary = wrapper.find('[role="alert"]');
    expect(summary.exists()).toBe(true);
    expect(summary.text()).toContain('请输入原密码。');
    expect(summary.text()).toContain('两次输入的新密码不一致，请重新确认。');
    expect(document.activeElement).toBe(summary.element);
    expect(wrapper.find('#oldPassword').attributes('aria-invalid')).toBe('true');
    expect(wrapper.find('#confirmPassword').attributes('aria-invalid')).toBe('true');
    expect(wrapper.text()).toContain('两次输入的新密码不一致，请重新确认。');

    await wrapper.find('#oldPassword').setValue(OLD_PASSWORD);
    await submit(wrapper);
    expect(wrapper.text()).toContain('两次输入的新密码不一致，请重新确认。');
    expect(calls).toHaveLength(0);
  });

  it('服务端 110011 映射到原密码字段并保留输入', async () => {
    const { wrapper } = await mountPage({
      respond: () => response(envelope(110011, '原密码不正确', null), 400),
    });
    await fillForm(wrapper, { oldPassword: 'Wrong1234' });

    await submit(wrapper);

    expect(wrapper.text()).toContain('原密码不正确，请重新输入。');
    expect((wrapper.find('#oldPassword').element as HTMLInputElement).value).toBe('Wrong1234');
    expect((wrapper.find('#newPassword').element as HTMLInputElement).value).toBe(NEW_PASSWORD);
    expect(wrapper.find('#oldPassword').attributes('aria-invalid')).toBe('true');
  });

  it('服务端 110012 映射到确认新密码字段', async () => {
    const { wrapper } = await mountPage({
      respond: () => response(envelope(110012, '两次输入的新密码不一致', null), 400),
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.text()).toContain('两次输入的新密码不一致，请重新确认。');
    expect(wrapper.find('#confirmPassword').attributes('aria-invalid')).toBe('true');
  });

  it('服务端 110010 映射到新密码字段并展示修正方法', async () => {
    const { wrapper } = await mountPage({
      respond: () => response(envelope(110010, '密码字符类别数量不足', null), 400),
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.text()).toContain(
      '密码字符类别数量不足，请补充大写字母、小写字母、数字或特殊字符后重试。',
    );
    expect(wrapper.find('#newPassword').attributes('aria-invalid')).toBe('true');
  });

  it('100005 冲突展示无版本写操作文案、保留输入且不显示刷新数据按钮', async () => {
    const { wrapper } = await mountPage({
      respond: () => response(envelope(100005, '资源状态冲突', null), 409),
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.text()).toContain(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。',
    );
    expect(wrapper.findAll('button').some((button) => button.text() === '刷新数据')).toBe(false);
    expect((wrapper.find('#newPassword').element as HTMLInputElement).value).toBe(NEW_PASSWORD);
  });

  it('网络失败展示重试按钮且重试复用同一幂等键', async () => {
    const { wrapper, calls } = await mountPage({
      respond: (_call, attempt) => {
        if (attempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', null), 200);
      },
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const retryButton = wrapper.findAll('button').find((button) => button.text() === '重试');
    expect(retryButton).toBeDefined();
    expect(calls).toHaveLength(1);

    await retryButton!.trigger('click');
    await flushPromises();

    expect(calls).toHaveLength(2);
    expect(calls[1].key).toBe(calls[0].key);
    expect(wrapper.find('[role="status"]').text()).toBe(
      '密码修改成功。当前会话保持有效，其他在线会话已失效。',
    );
  });

  it('强制模式修改成功清除标记、展示恢复文案并跳转原目标地址', async () => {
    const { wrapper, router, authStore } = await mountPage({
      flags: { passwordChangeRequired: true },
      route: '/password?reason=change-required&redirect=%2Fusers',
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(authStore.passwordChangeRequired).toBe(false);
    expect(authStore.passwordExpired).toBe(false);
    expect(wrapper.find('[role="status"]').text()).toBe(
      '密码修改成功。当前会话保持有效，其他在线会话已失效。已恢复已授权功能，正在进入管理端…',
    );
    expect(router.currentRoute.value.path).toBe('/users');
    expect(wrapper.emitted('changed')).toHaveLength(1);
    const persistedValues = [
      ...Array.from({ length: localStorage.length }, (_, index) =>
        localStorage.getItem(localStorage.key(index) ?? ''),
      ),
      ...Array.from({ length: sessionStorage.length }, (_, index) =>
        sessionStorage.getItem(sessionStorage.key(index) ?? ''),
      ),
    ].map((value) => value ?? '');
    expect(
      persistedValues.some(
        (value) =>
          value.includes(OLD_PASSWORD) ||
          value.includes(NEW_PASSWORD) ||
          value.includes('memory-token-p02'),
      ),
    ).toBe(false);
  });

  it('主动模式修改成功展示成功提示且停留在当前页', async () => {
    const { wrapper, router } = await mountPage({ route: '/password' });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.find('[role="status"]').text()).toBe(
      '密码修改成功。当前会话保持有效，其他在线会话已失效。',
    );
    expect(router.currentRoute.value.path).toBe('/password');
    expect(wrapper.emitted('changed')).toHaveLength(1);
  });

  it('幂等重放展示重放提示且不清除强制改密标记、不跳转、不宣称生效', async () => {
    const { wrapper, router, authStore } = await mountPage({
      flags: { passwordChangeRequired: true },
      route: '/password?reason=change-required&redirect=%2Fusers',
      respond: () => response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' }),
    });
    await fillForm(wrapper);

    await submit(wrapper);

    expect(wrapper.find('[role="status"]').text()).toBe(
      '本次提交此前已处理，未再次执行该操作；密码类操作请以重新登录验证结果为准。',
    );
    expect(authStore.passwordChangeRequired).toBe(true);
    expect(router.currentRoute.value.path).toBe('/password');
    expect(wrapper.emitted('changed')).toBeUndefined();
  });

  it('提交中禁用全部输入与按钮并展示正在保存与请勿关闭提示', async () => {
    let resolveRequest!: (value: AxiosResponse) => void;
    const pending = new Promise<AxiosResponse>((resolve) => {
      resolveRequest = resolve;
    });
    const { wrapper } = await mountPage({ respond: () => pending });
    await fillForm(wrapper);

    const submitPromise = wrapper.find('form').trigger('submit');
    await flushPromises();

    const primaryButton = wrapper.findAll('button').find((button) => button.text() === '正在保存…');
    expect(primaryButton).toBeDefined();
    expect(primaryButton!.attributes('disabled')).toBeDefined();
    expect(primaryButton!.attributes('aria-busy')).toBe('true');
    expect(wrapper.text()).toContain('正在提交修改，请勿关闭页面');
    expect((wrapper.find('#oldPassword').element as HTMLInputElement).disabled).toBe(true);
    expect((wrapper.find('#newPassword').element as HTMLInputElement).disabled).toBe(true);
    expect((wrapper.find('#confirmPassword').element as HTMLInputElement).disabled).toBe(true);
    const logoutButton = wrapper.findAll('button').find((button) => button.text() === '退出登录');
    expect(logoutButton!.attributes('disabled')).toBeDefined();

    resolveRequest(response(envelope(0, 'success', null), 200));
    await flushPromises();
    await submitPromise;
    expect(wrapper.find('[role="status"]').text()).toContain('密码修改成功');
  });

  it('表单已输入时退出登录确认框默认焦点取消，确认后清理敏感输入与认证状态并直接跳转登录页', async () => {
    const { wrapper, router, authStore } = await mountPage({
      flags: { passwordChangeRequired: true },
      route: '/password?reason=change-required',
    });
    await fillForm(wrapper);
    const logoutButton = wrapper.findAll('button').find((button) => button.text() === '退出登录');
    await logoutButton!.trigger('click');
    await flushPromises();

    let dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('退出登录？');
    expect(dialog.text()).toContain('退出后当前会话将立即失效，需要重新登录才能继续使用。');
    const cancelButton = dialog.findAll('button').find((button) => button.text() === '取消');
    expect(document.activeElement).toBe(cancelButton!.element);

    await cancelButton!.trigger('click');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect((wrapper.find('#newPassword').element as HTMLInputElement).value).toBe(NEW_PASSWORD);

    await logoutButton!.trigger('click');
    dialog = wrapper.find('[role="dialog"]');
    const confirmButton = dialog.findAll('button').find((button) => button.text() === '退出登录');
    await confirmButton!.trigger('click');
    await flushPromises();

    expect(authStore.isAuthenticated).toBe(false);
    expect(getMemoryToken()).toBeNull();
    expect(router.currentRoute.value.path).toBe('/login');
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect((wrapper.find('#oldPassword').element as HTMLInputElement).value).toBe('');
    expect((wrapper.find('#newPassword').element as HTMLInputElement).value).toBe('');
    expect((wrapper.find('#confirmPassword').element as HTMLInputElement).value).toBe('');
    expect(wrapper.emitted('logout')).toHaveLength(1);
  });

  it('修改密码返回 100002 时清理认证状态并跳转登录页保留当前地址', async () => {
    const { wrapper, router, authStore } = await mountPage({
      flags: { passwordChangeRequired: true },
      route: '/password?reason=change-required&redirect=%2Fusers',
      respond: () => response(envelope(100002, '未认证或凭证已过期', null), 401),
    });
    await fillForm(wrapper);
    const currentFullPath = router.currentRoute.value.fullPath;

    await submit(wrapper);

    expect(authStore.isAuthenticated).toBe(false);
    expect(getMemoryToken()).toBeNull();
    expect(router.currentRoute.value.path).toBe('/login');
    expect(router.currentRoute.value.query.redirect).toBe(currentFullPath);
  });

  it('有未保存输入时路由离开弹出放弃修改确认框，确认放弃后离开且 beforeunload 受保护', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    const authStore = useAuthStore();
    authStore.signIn({
      token: 'memory-token-p02',
      expiresAt: '2027-01-01T18:00:00+08:00',
      passwordChangeRequired: false,
      passwordExpired: false,
      user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
    });
    const RouterHost = defineComponent({
      name: 'RouterHost',
      render: () => h(RouterView),
    });
    const router: Router = createRouter({
      history: createMemoryHistory(),
      routes: [
        ...passwordRoutes,
        { path: '/other', name: 'Other', component: defineComponent({ render: () => h('div', 'other') }) },
      ],
    });
    installPasswordChangeGuard(router);
    await router.push('/password');
    await router.isReady();
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', null), 200);
    const wrapper = track(
      mount(RouterHost, { global: { plugins: [pinia, router] }, attachTo: document.body }),
    );
    await flushPromises();
    await wrapper.find('#oldPassword').setValue(OLD_PASSWORD);
    const unload = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(unload);
    expect(unload.defaultPrevented).toBe(true);

    await router.push('/other');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/password');
    const dialog = wrapper.find('[role="dialog"]');
    expect(dialog.exists()).toBe(true);
    expect(dialog.text()).toContain('放弃未保存的修改？');
    expect(dialog.text()).toContain('你在此页面有尚未保存的内容，离开后将丢失。');
    const discard = dialog.findAll('button').find((button) => button.text() === '放弃修改');
    await discard!.trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.path).toBe('/other');
  });
});
