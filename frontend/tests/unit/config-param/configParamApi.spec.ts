import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import {
  createParam,
  deleteParam,
  getParamByCode,
  getParamDetail,
  listParams,
  updateParam,
  updateParamStatus,
} from '@/api/config-param';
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

function envelope(code: number, message: string, data: unknown, traceId = 'trace-param-api') {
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

function paramItem(overrides: Record<string, unknown> = {}) {
  return {
    paramId: '12',
    paramCode: 'sys.upload.limit',
    paramName: '上传限制',
    paramValue: '10',
    enableStatus: 'ENABLED',
    remark: '备注',
    version: 2,
    ...overrides,
  };
}

describe('参数管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('列表查询裁剪空白筛选并校验 ParamPage', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { total: 1, list: [paramItem()] }), 200);
    };

    const result = await listParams({
      paramName: ' 上传限制 ',
      paramCode: '   ',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });

    expect(result.total).toBe(1);
    expect(result.list[0].paramCode).toBe('sys.upload.limit');
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[0].url).toBe('/v1/params');
    expect(calls[0].params).toEqual({
      paramName: '上传限制',
      enableStatus: 'ENABLED',
      pageNum: 1,
      pageSize: 20,
    });
  });

  it('详情、按编码读取与非法资源标识符合契约', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.url?.startsWith('/v1/params/by-code/')) {
        return response(envelope(0, 'success', {
          paramCode: 'sys.upload.limit',
          paramName: '上传限制',
          paramValue: '10',
        }), 200);
      }
      return response(envelope(0, 'success', paramItem()), 200);
    };

    const detail = await getParamDetail('12');
    const value = await getParamByCode('sys.upload.limit');
    expect(detail.paramName).toBe('上传限制');
    expect(value.paramValue).toBe('10');
    expect(calls[0].url).toBe('/v1/params/12');
    expect(calls[1].url).toBe('/v1/params/by-code/sys.upload.limit');
    await expect(getParamDetail('abc')).rejects.toMatchObject({ code: 100001, httpStatus: 400 });
    await expect(getParamByCode('  ')).rejects.toMatchObject({ code: 100001 });
  });

  it('新增/编辑/启停/删除写接口携带幂等键、版本与重放头', async () => {
    const calls: AxiosRequestConfig[] = [];
    setMemoryToken('token-param');
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
      }
      if (config.url?.endsWith('/status')) {
        return response(envelope(0, 'success', { paramId: '12', enableStatus: 'DISABLED', version: 3 }), 200);
      }
      if (config.method?.toLowerCase() === 'post') {
        return response(envelope(0, 'success', { paramId: '20', version: 0 }), 200, {
          'Idempotent-Replay': 'true',
        });
      }
      return response(envelope(0, 'success', { paramId: '12', version: 3 }), 200);
    };

    const created = await createParam({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
    }, 'IDEM-PARAM-API-001');
    expect(created).toEqual({ data: { paramId: '20', version: 0 }, replay: true });
    expect(calls[0].url).toBe('/v1/params');
    expect(calls[0].method?.toLowerCase()).toBe('post');
    expect(JSON.parse(String(calls[0].data))).toEqual({
      paramCode: 'sys.upload.limit',
      paramName: '上传限制',
      paramValue: '10',
      enableStatus: 'ENABLED',
      remark: '',
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-PARAM-API-001');
    expect(headerOf(calls[0], 'Authorization')).toBe('Bearer token-param');
    expect(headerOf(calls[0], 'X-Trace-Id')).toBeTruthy();

    await updateParam('12', {
      paramName: '上传大小限制',
      paramValue: '20',
      remark: '新备注',
      version: 2,
    }, 'IDEM-PARAM-API-002');
    expect(calls[1].url).toBe('/v1/params/12');
    expect(calls[1].method?.toLowerCase()).toBe('put');
    expect(JSON.parse(String(calls[1].data))).toEqual({
      paramName: '上传大小限制',
      paramValue: '20',
      remark: '新备注',
      version: 2,
    });

    await updateParamStatus('12', { enableStatus: 'DISABLED', version: 2 }, 'IDEM-PARAM-API-003');
    expect(calls[2].url).toBe('/v1/params/12/status');
    expect(JSON.parse(String(calls[2].data))).toEqual({ enableStatus: 'DISABLED', version: 2 });

    const deleted = await deleteParam('12', 2, 'IDEM-PARAM-API-004');
    expect(deleted).toEqual({ data: null, replay: true });
    expect(calls[3].url).toBe('/v1/params/12');
    expect(calls[3].method?.toLowerCase()).toBe('delete');
    expect(calls[3].params).toEqual({ version: 2 });
    expect(headerOf(calls[3], 'Idempotency-Key')).toBe('IDEM-PARAM-API-004');
  });

  it('业务错误抛出携带错误码异常，100002 清理内存令牌，160013 保留 409', async () => {
    setMemoryToken('token-param');
    apiClient.defaults.adapter = async () => response(envelope(100002, '未认证或凭证已过期', null), 401);
    await expect(listParams()).rejects.toMatchObject({ code: 100002, httpStatus: 401 });
    expect(getMemoryToken()).toBeNull();

    apiClient.defaults.adapter = async () => response(envelope(160013, '参数已停用', null), 409);
    await expect(getParamByCode('sys.upload.limit')).rejects.toSatisfy((error: unknown) => (
      error instanceof SdlcApiError && error.code === 160013 && error.httpStatus === 409
    ));
  });
});
