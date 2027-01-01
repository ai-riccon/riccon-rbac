import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import { createDept, deleteDept, getDeptTree, updateDept } from '@/api/dept';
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

function envelope(code: number, message: string, data: unknown, traceId = 'trace-dept-api') {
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

describe('部门管理接口模块', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
  });

  it('查询部门树时原样解析嵌套节点与 children 数组', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(
        envelope(0, 'success', {
          depts: [{
            deptId: '1',
            parentId: '0',
            deptName: '根部门',
            displayOrder: 1,
            remark: '',
            isRoot: true,
            version: 0,
            createTime: '2027-01-01T10:00:00+08:00',
            children: [{
              deptId: '2',
              parentId: '1',
              deptName: '部门A',
              displayOrder: 1,
              remark: '备注A',
              isRoot: false,
              version: 0,
              createTime: '2027-01-01T10:05:00+08:00',
              children: [],
            }],
          }],
        }),
        200,
      );
    };

    const result = await getDeptTree();

    expect(calls).toHaveLength(1);
    expect(calls[0].method?.toLowerCase()).toBe('get');
    expect(calls[0].url).toBe('/v1/depts');
    expect(result.depts).toHaveLength(1);
    expect(result.depts[0].isRoot).toBe(true);
    expect(result.depts[0].children[0].deptId).toBe('2');
    expect(result.depts[0].children[0].remark).toBe('备注A');
  });

  it('新增与编辑部门提交 camelCase 请求体、透传幂等键并返回非重放结果', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { deptId: '12', version: 0 }), 200);
    };

    const created = await createDept(
      { parentId: '1', deptName: '部门A', displayOrder: 1, remark: '备注A' },
      'IDEM-DEPT-API-001',
    );
    const updated = await updateDept(
      '12',
      { parentId: '1', deptName: '部门A改', displayOrder: 3, remark: '', version: 0 },
      'IDEM-DEPT-API-002',
    );

    expect(created).toEqual({ data: { deptId: '12', version: 0 }, replay: false });
    expect(updated).toEqual({ data: { deptId: '12', version: 0 }, replay: false });
    expect(calls[0].method?.toLowerCase()).toBe('post');
    expect(calls[0].url).toBe('/v1/depts');
    expect(JSON.parse(String(calls[0].data))).toEqual({
      parentId: '1', deptName: '部门A', displayOrder: 1, remark: '备注A',
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-DEPT-API-001');
    expect(calls[1].method?.toLowerCase()).toBe('put');
    expect(calls[1].url).toBe('/v1/depts/12');
    expect(JSON.parse(String(calls[1].data))).toEqual({
      parentId: '1', deptName: '部门A改', displayOrder: 3, remark: '', version: 0,
    });
    expect(headerOf(calls[1], 'Idempotency-Key')).toBe('IDEM-DEPT-API-002');
  });

  it('删除部门携带 version 查询参数并接受 code=0 且 data=null 的成功响应', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', null), 200);
    };

    await expect(deleteDept('12', 3, 'IDEM-DEPT-API-003')).resolves.toEqual({
      data: null,
      replay: false,
    });

    expect(calls[0].method?.toLowerCase()).toBe('delete');
    expect(calls[0].url).toBe('/v1/depts/12');
    expect(calls[0].params).toEqual({ version: 3 });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBe('IDEM-DEPT-API-003');
  });

  it('创建、编辑、删除均识别 Idempotent-Replay 响应头为 true', async () => {
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(0, 'success', null), 200, { 'Idempotent-Replay': 'true' });
      }
      return response(envelope(0, 'success', { deptId: '12', version: 1 }), 200, {
        'idempotent-replay': 'true',
      });
    };

    const created = await createDept(
      { parentId: '1', deptName: '部门A', displayOrder: 1, remark: '' },
      'IDEM-DEPT-API-011',
    );
    const updated = await updateDept(
      '12',
      { parentId: '1', deptName: '部门A', displayOrder: 1, remark: '', version: 0 },
      'IDEM-DEPT-API-012',
    );
    const deleted = await deleteDept('12', 1, 'IDEM-DEPT-API-013');

    expect(created.replay).toBe(true);
    expect(updated.replay).toBe(true);
    expect(deleted.replay).toBe(true);
    expect(deleted.data).toBeNull();
  });

  it('删除部门业务失败保留错误码和 HTTP 状态，网络失败转换为 -1', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(150004, '根部门不可删除', null), 409);
    await expect(deleteDept('1', 0, 'IDEM-DEPT-API-004')).rejects.toMatchObject({
      code: 150004,
      message: '根部门不可删除',
      httpStatus: 409,
    });

    apiClient.defaults.adapter = async () => {
      throw new Error('network down');
    };
    await expect(deleteDept('12', 0, 'IDEM-DEPT-API-005')).rejects.toEqual(
      expect.objectContaining({
        code: -1,
        message: '网络异常，未能完成请求。请检查网络后重试。',
      }),
    );
  });

  it('删除响应 100002 时清理内存令牌并抛出业务异常', async () => {
    setMemoryToken('memory-token');
    apiClient.defaults.adapter = async () =>
      response(envelope(100002, '未认证或凭证已过期', null), 401);

    await expect(deleteDept('12', 0, 'IDEM-DEPT-API-006')).rejects.toBeInstanceOf(SdlcApiError);

    expect(getMemoryToken()).toBeNull();
  });

  it('部门树响应字段缺失时转换为 100500 业务异常', async () => {
    apiClient.defaults.adapter = async () =>
      response(envelope(0, 'success', { depts: [{ deptId: '1' }] }), 200);

    await expect(getDeptTree()).rejects.toMatchObject({ code: 100500 });
  });

  it('新增与编辑未传备注时归一为空串，删除非法参数直接以 100001 拒绝', async () => {
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(envelope(0, 'success', { deptId: '12', version: 1 }), 200);
    };

    await createDept({ parentId: '1', deptName: '部门A', displayOrder: 1 });
    await updateDept('12', { parentId: '1', deptName: '部门A', displayOrder: 1, version: 0 });
    expect(JSON.parse(String(calls[0].data))).toMatchObject({ remark: '' });
    expect(JSON.parse(String(calls[1].data))).toMatchObject({ remark: '' });

    await expect(deleteDept('0', 1, 'IDEM-DEPT-API-007')).rejects.toMatchObject({ code: 100001 });
    await expect(deleteDept('12', -1, 'IDEM-DEPT-API-008')).rejects.toMatchObject({ code: 100001 });
    expect(calls).toHaveLength(2);
  });

  it('删除响应体不是统一信封或状态非 2xx 时映射为 100500', async () => {
    apiClient.defaults.adapter = async () => response({ unexpected: true }, 200);
    await expect(deleteDept('12', 0, 'IDEM-DEPT-API-009')).rejects.toMatchObject({ code: 100500 });

    apiClient.defaults.adapter = async () => response(envelope(0, 'success', null), 500);
    await expect(deleteDept('12', 0, 'IDEM-DEPT-API-010')).rejects.toMatchObject({ code: 100500 });
  });
});
