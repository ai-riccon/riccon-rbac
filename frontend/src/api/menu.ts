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

export type MenuType = 'DIRECTORY' | 'MENU' | 'BUTTON';
export type MenuEnableStatus = 'ENABLED' | 'DISABLED';

export interface MenuTreeNode {
  menuId: string;
  parentId: string;
  menuName: string;
  menuType: MenuType;
  permissionCode: string | null;
  displayOrder: number;
  enableStatus: MenuEnableStatus;
  version: number;
  createTime: string;
  children: MenuTreeNode[];
}

export const menuTreeNodeSchema: z.ZodType<MenuTreeNode> = z.lazy(() =>
  z.object({
    menuId: z.string().min(1),
    parentId: z.string().min(1),
    menuName: z.string().min(1),
    menuType: z.enum(['DIRECTORY', 'MENU', 'BUTTON']),
    permissionCode: z.string().max(100).nullable(),
    displayOrder: z.number().int().positive(),
    enableStatus: z.enum(['ENABLED', 'DISABLED']),
    version: z.number().int().nonnegative(),
    createTime: z.string().min(1),
    children: z.array(menuTreeNodeSchema),
  }),
);

export const menuTreeResultSchema = z.object({
  menus: z.array(menuTreeNodeSchema),
});

export type MenuTreeResult = z.infer<typeof menuTreeResultSchema>;

export const menuIdVersionSchema = z.object({
  menuId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export type MenuIdVersion = z.infer<typeof menuIdVersionSchema>;

export const menuStatusResultSchema = z.object({
  menuId: z.string().min(1),
  enableStatus: z.enum(['ENABLED', 'DISABLED']),
  version: z.number().int().nonnegative(),
});

export type MenuStatusResult = z.infer<typeof menuStatusResultSchema>;

export const deleteMenuResultSchema = z.object({
  affectedRoleCount: z.number().int().nonnegative(),
});

export type DeleteMenuResult = z.infer<typeof deleteMenuResultSchema>;

export interface CreateMenuRequest {
  parentId: string;
  menuName: string;
  menuType: MenuType;
  permissionCode: string | null;
  displayOrder: number;
  enableStatus?: MenuEnableStatus;
}

export interface UpdateMenuRequest {
  parentId: string;
  menuName: string;
  menuType: MenuType;
  permissionCode: string | null;
  displayOrder: number;
  enableStatus: MenuEnableStatus;
  version: number;
}

export interface UpdateMenuStatusRequest {
  enableStatus: MenuEnableStatus;
  version: number;
}

export interface MenuWriteResult<T> {
  data: T;
  replay: boolean;
}

interface MenuWriteRequestConfig {
  method: 'post' | 'put' | 'delete';
  url: string;
  data?: unknown;
  params?: Record<string, number>;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const MENU_ID_PATTERN = /^[1-9][0-9]*$/;

function normalizeCreateRequest(payload: CreateMenuRequest): Record<string, unknown> {
  const body: Record<string, unknown> = {
    parentId: payload.parentId,
    menuName: payload.menuName,
    menuType: payload.menuType,
    permissionCode: payload.permissionCode ?? null,
    displayOrder: payload.displayOrder,
  };
  if (payload.enableStatus !== undefined) {
    body.enableStatus = payload.enableStatus;
  }
  return body;
}

function normalizeUpdateRequest(payload: UpdateMenuRequest): Record<string, unknown> {
  return {
    parentId: payload.parentId,
    menuName: payload.menuName,
    menuType: payload.menuType,
    permissionCode: payload.permissionCode ?? null,
    displayOrder: payload.displayOrder,
    enableStatus: payload.enableStatus,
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
 * 菜单写接口共享请求封装：复用 http.ts 导出件并读取 Idempotent-Replay 响应头。
 * 共享 http.ts 不在本任务 write_scope，故在菜单 API 模块内局部封装写请求。
 */
async function writeMenuRequest<T>(
  config: MenuWriteRequestConfig,
  dataSchema: z.ZodType<T>,
  idempotencyKey?: string,
): Promise<MenuWriteResult<T>> {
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
  if (response.status < 200 || response.status >= 300 || data === null) {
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
 * 查询菜单树（API-RBAC-004-01），响应节点按层级嵌套并做 Zod 边界校验。
 */
export function getMenuTree(): Promise<MenuTreeResult> {
  return request<MenuTreeResult>(
    {
      method: 'get',
      url: '/v1/menus',
    },
    menuTreeResultSchema,
  );
}

/**
 * 新增菜单节点（API-RBAC-004-02），字段按 camelCase 原样直通并返回是否幂等重放。
 */
export function createMenu(
  payload: CreateMenuRequest,
  idempotencyKey?: string,
): Promise<MenuWriteResult<MenuIdVersion>> {
  return writeMenuRequest(
    {
      method: 'post',
      url: '/v1/menus',
      data: normalizeCreateRequest(payload),
    },
    menuIdVersionSchema,
    idempotencyKey,
  );
}

/**
 * 编辑菜单节点（API-RBAC-004-03），提交完整字段与乐观锁 version 并返回是否幂等重放。
 */
export function updateMenu(
  menuId: string,
  payload: UpdateMenuRequest,
  idempotencyKey?: string,
): Promise<MenuWriteResult<MenuIdVersion>> {
  return writeMenuRequest(
    {
      method: 'put',
      url: `/v1/menus/${menuId}`,
      data: normalizeUpdateRequest(payload),
    },
    menuIdVersionSchema,
    idempotencyKey,
  );
}

/**
 * 启用或停用菜单节点（API-RBAC-004-04），提交目标状态与乐观锁 version 并返回是否幂等重放。
 */
export function updateMenuStatus(
  menuId: string,
  payload: UpdateMenuStatusRequest,
  idempotencyKey?: string,
): Promise<MenuWriteResult<MenuStatusResult>> {
  return writeMenuRequest(
    {
      method: 'put',
      url: `/v1/menus/${menuId}/status`,
      data: {
        enableStatus: payload.enableStatus,
        version: payload.version,
      },
    },
    menuStatusResultSchema,
    idempotencyKey,
  );
}

/**
 * 删除菜单节点（API-RBAC-004-05），携带 version 查询参数并返回受影响角色数及是否幂等重放。
 */
export async function deleteMenu(
  menuId: string,
  version: number,
  idempotencyKey?: string,
): Promise<MenuWriteResult<DeleteMenuResult>> {
  if (!MENU_ID_PATTERN.test(menuId)) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeMenuRequest(
    {
      method: 'delete',
      url: `/v1/menus/${menuId}`,
      params: { version },
    },
    deleteMenuResultSchema,
    idempotencyKey,
  );
}
