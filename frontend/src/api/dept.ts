import { z } from 'zod';

import {
  apiClient,
  clearMemoryToken,
  createEnvelopeSchema,
  createIdempotencyKey,
  createTraceId,
  getMemoryToken,
  request,
  SdlcApiError,
  unwrapEnvelope,
} from '@/api/http';

export interface DeptTreeNode {
  deptId: string;
  parentId: string;
  deptName: string;
  displayOrder: number;
  remark: string;
  isRoot: boolean;
  version: number;
  createTime: string;
  children: DeptTreeNode[];
}

export const deptTreeNodeSchema: z.ZodType<DeptTreeNode> = z.lazy(() =>
  z.object({
    deptId: z.string().min(1),
    parentId: z.string().min(1),
    deptName: z.string(),
    displayOrder: z.number().int().positive(),
    remark: z.string(),
    isRoot: z.boolean(),
    version: z.number().int().nonnegative(),
    createTime: z.string().min(1),
    children: z.array(deptTreeNodeSchema),
  }),
);

export const deptTreeResultSchema = z.object({
  depts: z.array(deptTreeNodeSchema),
});

export type DeptTreeResult = z.infer<typeof deptTreeResultSchema>;

export const deptIdVersionSchema = z.object({
  deptId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export type DeptIdVersion = z.infer<typeof deptIdVersionSchema>;

export interface CreateDeptRequest {
  parentId: string;
  deptName: string;
  displayOrder: number;
  remark?: string;
}

export interface UpdateDeptRequest {
  parentId: string;
  deptName: string;
  displayOrder: number;
  remark?: string;
  version: number;
}

export interface DeptWriteResult<T> {
  data: T;
  replay: boolean;
}

interface DeptWriteRequestConfig {
  method: 'post' | 'put' | 'delete';
  url: string;
  data?: unknown;
  params?: Record<string, number>;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const NULL_DATA_SCHEMA = z.null();

function normalizeCreateRequest(payload: CreateDeptRequest): Required<CreateDeptRequest> {
  return {
    parentId: payload.parentId,
    deptName: payload.deptName,
    displayOrder: payload.displayOrder,
    remark: payload.remark ?? '',
  };
}

function normalizeUpdateRequest(payload: UpdateDeptRequest): Required<UpdateDeptRequest> {
  return {
    parentId: payload.parentId,
    deptName: payload.deptName,
    displayOrder: payload.displayOrder,
    remark: payload.remark ?? '',
    version: payload.version,
  };
}

function readResponseHeader(headers: unknown, name: string): string | null {
  if (!headers || typeof headers !== 'object') {
    return null;
  }
  const candidate = headers as { get?: (headerName: string) => unknown };
  if (typeof candidate.get === 'function') {
    const value = candidate.get(name);
    return value === undefined || value === null ? null : String(value);
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers as Record<string, unknown>)) {
    if (key.toLowerCase() === lower) {
      return value === undefined || value === null ? null : String(value);
    }
  }
  return null;
}

/**
 * 部门写接口共享请求封装：复用 http.ts 导出件并读取 Idempotent-Replay 响应头与 data=null 成功响应。
 * 共享 http.ts 的 request() 不返回响应头且拒绝 data=null，且 http.ts 不在本任务 write_scope。
 */
async function writeDeptRequest<T>(
  config: DeptWriteRequestConfig,
  dataSchema: z.ZodType<T>,
  allowNullData: boolean,
  idempotencyKey?: string,
): Promise<DeptWriteResult<T>> {
  const traceId = createTraceId();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'X-Trace-Id': traceId,
    [IDEMPOTENCY_HEADER]: idempotencyKey ?? createIdempotencyKey(),
  };
  const token = getMemoryToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  let response;
  try {
    response = await apiClient.request({
      method: config.method,
      url: config.url,
      data: config.data,
      params: config.params,
      headers,
      validateStatus: () => true,
    });
  } catch {
    throw new SdlcApiError({
      code: -1,
      message: NETWORK_ERROR_MESSAGE,
      httpStatus: 0,
      traceId,
    });
  }
  const envelopeSchema = createEnvelopeSchema(dataSchema);
  const parsed = envelopeSchema.safeParse(response.data);
  if (!parsed.success) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: response.status || 500,
      traceId,
    });
  }
  const envelope = parsed.data;
  if (envelope.code !== 0) {
    const apiError = new SdlcApiError({
      code: envelope.code,
      message: envelope.message || '业务处理失败',
      httpStatus: response.status || 500,
      traceId: envelope.traceId,
      causePayload: envelope.data,
    });
    if (envelope.code === 100002) {
      clearMemoryToken();
    }
    throw apiError;
  }
  const data = unwrapEnvelope(envelopeSchema, envelope, response.status);
  if (response.status < 200 || response.status >= 300 || (data === null && !allowNullData)) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: response.status || 500,
      traceId: envelope.traceId,
    });
  }
  return {
    data: data as T,
    replay: readResponseHeader(response.headers, REPLAY_HEADER) === 'true',
  };
}

/**
 * 查询部门树（API-RBAC-005-01），响应节点按层级嵌套并做 Zod 边界校验。
 */
export function getDeptTree(): Promise<DeptTreeResult> {
  return request<DeptTreeResult>(
    {
      method: 'get',
      url: '/v1/depts',
    },
    deptTreeResultSchema,
  );
}

/**
 * 新增部门（API-RBAC-005-02），字段按 camelCase 原样直通并返回是否幂等重放。
 */
export function createDept(
  payload: CreateDeptRequest,
  idempotencyKey?: string,
): Promise<DeptWriteResult<DeptIdVersion>> {
  return writeDeptRequest(
    {
      method: 'post',
      url: '/v1/depts',
      data: normalizeCreateRequest(payload),
    },
    deptIdVersionSchema,
    false,
    idempotencyKey,
  );
}

/**
 * 编辑部门（API-RBAC-005-03），提交完整字段与乐观锁 version 并返回是否幂等重放。
 */
export function updateDept(
  deptId: string,
  payload: UpdateDeptRequest,
  idempotencyKey?: string,
): Promise<DeptWriteResult<DeptIdVersion>> {
  return writeDeptRequest(
    {
      method: 'put',
      url: `/v1/depts/${deptId}`,
      data: normalizeUpdateRequest(payload),
    },
    deptIdVersionSchema,
    false,
    idempotencyKey,
  );
}

/**
 * 删除部门（API-RBAC-005-04），成功返回 data=null 并透出是否幂等重放。
 */
export async function deleteDept(
  deptId: string,
  version: number,
  idempotencyKey?: string,
): Promise<DeptWriteResult<null>> {
  if (!/^[1-9][0-9]*$/.test(deptId)) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeDeptRequest(
    {
      method: 'delete',
      url: `/v1/depts/${deptId}`,
      params: { version },
    },
    NULL_DATA_SCHEMA,
    true,
    idempotencyKey,
  );
}
