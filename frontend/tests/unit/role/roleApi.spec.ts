import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  assignRoleMenus,
  createRole,
  deleteRole,
  getRoleDetail,
  getRoles,
  updateRole,
  updateRoleDataScope,
  updateRoleStatus,
} from '@/api/role';
import { apiClient, getMemoryToken, setMemoryToken, SdlcApiError } from '@/api/http';

function response(data: unknown, status: number, headers: Record<string, string> = {}): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

function envelope(code: number, message: string, data: unknown, traceId = 'trace-role-api') {
  return { code, message, data, traceId };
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

function roleItem(overrides: Record<string, unknown> = {}) {
  return {
    roleId: '12',
    roleName: '审计管理员',
    roleCode: 'AUDITOR',
    enableStatus: 'ENABLED',
    dataScopeType: 'SELF',
    customDeptIds: [],
    remark: '审计角色',
    isBuiltin: false,
    userCount: 2,
    version: 3,
    ...overrides,
  };
}

describe('角色管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('列表查询传递筛选分页参数并校验 RolePage', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [roleItem()] }), 200);
    };

    const result = await getRoles({ roleName: '审计管理员', enableStatus: 'ENABLED', pageNum: 1, pageSize: 20 });

    expect(result.total).toBe(1);
    expect(result.list[0].roleId).toBe('12');
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[0].url).toBe('/v1/roles');
    expect(calls[0].params).toEqual({
      roleName: '审计管理员',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
  });

  it('详情解析 permissionItems 并按角色标识 GET', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', {
        ...roleItem(),
        permissionItems: [{
          menuId: '5',
          parentId: '0',
          menuName: '用户管理',
          menuType: 'MENU',
          permissionCode: 'sys:user:list',
        }],
      }), 200);
    };

    const detail = await getRoleDetail('12');

    expect(calls[0].url).toBe('/v1/roles/12');
    expect(detail.permissionItems).toHaveLength(1);
    expect(detail.permissionItems[0]).toMatchObject({ menuId: '5', menuType: 'MENU' });
  });

  it('创建角色规范化默认字段、注入幂等键并读取重放响应头', async () => {
    const calls: AxiosRequestConfig[] = [];
    setMemoryToken('token-role');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { roleId: '20', version: 0 }), 200, { 'Idempotent-Replay': 'true' });
    };

    const result = await createRole({ roleName: '测试角色', roleCode: 'TEST_ROLE' }, 'IDEM-ROLE-API-001');

    expect(result).toEqual({ data: { roleId: '20', version: 0 }, replay: true });
    expect(calls[0].url).toBe('/v1/roles');
    expect(calls[0].method?.toLowerCase()).toBe('post');
    expect(JSON.parse(String(calls[0].data))).toEqual({
      roleName: '测试角色',
      roleCode: 'TEST_ROLE',
      enableStatus: 'ENABLED',
      dataScopeType: 'SELF',
      customDeptIds: [],
      remark: '',
      menuIds: [],
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-ROLE-API-001');
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer token-role');
    expect(headerOf(calls[0], 'X-Trace-Id')).toBeTruthy();
  });

  it('编辑、权限分配、数据范围、启停与删除提交契约字段并支持 data=null 删除', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200);
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { roleId: '12', enableStatus: 'DISABLED', version: 5 }), 200);
      }
      if (config.url?.endsWith('/data-scope')) {
        return response(envelope(0, 'success', {
          roleId: '12', dataScopeType: 'CUSTOM', customDeptIds: ['1', '2'], version: 5,
        }), 200);
      }
      return response(envelope(0, 'success', { roleId: '12', version: 4 }), 200);
    };

    await updateRole('12', { roleName: '运营', remark: '说明', version: 3 }, 'IDEM-ROLE-API-002');
    await assignRoleMenus('12', { menuIds: ['5'], version: 4 }, 'IDEM-ROLE-API-003');
    const scope = await updateRoleDataScope(
      '12',
      { dataScopeType: 'CUSTOM', customDeptIds: ['1', '2'], version: 4 },
      'IDEM-ROLE-API-004',
    );
    const status = await updateRoleStatus('12', { enableStatus: 'DISABLED', version: 4 }, 'IDEM-ROLE-API-005');
    const deleted = await deleteRole('12', 5, 'IDEM-ROLE-API-006');

    expect(JSON.parse(String(calls[0].data))).toEqual({ roleName: '运营', remark: '说明', version: 3 });
    expect(JSON.parse(String(calls[1].data))).toEqual({ menuIds: ['5'], version: 4 });
    expect(calls[1].url).toBe('/v1/roles/12/menus');
    expect(JSON.parse(String(calls[2].data))).toEqual({
      dataScopeType: 'CUSTOM', customDeptIds: ['1', '2'], version: 4,
    });
    expect(scope.data.customDeptIds).toEqual(['1', '2']);
    expect(JSON.parse(String(calls[3].data))).toEqual({ enableStatus: 'DISABLED', version: 4 });
    expect(status.data.enableStatus).toBe('DISABLED');
    expect(calls[4].method?.toLowerCase()).toBe('delete');
    expect(calls[4].url).toBe('/v1/roles/12');
    expect(calls[4].params).toEqual({ version: 5 });
    expect(deleted).toEqual({ data: null, replay: false });
  });

  it('非 CUSTOM 数据范围提交空数组，非法路径与未知响应转换为业务错误', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', {
        roleId: '12', dataScopeType: 'DEPT', customDeptIds: [], version: 1,
      }), 200);
    };

    await updateRoleDataScope('12', { dataScopeType: 'DEPT', customDeptIds: ['1'], version: 0 });

    expect(JSON.parse(String(calls[0].data))).toEqual({
      dataScopeType: 'DEPT', customDeptIds: [], version: 0,
    });
    await expect(getRoleDetail('abc')).rejects.toMatchObject({ code: 100001 });
    await expect(deleteRole('abc', 0)).rejects.toMatchObject({ code: 100001 });
  });

  it('100002 响应清理内存令牌并抛出可识别业务异常', async () => {
    setMemoryToken('expired-token');
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(getRoles()).rejects.toBeInstanceOf(SdlcApiError);
    expect(getMemoryToken()).toBeNull();
  });
});
