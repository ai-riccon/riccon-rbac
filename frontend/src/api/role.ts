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

export type RoleEnableStatus = 'ENABLED' | 'DISABLED';
export type DataScopeType = 'ALL' | 'DEPT_AND_CHILDREN' | 'DEPT' | 'SELF' | 'CUSTOM';
export type RoleMenuType = 'MENU' | 'BUTTON';

export interface RolePermissionItem {
  menuId: string;
  parentId: string;
  menuName: string;
  menuType: RoleMenuType;
  permissionCode: string;
}

export interface RoleItem {
  roleId: string;
  roleName: string;
  roleCode: string;
  enableStatus: RoleEnableStatus;
  dataScopeType: DataScopeType;
  customDeptIds: string[];
  remark: string;
  isBuiltin: boolean;
  userCount: number;
  version: number;
}

export interface RoleDetail extends RoleItem {
  permissionItems: RolePermissionItem[];
}

export interface RolePage {
  total: number;
  list: RoleItem[];
}

export interface RoleListQuery {
  roleName?: string;
  roleCode?: string;
  enableStatus?: RoleEnableStatus;
  pageNum?: number;
  pageSize?: number;
}

export interface CreateRoleRequest {
  roleName: string;
  roleCode: string;
  enableStatus?: RoleEnableStatus;
  dataScopeType?: DataScopeType;
  customDeptIds?: string[];
  remark?: string;
  menuIds?: string[];
}

export interface UpdateRoleRequest {
  roleName: string;
  roleCode?: string;
  remark?: string;
  version: number;
}

export interface AssignRoleMenusRequest {
  menuIds: string[];
  version: number;
}

export interface UpdateRoleDataScopeRequest {
  dataScopeType: DataScopeType;
  customDeptIds?: string[];
  version: number;
}

export interface UpdateRoleStatusRequest {
  enableStatus: RoleEnableStatus;
  version: number;
}

export interface RoleIdVersion {
  roleId: string;
  version: number;
}

export interface RoleDataScopeResult {
  roleId: string;
  dataScopeType: DataScopeType;
  customDeptIds: string[];
  version: number;
}

export interface RoleStatusResult {
  roleId: string;
  enableStatus: RoleEnableStatus;
  version: number;
}

export interface RoleWriteResult<T> {
  data: T;
  replay: boolean;
}

const dataScopeTypeSchema = z.enum(['ALL', 'DEPT_AND_CHILDREN', 'DEPT', 'SELF', 'CUSTOM']);
const enableStatusSchema = z.enum(['ENABLED', 'DISABLED']);

export const roleItemSchema = z.object({
  roleId: z.string().min(1),
  roleName: z.string().max(64),
  roleCode: z.string().max(64),
  enableStatus: enableStatusSchema,
  dataScopeType: dataScopeTypeSchema,
  customDeptIds: z.array(z.string().min(1)),
  remark: z.string().max(500),
  isBuiltin: z.boolean(),
  userCount: z.number().int().nonnegative(),
  version: z.number().int().nonnegative(),
});

export const rolePermissionItemSchema = z.object({
  menuId: z.string().min(1),
  parentId: z.string().min(1),
  menuName: z.string().min(1),
  menuType: z.enum(['MENU', 'BUTTON']),
  permissionCode: z.string(),
});

export const roleDetailSchema = roleItemSchema.extend({
  permissionItems: z.array(rolePermissionItemSchema),
});

export const rolePageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(roleItemSchema),
});

export const roleIdVersionSchema = z.object({
  roleId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export const roleDataScopeResultSchema = z.object({
  roleId: z.string().min(1),
  dataScopeType: dataScopeTypeSchema,
  customDeptIds: z.array(z.string().min(1)),
  version: z.number().int().nonnegative(),
});

export const roleStatusResultSchema = z.object({
  roleId: z.string().min(1),
  enableStatus: enableStatusSchema,
  version: z.number().int().nonnegative(),
});

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const ROLE_ID_PATTERN = /^[1-9][0-9]*$/;

interface RoleWriteRequestConfig {
  method: 'post' | 'put' | 'delete';
  url: string;
  data?: unknown;
  params?: Record<string, number>;
}

function assertRoleId(roleId: string): void {
  if (!ROLE_ID_PATTERN.test(roleId)) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
}

function normalizeCreateRequest(payload: CreateRoleRequest): Record<string, unknown> {
  return {
    roleName: payload.roleName,
    roleCode: payload.roleCode,
    enableStatus: payload.enableStatus ?? 'ENABLED',
    dataScopeType: payload.dataScopeType ?? 'SELF',
    customDeptIds: payload.customDeptIds ?? [],
    remark: payload.remark ?? '',
    menuIds: payload.menuIds ?? [],
  };
}

function normalizeUpdateRequest(payload: UpdateRoleRequest): Record<string, unknown> {
  return {
    roleName: payload.roleName,
    remark: payload.remark ?? '',
    version: payload.version,
  };
}

function normalizeDataScopeRequest(payload: UpdateRoleDataScopeRequest): Record<string, unknown> {
  const customDeptIds = payload.dataScopeType === 'CUSTOM' ? (payload.customDeptIds ?? []) : [];
  return {
    dataScopeType: payload.dataScopeType,
    customDeptIds,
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
 * 角色写接口局部请求封装：http.ts 不在本任务 write_scope，局部复用其导出件并读取
 * Idempotent-Replay 响应头与允许 DELETE 成功 data=null。
 */
async function writeRoleRequest<T>(
  config: RoleWriteRequestConfig,
  dataSchema: z.ZodType<T>,
  allowNullData: boolean,
  idempotencyKey?: string,
): Promise<RoleWriteResult<T>> {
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

export function getRoles(query: RoleListQuery = {}): Promise<RolePage> {
  const params: Record<string, string | number> = {};
  if (query.roleName) {
    params.roleName = query.roleName;
  }
  if (query.roleCode) {
    params.roleCode = query.roleCode;
  }
  if (query.enableStatus) {
    params.enableStatus = query.enableStatus;
  }
  if (query.pageNum !== undefined) {
    params.pageNum = query.pageNum;
  }
  if (query.pageSize !== undefined) {
    params.pageSize = query.pageSize;
  }
  return request<RolePage>({ method: 'get', url: '/v1/roles', params }, rolePageSchema);
}

export async function getRoleDetail(roleId: string): Promise<RoleDetail> {
  assertRoleId(roleId);
  return request<RoleDetail>({ method: 'get', url: `/v1/roles/${roleId}` }, roleDetailSchema);
}

export function createRole(
  payload: CreateRoleRequest,
  idempotencyKey?: string,
): Promise<RoleWriteResult<RoleIdVersion>> {
  return writeRoleRequest(
    { method: 'post', url: '/v1/roles', data: normalizeCreateRequest(payload) },
    roleIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateRole(
  roleId: string,
  payload: UpdateRoleRequest,
  idempotencyKey?: string,
): Promise<RoleWriteResult<RoleIdVersion>> {
  assertRoleId(roleId);
  return writeRoleRequest(
    { method: 'put', url: `/v1/roles/${roleId}`, data: normalizeUpdateRequest(payload) },
    roleIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function assignRoleMenus(
  roleId: string,
  payload: AssignRoleMenusRequest,
  idempotencyKey?: string,
): Promise<RoleWriteResult<RoleIdVersion>> {
  assertRoleId(roleId);
  return writeRoleRequest(
    {
      method: 'put',
      url: `/v1/roles/${roleId}/menus`,
      data: { menuIds: payload.menuIds, version: payload.version },
    },
    roleIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateRoleDataScope(
  roleId: string,
  payload: UpdateRoleDataScopeRequest,
  idempotencyKey?: string,
): Promise<RoleWriteResult<RoleDataScopeResult>> {
  assertRoleId(roleId);
  return writeRoleRequest(
    {
      method: 'put',
      url: `/v1/roles/${roleId}/data-scope`,
      data: normalizeDataScopeRequest(payload),
    },
    roleDataScopeResultSchema,
    false,
    idempotencyKey,
  );
}

export async function updateRoleStatus(
  roleId: string,
  payload: UpdateRoleStatusRequest,
  idempotencyKey?: string,
): Promise<RoleWriteResult<RoleStatusResult>> {
  assertRoleId(roleId);
  return writeRoleRequest(
    {
      method: 'put',
      url: `/v1/roles/${roleId}/status`,
      data: { enableStatus: payload.enableStatus, version: payload.version },
    },
    roleStatusResultSchema,
    false,
    idempotencyKey,
  );
}

export async function deleteRole(
  roleId: string,
  version: number,
  idempotencyKey?: string,
): Promise<RoleWriteResult<null>> {
  assertRoleId(roleId);
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeRoleRequest(
    { method: 'delete', url: `/v1/roles/${roleId}`, params: { version } },
    z.null(),
    true,
    idempotencyKey,
  );
}
