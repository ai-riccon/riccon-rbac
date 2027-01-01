import { z } from 'zod';

import {
  apiClient,
  createEnvelopeSchema,
  createIdempotencyKey,
  createTraceId,
  getMemoryToken,
  request,
  SdlcApiError,
} from '@/api/http';

export type UserEnableStatus = 'ENABLED' | 'DISABLED';

export interface UserRoleRef {
  roleId: string;
  roleName: string;
}

export interface UserItem {
  userId: string;
  loginAccount: string;
  realName: string;
  deptId: string;
  deptName: string;
  roles: UserRoleRef[];
  enableStatus: UserEnableStatus;
  isInitialAdmin: boolean;
  version: number;
  createTime: string;
  updateTime: string;
}

export interface UserPage {
  total: number;
  list: UserItem[];
}

export interface UserListQuery {
  loginAccount?: string;
  realName?: string;
  deptId?: string;
  enableStatus?: UserEnableStatus;
  pageNum?: number;
  pageSize?: number;
}

export interface CreateUserRequest {
  loginAccount: string;
  realName: string;
  deptId: string;
  roleIds?: string[];
  initialPassword: string;
}

export interface UpdateUserRequest {
  loginAccount?: string;
  realName: string;
  deptId: string;
  roleIds: string[];
  enableStatus: UserEnableStatus;
  version: number;
}

export interface UpdateUserStatusRequest {
  enableStatus: UserEnableStatus;
  version: number;
}

export interface ResetUserPasswordRequest {
  newPassword: string;
  version: number;
}

export interface UserIdVersion {
  userId: string;
  version: number;
}

export interface UserStatusResult {
  userId: string;
  enableStatus: UserEnableStatus;
  version: number;
}

export interface UserFullInfo {
  userId: string;
  loginAccount: string;
  realName: string;
}

export interface UserWriteResult<T> {
  data: T;
  replay: boolean;
}

const enableStatusSchema = z.enum(['ENABLED', 'DISABLED']);

export const userRoleRefSchema = z.object({
  roleId: z.string().min(1),
  roleName: z.string(),
});

export const userItemSchema = z.object({
  userId: z.string().min(1),
  loginAccount: z.string(),
  realName: z.string(),
  deptId: z.string(),
  deptName: z.string(),
  roles: z.array(userRoleRefSchema),
  enableStatus: enableStatusSchema,
  isInitialAdmin: z.boolean(),
  version: z.number().int().nonnegative(),
  createTime: z.string(),
  updateTime: z.string(),
});

export const userPageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(userItemSchema),
});

export const userIdVersionSchema = z.object({
  userId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export const userStatusResultSchema = z.object({
  userId: z.string().min(1),
  enableStatus: enableStatusSchema,
  version: z.number().int().nonnegative(),
});

export const userFullInfoSchema = z.object({
  userId: z.string().min(1),
  loginAccount: z.string(),
  realName: z.string(),
});

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const REPLAY_HEADER = 'Idempotent-Replay';

export function getUsers(query: UserListQuery = {}): Promise<UserPage> {
  const params: Record<string, string | number> = {};
  if (query.loginAccount && query.loginAccount.trim()) {
    params.loginAccount = query.loginAccount.trim();
  }
  if (query.realName && query.realName.trim()) {
    params.realName = query.realName.trim();
  }
  if (query.deptId && query.deptId.trim()) {
    params.deptId = query.deptId.trim();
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
  return request<UserPage>({ method: 'get', url: '/v1/users', params }, userPageSchema);
}

export function getUserDetail(userId: string): Promise<UserItem> {
  return request<UserItem>({ method: 'get', url: `/v1/users/${encodeURIComponent(userId)}` }, userItemSchema);
}

function readResponseHeader(headers: unknown, name: string): string | null {
  if (!headers || typeof headers !== 'object') {
    return null;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers as Record<string, unknown>)) {
    if (key.toLowerCase() === lower) {
      if (Array.isArray(value)) {
        return value.length > 0 ? String(value[0]) : null;
      }
      return value === undefined || value === null ? null : String(value);
    }
  }
  return null;
}

interface UserRequestConfig {
  method: 'post' | 'put' | 'delete';
  url: string;
  data?: unknown;
  params?: Record<string, string | number>;
  idempotent: boolean;
}

async function sendUserRequest<T>(
  config: UserRequestConfig,
  dataSchema: z.ZodType<T>,
  allowNullData: boolean,
  idempotencyKey?: string,
): Promise<UserWriteResult<T | null>> {
  const traceId = createTraceId();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'X-Trace-Id': traceId,
  };
  if (config.idempotent) {
    headers[IDEMPOTENCY_HEADER] = idempotencyKey ?? createIdempotencyKey();
  }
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
    throw new SdlcApiError({ code: -1, message: NETWORK_ERROR_MESSAGE, httpStatus: 0, traceId });
  }
  const envelopeSchema = createEnvelopeSchema(allowNullData ? dataSchema.nullable() : dataSchema);
  const parsed = envelopeSchema.safeParse(response.data);
  if (!parsed.success) {
    throw new SdlcApiError({ code: 100500, message: INTERNAL_ERROR_MESSAGE, httpStatus: response.status || 500, traceId });
  }
  const envelope = parsed.data;
  if (envelope.code !== 0) {
    throw new SdlcApiError({
      code: envelope.code,
      message: envelope.message || '业务处理失败',
      httpStatus: response.status || 500,
      traceId: envelope.traceId,
      causePayload: envelope.data,
    });
  }
  const replay = readResponseHeader(response.headers, REPLAY_HEADER) === 'true';
  return { data: envelope.data as T | null, replay };
}

export async function createUser(
  payload: CreateUserRequest,
  idempotencyKey?: string,
): Promise<UserWriteResult<UserIdVersion>> {
  const body = {
    loginAccount: payload.loginAccount,
    realName: payload.realName,
    deptId: payload.deptId,
    roleIds: payload.roleIds ?? [],
    initialPassword: payload.initialPassword,
  };
  const result = await sendUserRequest(
    { method: 'post', url: '/v1/users', data: body, idempotent: true },
    userIdVersionSchema,
    false,
    idempotencyKey,
  );
  return { data: result.data as UserIdVersion, replay: result.replay };
}

export async function updateUser(
  userId: string,
  payload: UpdateUserRequest,
  idempotencyKey?: string,
): Promise<UserWriteResult<UserIdVersion>> {
  const body: Record<string, unknown> = {
    realName: payload.realName,
    deptId: payload.deptId,
    roleIds: payload.roleIds,
    enableStatus: payload.enableStatus,
    version: payload.version,
  };
  if (payload.loginAccount !== undefined) {
    body.loginAccount = payload.loginAccount;
  }
  const result = await sendUserRequest(
    { method: 'put', url: `/v1/users/${encodeURIComponent(userId)}`, data: body, idempotent: true },
    userIdVersionSchema,
    false,
    idempotencyKey,
  );
  return { data: result.data as UserIdVersion, replay: result.replay };
}

export async function updateUserStatus(
  userId: string,
  payload: UpdateUserStatusRequest,
  idempotencyKey?: string,
): Promise<UserWriteResult<UserStatusResult>> {
  const result = await sendUserRequest(
    {
      method: 'put',
      url: `/v1/users/${encodeURIComponent(userId)}/status`,
      data: { enableStatus: payload.enableStatus, version: payload.version },
      idempotent: true,
    },
    userStatusResultSchema,
    false,
    idempotencyKey,
  );
  return { data: result.data as UserStatusResult, replay: result.replay };
}

export async function resetUserPassword(
  userId: string,
  payload: ResetUserPasswordRequest,
  idempotencyKey?: string,
): Promise<UserWriteResult<UserIdVersion>> {
  const result = await sendUserRequest(
    {
      method: 'post',
      url: `/v1/users/${encodeURIComponent(userId)}/password-reset`,
      data: { newPassword: payload.newPassword, version: payload.version },
      idempotent: true,
    },
    userIdVersionSchema,
    false,
    idempotencyKey,
  );
  return { data: result.data as UserIdVersion, replay: result.replay };
}

export async function deleteUser(
  userId: string,
  version: number,
  idempotencyKey?: string,
): Promise<UserWriteResult<null>> {
  const result = await sendUserRequest(
    {
      method: 'delete',
      url: `/v1/users/${encodeURIComponent(userId)}`,
      params: { version },
      idempotent: true,
    },
    z.null(),
    true,
    idempotencyKey,
  );
  return { data: null, replay: result.replay };
}

export async function getUserFullInfo(userId: string): Promise<UserFullInfo> {
  const result = await sendUserRequest<UserFullInfo>(
    {
      method: 'post',
      url: `/v1/users/${encodeURIComponent(userId)}/full-info`,
      idempotent: false,
    },
    userFullInfoSchema,
    false,
  );
  return result.data as UserFullInfo;
}
