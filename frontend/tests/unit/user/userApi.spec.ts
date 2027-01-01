import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  createUser,
  deleteUser,
  getUsers,
  getUserFullInfo,
  resetUserPassword,
  updateUser,
  updateUserStatus,
} from '@/api/user';
import { apiClient, setMemoryToken } from '@/api/http';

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
  return { code, message, data, traceId: 'trace-user-api' };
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

function item(overrides: Record<string, unknown> = {}) {
  return {
    userId: '9',
    loginAccount: 'z***n',
    realName: '张*',
    deptId: '1',
    deptName: '根部门',
    roles: [{ roleId: '2', roleName: '运营' }],
    enableStatus: 'ENABLED',
    isInitialAdmin: false,
    version: 1,
    createTime: '2027-01-01T10:00:00+08:00',
    updateTime: '2027-01-01T10:00:00+08:00',
    ...overrides,
  };
}

describe('用户管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('列表查询传递筛选分页参数并校验 UserPage', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [item()] }), 200);
    };
    const page = await getUsers({ loginAccount: 'z', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20 });
    expect(page.total).toBe(1);
    expect(page.list[0].loginAccount).toBe('z***n');
    expect(calls[0].url).toBe('/v1/users');
    expect(calls[0].params).toEqual({ loginAccount: 'z', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20 });
  });

  it('写接口注入幂等键、读取重放头，full-info 不发送幂等键', async () => {
    const calls: AxiosRequestConfig[] = [];
    setMemoryToken('token-user');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url?.endsWith('/full-info')) {
        return response(envelope(0, 'success', { userId: '9', loginAccount: 'zhangsan', realName: '张三' }), 200);
      }
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { userId: '9', enableStatus: 'DISABLED', version: 2 }), 200);
      }
      return response(envelope(0, 'success', { userId: '9', version: 1 }), 200, { 'Idempotent-Replay': 'true' });
    };
    const created = await createUser(
      { loginAccount: 'test_user', realName: '测试', deptId: '1', roleIds: ['2'], initialPassword: 'Abcd1234' },
      'IDEM-USER-API-001',
    );
    await updateUser('9', { realName: '测试改', deptId: '1', roleIds: ['2'], enableStatus: 'ENABLED', version: 1 }, 'IDEM-USER-API-002');
    const status = await updateUserStatus('9', { enableStatus: 'DISABLED', version: 1 }, 'IDEM-USER-API-003');
    await resetUserPassword('9', { newPassword: 'Abcd5678', version: 2 }, 'IDEM-USER-API-004');
    const deleted = await deleteUser('9', 3, 'IDEM-USER-API-005');
    const full = await getUserFullInfo('9');
    expect(created).toEqual({ data: { userId: '9', version: 1 }, replay: true });
    expect(status.data.enableStatus).toBe('DISABLED');
    expect(deleted).toEqual({ data: null, replay: true });
    expect(full.realName).toBe('张三');
    expect(JSON.parse(String(calls[0].data))).toMatchObject({ loginAccount: 'test_user', deptId: '1', roleIds: ['2'] });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-USER-API-001');
    expect(calls[4].url).toBe('/v1/users/9');
    expect(calls[4].params).toEqual({ version: 3 });
    expect(headerOf(calls[5], 'Idempotency-Key')).toBeUndefined();
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer token-user');
  });
});
