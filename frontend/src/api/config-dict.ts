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

export type DictEnableStatus = 'ENABLED' | 'DISABLED';

export interface DictTypeItem {
  dictTypeId: string;
  dictCode: string;
  dictName: string;
  enableStatus: DictEnableStatus;
  remark: string;
  version: number;
}

export interface DictTypePage {
  total: number;
  list: DictTypeItem[];
}

export interface DictItemItem {
  dictItemId: string;
  dictTypeId: string;
  itemValue: string;
  itemLabel: string;
  displayOrder: number;
  enableStatus: DictEnableStatus;
  version: number;
}

export interface DictItemPage {
  total: number;
  list: DictItemItem[];
}

export interface EnabledDictItem {
  itemValue: string;
  itemLabel: string;
  displayOrder: number;
}

export interface EnabledDictItemPage {
  total: number;
  list: EnabledDictItem[];
}

export interface DictTypeListQuery {
  dictName?: string;
  dictCode?: string;
  enableStatus?: DictEnableStatus;
  pageNum?: number;
  pageSize?: number;
}

export interface CreateDictTypeRequest {
  dictCode: string;
  dictName: string;
  enableStatus?: DictEnableStatus;
  remark?: string;
}

export interface UpdateDictTypeRequest {
  dictCode?: string;
  dictName: string;
  enableStatus: DictEnableStatus;
  remark?: string;
  version: number;
}

export interface DictItemListQuery {
  itemLabel?: string;
  itemValue?: string;
  pageNum?: number;
  pageSize?: number;
}

export interface CreateDictItemRequest {
  itemValue: string;
  itemLabel: string;
  displayOrder: number;
  enableStatus?: DictEnableStatus;
}

export interface UpdateDictItemRequest {
  itemValue: string;
  itemLabel: string;
  displayOrder: number;
  enableStatus: DictEnableStatus;
  version: number;
}

export interface DictTypeIdVersion {
  dictTypeId: string;
  version: number;
}

export interface DictItemIdVersion {
  dictItemId: string;
  version: number;
}

export interface DictWriteResult<T> {
  data: T;
  replay: boolean;
}

const enableStatusSchema = z.enum(['ENABLED', 'DISABLED']);

export const dictTypeItemSchema = z.object({
  dictTypeId: z.string().min(1),
  dictCode: z.string().min(1).max(64),
  dictName: z.string().min(1).max(128),
  enableStatus: enableStatusSchema,
  remark: z.string().max(500),
  version: z.number().int().nonnegative(),
});

export const dictTypePageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(dictTypeItemSchema),
});

export const dictItemItemSchema = z.object({
  dictItemId: z.string().min(1),
  dictTypeId: z.string().min(1),
  itemValue: z.string().min(1).max(100),
  itemLabel: z.string().min(1).max(128),
  displayOrder: z.number().int().positive(),
  enableStatus: enableStatusSchema,
  version: z.number().int().nonnegative(),
});

export const dictItemPageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(dictItemItemSchema),
});

export const enabledDictItemSchema = z.object({
  itemValue: z.string().min(1),
  itemLabel: z.string().min(1),
  displayOrder: z.number().int().positive(),
});

export const enabledDictItemPageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(enabledDictItemSchema),
});

export const dictTypeIdVersionSchema = z.object({
  dictTypeId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export const dictItemIdVersionSchema = z.object({
  dictItemId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const ID_PATTERN = /^[1-9][0-9]*$/;

interface DictWriteRequestConfig {
  method: 'post' | 'put' | 'delete';
  url: string;
  data?: unknown;
  params?: Record<string, number>;
}

function assertResourceId(id: string): void {
  if (!ID_PATTERN.test(id)) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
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
 * 字典写接口局部请求封装：写入 http.ts 之外的写域内文件，负责注入幂等键、解密统一信封与读取重放响应头。
 */
async function writeDictRequest<T>(
  config: DictWriteRequestConfig,
  dataSchema: z.ZodType<T>,
  allowNullData: boolean,
  idempotencyKey?: string,
): Promise<DictWriteResult<T>> {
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

function normalizeText(value: string | undefined): string | undefined {
  if (value === undefined) {
    return undefined;
  }
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : undefined;
}

export function getDictTypes(query: DictTypeListQuery = {}): Promise<DictTypePage> {
  const params: Record<string, string | number> = {};
  const dictName = normalizeText(query.dictName);
  const dictCode = normalizeText(query.dictCode);
  if (dictName) {
    params.dictName = dictName;
  }
  if (dictCode) {
    params.dictCode = dictCode;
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
  return request<DictTypePage>({ method: 'get', url: '/v1/dict-types', params }, dictTypePageSchema);
}

export async function getDictTypeDetail(dictTypeId: string): Promise<DictTypeItem> {
  assertResourceId(dictTypeId);
  return request<DictTypeItem>({ method: 'get', url: `/v1/dict-types/${dictTypeId}` }, dictTypeItemSchema);
}

export function createDictType(
  payload: CreateDictTypeRequest,
  idempotencyKey?: string,
): Promise<DictWriteResult<DictTypeIdVersion>> {
  return writeDictRequest(
    {
      method: 'post',
      url: '/v1/dict-types',
      data: {
        dictCode: payload.dictCode,
        dictName: payload.dictName,
        enableStatus: payload.enableStatus ?? 'ENABLED',
        remark: payload.remark ?? '',
      },
    },
    dictTypeIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateDictType(
  dictTypeId: string,
  payload: UpdateDictTypeRequest,
  idempotencyKey?: string,
): Promise<DictWriteResult<DictTypeIdVersion>> {
  assertResourceId(dictTypeId);
  const data: Record<string, unknown> = {
    dictName: payload.dictName,
    enableStatus: payload.enableStatus,
    remark: payload.remark ?? '',
    version: payload.version,
  };
  if (payload.dictCode !== undefined) {
    data.dictCode = payload.dictCode;
  }
  return writeDictRequest(
    { method: 'put', url: `/v1/dict-types/${dictTypeId}`, data },
    dictTypeIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function deleteDictType(
  dictTypeId: string,
  version: number,
  idempotencyKey?: string,
): Promise<DictWriteResult<null>> {
  assertResourceId(dictTypeId);
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeDictRequest(
    { method: 'delete', url: `/v1/dict-types/${dictTypeId}`, params: { version } },
    z.null(),
    true,
    idempotencyKey,
  );
}

export async function listDictItems(dictTypeId: string, query: DictItemListQuery = {}): Promise<DictItemPage> {
  assertResourceId(dictTypeId);
  const params: Record<string, string | number> = {};
  const itemLabel = normalizeText(query.itemLabel);
  const itemValue = normalizeText(query.itemValue);
  if (itemLabel) {
    params.itemLabel = itemLabel;
  }
  if (itemValue) {
    params.itemValue = itemValue;
  }
  if (query.pageNum !== undefined) {
    params.pageNum = query.pageNum;
  }
  if (query.pageSize !== undefined) {
    params.pageSize = query.pageSize;
  }
  return request<DictItemPage>(
    { method: 'get', url: `/v1/dict-types/${dictTypeId}/items`, params },
    dictItemPageSchema,
  );
}

export async function createDictItem(
  dictTypeId: string,
  payload: CreateDictItemRequest,
  idempotencyKey?: string,
): Promise<DictWriteResult<DictItemIdVersion>> {
  assertResourceId(dictTypeId);
  return writeDictRequest(
    {
      method: 'post',
      url: `/v1/dict-types/${dictTypeId}/items`,
      data: {
        itemValue: payload.itemValue,
        itemLabel: payload.itemLabel,
        displayOrder: payload.displayOrder,
        enableStatus: payload.enableStatus ?? 'ENABLED',
      },
    },
    dictItemIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateDictItem(
  dictItemId: string,
  payload: UpdateDictItemRequest,
  idempotencyKey?: string,
): Promise<DictWriteResult<DictItemIdVersion>> {
  assertResourceId(dictItemId);
  return writeDictRequest(
    {
      method: 'put',
      url: `/v1/dict-items/${dictItemId}`,
      data: {
        itemValue: payload.itemValue,
        itemLabel: payload.itemLabel,
        displayOrder: payload.displayOrder,
        enableStatus: payload.enableStatus,
        version: payload.version,
      },
    },
    dictItemIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function deleteDictItem(
  dictItemId: string,
  version: number,
  idempotencyKey?: string,
): Promise<DictWriteResult<null>> {
  assertResourceId(dictItemId);
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeDictRequest(
    { method: 'delete', url: `/v1/dict-items/${dictItemId}`, params: { version } },
    z.null(),
    true,
    idempotencyKey,
  );
}

export function getEnabledDictItems(
  dictTypeCode: string,
  query: { pageNum?: number; pageSize?: number } = {},
): Promise<EnabledDictItemPage> {
  const code = dictTypeCode.trim();
  if (!code) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  const params: Record<string, number> = {};
  if (query.pageNum !== undefined) {
    params.pageNum = query.pageNum;
  }
  if (query.pageSize !== undefined) {
    params.pageSize = query.pageSize;
  }
  return request<EnabledDictItemPage>(
    { method: 'get', url: `/v1/dictionaries/${encodeURIComponent(code)}/items`, params },
    enabledDictItemPageSchema,
  );
}
