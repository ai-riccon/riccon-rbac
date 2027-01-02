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

export type ParamEnableStatus = 'ENABLED' | 'DISABLED';

export interface ParamItem {
  paramId: string;
  paramCode: string;
  paramName: string;
  paramValue: string;
  enableStatus: ParamEnableStatus;
  remark: string;
  version: number;
}

export interface ParamPage {
  total: number;
  list: ParamItem[];
}

export interface ParamValueResult {
  paramCode: string;
  paramName: string;
  paramValue: string;
}

export interface ParamListQuery {
  paramName?: string;
  paramCode?: string;
  enableStatus?: ParamEnableStatus;
  pageNum?: number;
  pageSize?: number;
}

export interface CreateParamRequest {
  paramCode: string;
  paramName: string;
  paramValue: string;
  enableStatus?: ParamEnableStatus;
  remark?: string;
}

export interface UpdateParamRequest {
  paramCode?: string;
  paramName: string;
  paramValue: string;
  remark?: string;
  version: number;
}

export interface UpdateParamStatusRequest {
  enableStatus: ParamEnableStatus;
  version: number;
}

export interface ParamIdVersion {
  paramId: string;
  version: number;
}

export interface ParamStatusResult {
  paramId: string;
  enableStatus: ParamEnableStatus;
  version: number;
}

export interface ParamWriteResult<T> {
  data: T;
  replay: boolean;
}

const enableStatusSchema = z.enum(['ENABLED', 'DISABLED']);

export const paramItemSchema = z.object({
  paramId: z.string().min(1),
  paramCode: z.string().min(1).max(100),
  paramName: z.string().min(1).max(128),
  paramValue: z.string().min(1).max(2000),
  enableStatus: enableStatusSchema,
  remark: z.string().max(500),
  version: z.number().int().nonnegative(),
});

export const paramPageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(paramItemSchema),
});

export const paramValueResultSchema = z.object({
  paramCode: z.string().min(1).max(100),
  paramName: z.string().min(1).max(128),
  paramValue: z.string().min(1).max(2000),
});

export const paramIdVersionSchema = z.object({
  paramId: z.string().min(1),
  version: z.number().int().nonnegative(),
});

export const paramStatusResultSchema = z.object({
  paramId: z.string().min(1),
  enableStatus: enableStatusSchema,
  version: z.number().int().nonnegative(),
});

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const ID_PATTERN = /^[1-9][0-9]*$/;

interface ParamWriteRequestConfig {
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
 * 参数写接口局部请求封装：注入幂等键、解包统一信封并读取重放响应头，保持 camelCase 字段直通。
 */
async function writeParamRequest<T>(
  config: ParamWriteRequestConfig,
  dataSchema: z.ZodType<T>,
  allowNullData: boolean,
  idempotencyKey?: string,
): Promise<ParamWriteResult<T>> {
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

export function listParams(query: ParamListQuery = {}): Promise<ParamPage> {
  const params: Record<string, string | number> = {};
  const paramName = normalizeText(query.paramName);
  const paramCode = normalizeText(query.paramCode);
  if (paramName) {
    params.paramName = paramName;
  }
  if (paramCode) {
    params.paramCode = paramCode;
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
  return request<ParamPage>({ method: 'get', url: '/v1/params', params }, paramPageSchema);
}

export async function getParamDetail(paramId: string): Promise<ParamItem> {
  assertResourceId(paramId);
  return request<ParamItem>({ method: 'get', url: `/v1/params/${paramId}` }, paramItemSchema);
}

export function createParam(
  payload: CreateParamRequest,
  idempotencyKey?: string,
): Promise<ParamWriteResult<ParamIdVersion>> {
  return writeParamRequest(
    {
      method: 'post',
      url: '/v1/params',
      data: {
        paramCode: payload.paramCode,
        paramName: payload.paramName,
        paramValue: payload.paramValue,
        enableStatus: payload.enableStatus ?? 'ENABLED',
        remark: payload.remark ?? '',
      },
    },
    paramIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateParam(
  paramId: string,
  payload: UpdateParamRequest,
  idempotencyKey?: string,
): Promise<ParamWriteResult<ParamIdVersion>> {
  assertResourceId(paramId);
  const data: Record<string, unknown> = {
    paramName: payload.paramName,
    paramValue: payload.paramValue,
    remark: payload.remark ?? '',
    version: payload.version,
  };
  if (payload.paramCode !== undefined) {
    data.paramCode = payload.paramCode;
  }
  return writeParamRequest(
    { method: 'put', url: `/v1/params/${paramId}`, data },
    paramIdVersionSchema,
    false,
    idempotencyKey,
  );
}

export async function updateParamStatus(
  paramId: string,
  payload: UpdateParamStatusRequest,
  idempotencyKey?: string,
): Promise<ParamWriteResult<ParamStatusResult>> {
  assertResourceId(paramId);
  return writeParamRequest(
    {
      method: 'put',
      url: `/v1/params/${paramId}/status`,
      data: { enableStatus: payload.enableStatus, version: payload.version },
    },
    paramStatusResultSchema,
    false,
    idempotencyKey,
  );
}

export async function deleteParam(
  paramId: string,
  version: number,
  idempotencyKey?: string,
): Promise<ParamWriteResult<null>> {
  assertResourceId(paramId);
  if (!Number.isInteger(version) || version < 0) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return writeParamRequest(
    { method: 'delete', url: `/v1/params/${paramId}`, params: { version } },
    z.null(),
    true,
    idempotencyKey,
  );
}

export async function getParamByCode(paramCode: string): Promise<ParamValueResult> {
  const code = paramCode.trim();
  if (!code) {
    throw new SdlcApiError(100001, '请求参数不合法', '', 400);
  }
  return request<ParamValueResult>(
    { method: 'get', url: `/v1/params/by-code/${encodeURIComponent(code)}` },
    paramValueResultSchema,
  );
}
