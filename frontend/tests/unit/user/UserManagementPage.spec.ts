import { flushPromises, mount } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient } from '@/api/http';
import UserManagementPage from '@/views/user/UserManagementPage.vue';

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
  return { code, message, data, traceId: 'trace-user-page' };
}

function user(overrides: Record<string, unknown> = {}) {
  return {
    userId: '2',
    loginAccount: 'z***n',
    realName: '张*',
    deptId: '1',
    deptName: '根部门',
    roles: [{ roleId: '1', roleName: '运营' }],
    enableStatus: 'ENABLED',
    isInitialAdmin: false,
    version: 1,
    createTime: '2027-01-01T10:00:00+08:00',
    updateTime: '2027-01-01T10:00:00+08:00',
    ...overrides,
  };
}

async function mountPage(props: Record<string, unknown> = {}) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(UserManagementPage, { props, global: { plugins: [pinia] } });
  await flushPromises();
  return wrapper;
}

function defaultAdapter(users: Record<string, unknown>[]) {
  return async (config: AxiosRequestConfig) => {
    if (config.url === '/v1/users') {
      return response(envelope(0, 'success', { total: users.length, list: users }), 200);
    }
    if (config.url === '/v1/depts') {
      return response(envelope(0, 'success', {
        depts: [{ deptId: '1', parentId: '0', deptName: '根部门', displayOrder: 1, remark: '', isRoot: true, version: 0, createTime: '2027-01-01T00:00:00+08:00', children: [] }],
      }), 200);
    }
    if (config.url === '/v1/roles') {
      return response(envelope(0, 'success', {
        total: 1,
        list: [{ roleId: '1', roleName: '运营', roleCode: 'OP', enableStatus: 'ENABLED', dataScopeType: 'ALL', customDeptIds: [], remark: '', isBuiltin: false, userCount: 0, version: 0 }],
      }), 200);
    }
    return response(envelope(0, 'success', null), 200);
  };
}

describe('P03 用户管理页面', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
  });

  it('加载展示脱敏用户列表、保护禁用原因与只读模式', async () => {
    apiClient.defaults.adapter = defaultAdapter([
      user({ userId: '1', loginAccount: 'a***n', realName: '初*', isInitialAdmin: true }),
      user({ userId: '2', loginAccount: 'z***n', realName: '张*' }),
    ]);
    const wrapper = await mountPage({ permissions: ['sys:user:list', 'sys:user:status', 'sys:user:delete'] });
    expect(wrapper.find('h1').text()).toBe('用户管理');
    expect(wrapper.text()).toContain('排序：创建时间降序');
    expect(wrapper.text()).toContain('共 2 条');
    expect(wrapper.text()).toContain('z***n');
    expect(wrapper.text()).toContain('张*');
    expect(wrapper.text()).toContain('初始超级管理员不可停用、不可删除');
    const initialRow = wrapper.findAll('tbody tr')[0];
    expect(initialRow.text()).toContain('初始超级管理员');
    expect(initialRow.findAll('button').find((b) => b.text() === '停用')?.attributes('disabled')).toBeDefined();
    expect(wrapper.find('button').exists()).toBe(true);

    const readOnly = await mountPage({ permissions: ['sys:user:list'] });
    expect(readOnly.text()).toContain('只读模式');
    expect(readOnly.findAll('button').some((b) => b.text() === '编辑')).toBe(false);
  });

  it('筛选查询与清除全部筛选调用列表接口并显示空态', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/users') {
        return response(envelope(0, 'success', { total: 0, list: [] }), 200);
      }
      return defaultAdapter([])(config);
    };
    const wrapper = await mountPage();
    expect(wrapper.text()).toContain('暂无用户');
    await wrapper.find('#userLoginAccountFilter').setValue('abc');
    await wrapper.find('#userRealNameFilter').setValue('张');
    await wrapper.find('#userEnableStatusFilter').setValue('DISABLED');
    await wrapper.findAll('button').find((b) => b.text() === '查询')!.trigger('click');
    await flushPromises();
    expect(calls.filter((c) => c.url === '/v1/users').at(-1)?.params).toMatchObject({
      loginAccount: 'abc', realName: '张', enableStatus: 'DISABLED', pageNum: 1,
    });
    expect(wrapper.text()).toContain('没有符合筛选条件的用户');
    await wrapper.findAll('button').find((b) => b.text() === '清除全部筛选')!.trigger('click');
    await flushPromises();
    expect(calls.filter((c) => c.url === '/v1/users').at(-1)?.params).toMatchObject({ pageNum: 1, pageSize: 20 });
  });

  it('网络失败后展示重试入口并使用同一 Idempotency-Key 重试', async () => {
    const calls: AxiosRequestConfig[] = [];
    let putAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/users' && config.method?.toLowerCase() === 'get') {
        return response(envelope(0, 'success', {
          total: 1,
          list: [user({ userId: '2', enableStatus: 'DISABLED', version: 1 })],
        }), 200);
      }
      if (config.url === '/v1/users/2/status') {
        putAttempt += 1;
        if (putAttempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { userId: '2', enableStatus: 'ENABLED', version: 2 }), 200);
      }
      return defaultAdapter([])(config);
    };
    const wrapper = await mountPage({ permissions: ['sys:user:list', 'sys:user:status'] });
    await wrapper.findAll('button').find((b) => b.text() === '启用')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    const retryButton = wrapper.findAll('button').find((b) => b.text() === '重试上次操作');
    expect(retryButton).toBeTruthy();
    await retryButton!.trigger('click');
    await flushPromises();
    const putCalls = calls.filter((c) => c.url === '/v1/users/2/status');
    expect(putCalls).toHaveLength(2);
    const keyOf = (call: AxiosRequestConfig) => {
      const headers = call.headers as Record<string, string> | undefined;
      return headers?.['Idempotency-Key'] ?? headers?.['idempotency-key'];
    };
    expect(keyOf(putCalls[0])).toBeTruthy();
    expect(keyOf(putCalls[1])).toBe(keyOf(putCalls[0]));
    expect(wrapper.text()).toContain('已启用用户「张*」，该用户可恢复登录。');
  });

  it('加载失败展示返回入口，完整信息 404 提示并刷新列表', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/users') {
        return response(envelope(100500, '系统内部错误', null), 500);
      }
      return defaultAdapter([])(config);
    };
    const failed = await mountPage();
    expect(failed.text()).toContain('用户列表加载失败。请检查网络连接，或稍后重试。');
    await failed.findAll('button').find((b) => b.text() === '返回上一个可用页面')!.trigger('click');
    expect(failed.emitted('back')).toHaveLength(1);

    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/users') {
        return response(envelope(0, 'success', { total: 1, list: [user()] }), 200);
      }
      if (config.url?.endsWith('/full-info')) {
        return response(envelope(100004, '资源不存在', null), 404);
      }
      return defaultAdapter([])(config);
    };
    const wrapper = await mountPage({ permissions: ['sys:user:list', 'sys:sensitive-data:view'] });
    await wrapper.findAll('button').find((b) => b.text() === '查看完整信息')!.trigger('click');
    await flushPromises();
    expect(wrapper.text()).toContain('目标用户不存在或已被删除，请刷新列表后重试。');
    expect(calls.filter((c) => c.url === '/v1/users').length).toBeGreaterThanOrEqual(2);
  });

  it('新增用户服务端 120001 按登录账号字段展示并保留输入', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/users' && config.method?.toLowerCase() === 'post') {
        return response(envelope(120001, '登录账号已存在', null), 409);
      }
      return defaultAdapter([])(config);
    };
    const wrapper = await mountPage({
      permissions: ['sys:user:list', 'sys:user:create', 'sys:dept:list', 'sys:role:list'],
    });
    await wrapper.findAll('button').find((b) => b.text() === '新增用户')!.trigger('click');
    await flushPromises();
    await wrapper.find('#userLoginAccount').setValue('zhangsan');
    await wrapper.find('#userRealName').setValue('张三');
    await wrapper.find('#userDeptId').setValue('1');
    await wrapper.find('#userInitialPassword').setValue('Abcd1234');
    await wrapper.find('#userConfirmPassword').setValue('Abcd1234');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.find('#userLoginAccountError').text()).toContain('登录账号已存在，请更换后重试。');
    expect(wrapper.find('#userLoginAccount').attributes('aria-invalid')).toBe('true');
    expect((wrapper.find('#userLoginAccount').element as HTMLInputElement).value).toBe('zhangsan');
  });

  it('重置密码服务端 110010 按新密码字段展示并保留输入', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.url === '/v1/users/2/password-reset') {
        return response(envelope(110010, '密码字符类别数量不足', null), 400);
      }
      return defaultAdapter([user()])(config);
    };
    const wrapper = await mountPage({ permissions: ['sys:user:list', 'sys:user:reset-password'] });
    await wrapper.findAll('button').find((b) => b.text() === '重置密码')!.trigger('click');
    const modal = wrapper.find('[role="dialog"]');
    await modal.find('#resetNewPassword').setValue('abcdefgh');
    await modal.find('#resetConfirmPassword').setValue('abcdefgh');
    await modal.findAll('button').find((b) => b.text() === '重置密码')!.trigger('click');
    await flushPromises();
    expect(modal.find('#resetNewPasswordError').text()).toContain('密码字符类别数量不足');
    expect(modal.find('#resetNewPassword').attributes('aria-invalid')).toBe('true');
    expect((modal.find('#resetNewPassword').element as HTMLInputElement).value).toBe('abcdefgh');
  });

  it('新增网络失败后在抽屉重试复用同一幂等键并关闭抽屉', async () => {
    const calls: AxiosRequestConfig[] = [];
    let postAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url === '/v1/users' && config.method?.toLowerCase() === 'post') {
        postAttempt += 1;
        if (postAttempt === 1) {
          throw new Error('network down');
        }
        return response(envelope(0, 'success', { userId: '9', version: 0 }), 200);
      }
      return defaultAdapter([])(config);
    };
    const wrapper = await mountPage({
      permissions: ['sys:user:list', 'sys:user:create', 'sys:dept:list', 'sys:role:list'],
    });
    await wrapper.findAll('button').find((b) => b.text() === '新增用户')!.trigger('click');
    await flushPromises();
    await wrapper.find('#userLoginAccount').setValue('new_user_retry');
    await wrapper.find('#userRealName').setValue('重试用户');
    await wrapper.find('#userDeptId').setValue('1');
    await wrapper.find('#userInitialPassword').setValue('Abcd1234');
    await wrapper.find('#userConfirmPassword').setValue('Abcd1234');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
    expect(wrapper.text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    await wrapper.findAll('button').find((b) => b.text() === '重试提交')!.trigger('click');
    await flushPromises();
    const postCalls = calls.filter(
      (c) => c.url === '/v1/users' && c.method?.toLowerCase() === 'post',
    );
    expect(postCalls).toHaveLength(2);
    const keyOf = (call: AxiosRequestConfig) => {
      const headers = call.headers as Record<string, string> | undefined;
      return headers?.['Idempotency-Key'] ?? headers?.['idempotency-key'];
    };
    expect(keyOf(postCalls[0])).toBeTruthy();
    expect(keyOf(postCalls[1])).toBe(keyOf(postCalls[0]));
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false);
    expect(wrapper.text()).toContain('用户已创建，首次登录须修改密码。');
  });
});
