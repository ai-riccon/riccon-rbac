import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  createDictItem,
  createDictType,
  deleteDictItem,
  deleteDictType,
  getDictTypeDetail,
  getDictTypes,
  getEnabledDictItems,
  listDictItems,
  updateDictItem,
  updateDictType,
} from '@/api/config-dict';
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

function envelope(code: number, message: string, data: unknown, traceId = 'trace-dict-api') {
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

function dictTypeItem(overrides: Record<string, unknown> = {}) {
  return {
    dictTypeId: '12',
    dictCode: 'user_status',
    dictName: '用户状态',
    enableStatus: 'ENABLED',
    remark: '备注',
    version: 2,
    ...overrides,
  };
}

function dictItemItem(overrides: Record<string, unknown> = {}) {
  return {
    dictItemId: '21',
    dictTypeId: '12',
    itemValue: '1',
    itemLabel: '启用',
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    ...overrides,
  };
}

describe('字典管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('列表查询裁剪空白筛选参数并校验 DictTypePage', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [dictTypeItem()] }), 200);
    };

    const result = await getDictTypes({
      dictName: ' 用户状态 ',
      dictCode: '   ',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });

    expect(result.total).toBe(1);
    expect(result.list[0].dictCode).toBe('user_status');
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[0].url).toBe('/v1/dict-types');
    expect(calls[0].params).toEqual({
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
  });

  it('详情、字典项列表与启用项读取使用契约路径和查询参数', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url?.endsWith('/items') && config.url.startsWith('/v1/dictionaries/')) {
        return response(envelope(0, 'success', {
          total: 1,
          list: [{ itemValue: '1', itemLabel: '启用', displayOrder: 1 }],
        }), 200);
      }
      if (config.url?.endsWith('/items')) {
        return response(envelope(0, 'success', { total: 1, list: [dictItemItem()] }), 200);
      }
      return response(envelope(0, 'success', dictTypeItem()), 200);
    };

    const detail = await getDictTypeDetail('12');
    const items = await listDictItems('12', {
      itemLabel: ' 启用 ',
      itemValue: '1',
      pageNum: 2,
      pageSize: 50,
    });
    const enabled = await getEnabledDictItems('user_status', { pageNum: 1, pageSize: 20 });

    expect(detail.dictName).toBe('用户状态');
    expect(calls[0].url).toBe('/v1/dict-types/12');
    expect(calls[1].url).toBe('/v1/dict-types/12/items');
    expect(calls[1].params).toEqual({
      itemLabel: '启用',
      itemValue: '1',
      pageNum: 2,
      pageSize: 50,
    });
    expect(items.list[0].itemValue).toBe('1');
    expect(calls[2].url).toBe('/v1/dictionaries/user_status/items');
    expect(calls[2].params).toEqual({ pageNum: 1, pageSize: 20 });
    expect(enabled.total).toBe(1);
  });

  it('新增字典类型规范化默认字段、注入幂等键并读取重放响应头', async () => {
    const calls: AxiosRequestConfig[] = [];
    setMemoryToken('token-dict');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { dictTypeId: '20', version: 0 }), 200, {
        'Idempotent-Replay': 'true',
      });
    };

    const result = await createDictType(
      { dictCode: 'user_status', dictName: '用户状态' },
      'IDEM-DICT-API-001',
    );

    expect(result).toEqual({ data: { dictTypeId: '20', version: 0 }, replay: true });
    expect(calls[0].url).toBe('/v1/dict-types');
    expect(calls[0].method?.toLowerCase()).toBe('post');
    expect(JSON.parse(String(calls[0].data))).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      remark: '',
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-DICT-API-001');
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer token-dict');
    expect(headerOf(calls[0], 'X-Trace-Id')).toBeTruthy();
  });

  it('编辑类型与字典项、启停字段、删除参数与 data=null 符合契约', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200);
      }
      if (config.url?.startsWith('/v1/dict-items/')) {
        return response(envelope(0, 'success', { dictItemId: '21', version: 3 }), 200);
      }
      if (config.url?.endsWith('/items')) {
        return response(envelope(0, 'success', { dictItemId: '22', version: 0 }), 200);
      }
      return response(envelope(0, 'success', { dictTypeId: '12', version: 3 }), 200);
    };

    await updateDictType('12', {
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'DISABLED',
      remark: '停用说明',
      version: 2,
    }, 'IDEM-DICT-API-002');
    const createdItem = await createDictItem('12', {
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: 1,
    }, 'IDEM-DICT-API-003');
    await updateDictItem('21', {
      itemValue: '1',
      itemLabel: '已启用',
      displayOrder: 5,
      enableStatus: 'ENABLED',
      version: 2,
    }, 'IDEM-DICT-API-004');
    const deletedType = await deleteDictType('12', 3, 'IDEM-DICT-API-005');
    const deletedItem = await deleteDictItem('21', 4, 'IDEM-DICT-API-006');

    expect(JSON.parse(String(calls[0].data))).toEqual({
      dictCode: 'user_status',
      dictName: '用户状态',
      enableStatus: 'DISABLED',
      remark: '停用说明',
      version: 2,
    });
    expect(JSON.parse(String(calls[1].data))).toEqual({
      itemValue: '1',
      itemLabel: '启用',
      displayOrder: 1,
      enableStatus: 'ENABLED',
    });
    expect(createdItem.data.dictItemId).toBe('22');
    expect(JSON.parse(String(calls[2].data))).toEqual({
      itemValue: '1',
      itemLabel: '已启用',
      displayOrder: 5,
      enableStatus: 'ENABLED',
      version: 2,
    });
    expect(calls[3].method?.toLowerCase()).toBe('delete');
    expect(calls[3].url).toBe('/v1/dict-types/12');
    expect(calls[3].params).toEqual({ version: 3 });
    expect(calls[4].url).toBe('/v1/dict-items/21');
    expect(calls[4].params).toEqual({ version: 4 });
    expect(deletedType).toEqual({ data: null, replay: false });
    expect(deletedItem).toEqual({ data: null, replay: false });
  });

  it('非法路径参数与 100002 响应转换为业务错误并清理内存令牌', async () => {
    setMemoryToken('token-dict');
    await expect(getDictTypeDetail('abc')).rejects.toMatchObject({ code: 100001 });
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);
    await expect(updateDictType('12', {
      dictName: '用户状态',
      enableStatus: 'ENABLED',
      version: 0,
    }, 'IDEM-DICT-API-007')).rejects.toMatchObject({ code: 100002 });
    expect(getMemoryToken()).toBeNull();
    apiClient.defaults.adapter = async () =>
      response(envelope(160001, '字典类型编码已存在', null), 409);
    await expect(createDictType({ dictCode: 'user_status', dictName: '用户状态' }, 'IDEM-DICT-API-008'))
      .rejects.toBeInstanceOf(SdlcApiError);
  });
});
