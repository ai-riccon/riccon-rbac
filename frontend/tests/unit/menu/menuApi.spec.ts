import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  createMenu,
  deleteMenu,
  getMenuTree,
  updateMenu,
  updateMenuStatus,
} from '@/api/menu';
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

function envelope(code: number, message: string, data: unknown, traceId = 'trace-menu-api') {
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

describe('菜单管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('查询菜单树时原样解析嵌套节点、空 children 与目录 null 权限标识', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', {
        menus: [{
          menuId: '1',
          parentId: '0',
          menuName: '系统管理',
          menuType: 'DIRECTORY',
          permissionCode: null,
          displayOrder: 1,
          enableStatus: 'ENABLED',
          version: 0,
          createTime: '2027-01-01T10:00:00+08:00',
          children: [{
            menuId: '2',
            parentId: '1',
            menuName: '菜单管理',
            menuType: 'MENU',
            permissionCode: 'sys:menu',
            displayOrder: 1,
            enableStatus: 'ENABLED',
            version: 0,
            createTime: '2027-01-01T10:01:00+08:00',
            children: [],
          }],
        }],
      }), 200);
    };

    const result = await getMenuTree();

    expect(calls).toHaveLength(1);
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[0].url).toBe('/v1/menus');
    expect(result.menus).toHaveLength(1);
    expect(result.menus[0].permissionCode).toBeNull();
    expect(result.menus[0].children[0].menuType).toBe('MENU');
    expect(result.menus[0].children[0].children).toEqual([]);
  });

  it('新增、编辑、启停与删除提交 camelCase 请求并透传幂等键', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', { affectedRoleCount: 2 }), 200);
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { menuId: '12', enableStatus: 'DISABLED', version: 1 }), 200);
      }
      return response(envelope(0, 'success', { menuId: '12', version: 0 }), 200);
    };

    const created = await createMenu({
      parentId: '1',
      menuName: '菜单A',
      menuType: 'MENU',
      permissionCode: 'sys:menu:a',
      displayOrder: 1,
      enableStatus: 'ENABLED',
    }, 'IDEM-MENU-API-001');
    const directory = await createMenu({
      parentId: '0',
      menuName: '目录A',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 2,
    }, 'IDEM-MENU-API-002');
    const updated = await updateMenu('12', {
      parentId: '1',
      menuName: '菜单A改',
      menuType: 'MENU',
      permissionCode: 'sys:menu:a',
      displayOrder: 3,
      enableStatus: 'ENABLED',
      version: 0,
    }, 'IDEM-MENU-API-003');
    const status = await updateMenuStatus('12', { enableStatus: 'DISABLED', version: 1 }, 'IDEM-MENU-API-004');
    const deleted = await deleteMenu('12', 2, 'IDEM-MENU-API-005');

    expect(created).toEqual({ data: { menuId: '12', version: 0 }, replay: false });
    expect(directory).toEqual({ data: { menuId: '12', version: 0 }, replay: false });
    expect(updated).toEqual({ data: { menuId: '12', version: 0 }, replay: false });
    expect(status).toEqual({ data: { menuId: '12', enableStatus: 'DISABLED', version: 1 }, replay: false });
    expect(deleted).toEqual({ data: { affectedRoleCount: 2 }, replay: false });
    expect(calls[0].url).toBe('/v1/menus');
    expect(JSON.parse(String(calls[0].data))).toEqual({
      parentId: '1',
      menuName: '菜单A',
      menuType: 'MENU',
      permissionCode: 'sys:menu:a',
      displayOrder: 1,
      enableStatus: 'ENABLED',
    });
    expect(JSON.parse(String(calls[1].data))).toEqual({
      parentId: '0',
      menuName: '目录A',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 2,
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-MENU-API-001');
    expect(headerOf(calls[1], 'Idempotency-Key')).toBe('IDEM-MENU-002'.replace('002', 'API-002'));
    expect(calls[2].method?.toLowerCase()).toBe('put');
    expect(calls[2].url).toBe('/v1/menus/12');
    expect(JSON.parse(String(calls[2].data))).toMatchObject({ version: 0, displayOrder: 3 });
    expect(calls[3].method?.toLowerCase()).toBe('put');
    expect(calls[3].url).toBe('/v1/menus/12/status');
    expect(JSON.parse(String(calls[3].data))).toEqual({ enableStatus: 'DISABLED', version: 1 });
    expect(calls[4].method?.toLowerCase()).toBe('delete');
    expect(calls[4].url).toBe('/v1/menus/12');
    expect(calls[4].params).toEqual({ version: 2 });
    expect(headerOf(calls[4], 'Idempotency-Key')).toBe('IDEM-MENU-API-005');
  });

  it('四个写接口均识别 Idempotent-Replay 响应头为 true', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      const headers = { 'idempotent-replay': 'true' };
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', { affectedRoleCount: 0 }), 200, headers);
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { menuId: '12', enableStatus: 'ENABLED', version: 2 }), 200, headers);
      }
      return response(envelope(0, 'success', { menuId: '12', version: 1 }), 200, headers);
    };

    const created = await createMenu({
      parentId: '0', menuName: '目录', menuType: 'DIRECTORY', permissionCode: null, displayOrder: 1,
    }, 'IDEM-MENU-API-011');
    const updated = await updateMenu('12', {
      parentId: '0', menuName: '目录改', menuType: 'DIRECTORY', permissionCode: null,
      displayOrder: 1, enableStatus: 'ENABLED', version: 0,
    }, 'IDEM-MENU-API-012');
    const status = await updateMenuStatus('12', { enableStatus: 'ENABLED', version: 1 }, 'IDEM-MENU-API-013');
    const deleted = await deleteMenu('12', 2, 'IDEM-MENU-API-014');

    expect(created.replay).toBe(true);
    expect(updated.replay).toBe(true);
    expect(status.replay).toBe(true);
    expect(deleted.replay).toBe(true);
  });

  it('业务失败保留错误码和 HTTP 状态，网络失败转换为 -1', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(140002, '权限标识已存在', null), 409);
    await expect(createMenu({
      parentId: '0', menuName: '菜单', menuType: 'MENU', permissionCode: 'sys:menu', displayOrder: 1,
    }, 'IDEM-MENU-API-021')).rejects.toMatchObject({
      code: 140002,
      message: '权限标识已存在',
      httpStatus: 409,
    });

    apiClient.defaults.adapter = async () => {
      throw new Error('network down');
    };
    await expect(updateMenuStatus('12', { enableStatus: 'DISABLED', version: 0 }, 'IDEM-MENU-API-022'))
      .rejects.toEqual(expect.objectContaining({
        code: -1,
        message: '网络异常，未能完成请求。请检查网络后重试。',
      }));
  });

  it('响应 100002 时清理内存令牌并抛出业务异常', async () => {
    setMemoryToken('memory-token');
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(deleteMenu('12', 0, 'IDEM-MENU-API-031')).rejects.toBeInstanceOf(SdlcApiError);

    expect(getMemoryToken()).toBeNull();
  });

  it('菜单树响应字段缺失时转换为 100500 业务异常', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { menus: [{ menuId: '1' }] }), 200);

    await expect(getMenuTree()).rejects.toMatchObject({ code: 100500 });
  });

  it('删除非法菜单标识或版本直接在客户端以 100001 拒绝', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { affectedRoleCount: 0 }), 200);
    };

    await expect(deleteMenu('0', 1, 'IDEM-MENU-API-041')).rejects.toMatchObject({ code: 100001 });
    await expect(deleteMenu('12', -1, 'IDEM-MENU-API-042')).rejects.toMatchObject({ code: 100001 });
    await expect(deleteMenu('abc', 1, 'IDEM-MENU-API-043')).rejects.toMatchObject({ code: 100001 });
    expect(calls).toHaveLength(0);
  });

  it('响应体不是统一信封或状态非 2xx 时映射为 100500', async () => {
    apiClient.defaults.adapter = async () => response({ unexpected: true }, 200);
    await expect(deleteMenu('12', 0, 'IDEM-MENU-API-051')).rejects.toMatchObject({ code: 100500 });

    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { affectedRoleCount: 0 }), 500);
    await expect(deleteMenu('12', 0, 'IDEM-MENU-API-052')).rejects.toMatchObject({ code: 100500 });
  });

  it('写响应 code=0 但 data=null 时按 100500 拒绝', async () => {
    apiClient.defaults.adapter = async () => response(envelope(0, 'success', null), 200);

    await expect(createMenu({
      parentId: '0', menuName: '目录', menuType: 'DIRECTORY', permissionCode: null, displayOrder: 1,
    }, 'IDEM-MENU-API-061')).rejects.toMatchObject({ code: 100500 });
  });
});
