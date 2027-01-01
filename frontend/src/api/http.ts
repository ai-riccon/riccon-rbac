/// <reference types="vite/client" />
import axios, { type AxiosRequestConfig, type AxiosResponse } from 'axios';
import { z } from 'zod';

export const DEFAULT_HTTP_TIMEOUT_MS = 15000;

/**
 * 解析请求超时配置（毫秒），通过环境变量 VITE_API_TIMEOUT_MS 管理，非法值回退默认值。
 */
export function resolveTimeoutMs(raw: unknown): number {
  const value = typeof raw === 'number' ? raw : Number(raw);
  if (Number.isFinite(value) && value > 0) {
    return value;
  }
  return DEFAULT_HTTP_TIMEOUT_MS;
}

export const HTTP_TIMEOUT_MS = resolveTimeoutMs(import.meta.env.VITE_API_TIMEOUT_MS);

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';

/**
 * 与 contracts/api/contract.json errorCode.standardCodes 一致的标准错误码表。
 */
export const SDLC_STANDARD_CODES = {
  [0]: { symbol: 'OK', httpStatus: 200, message: 'success' },
  [100001]: { symbol: 'COMMON_INVALID_PARAM', httpStatus: 400, message: '请求参数不合法' },
  [100002]: { symbol: 'COMMON_UNAUTHORIZED', httpStatus: 401, message: '未认证或凭证已过期' },
  [100003]: { symbol: 'COMMON_FORBIDDEN', httpStatus: 403, message: '无操作权限' },
  [100004]: { symbol: 'COMMON_NOT_FOUND', httpStatus: 404, message: '资源不存在' },
  [100005]: { symbol: 'COMMON_CONFLICT', httpStatus: 409, message: '资源状态冲突' },
  [100006]: { symbol: 'COMMON_IDEMPOTENCY_KEY_MISMATCH', httpStatus: 409, message: '幂等键对应请求参数不一致' },
  [100500]: { symbol: 'COMMON_INTERNAL_ERROR', httpStatus: 500, message: '系统内部错误' },
} as const;

export const ENVELOPE_FIELDS = {
  code: 'code',
  message: 'message',
  data: 'data',
  trace: 'traceId',
} as const;

/**
 * 模板 docs/00-governance/templates/api-boundary-schema.template.ts 定义的统一业务异常。
 */
export class SdlcApiError<TCode extends number = number> extends Error {
  readonly code: TCode;
  readonly httpStatus: number;
  readonly traceId: string;
  readonly causePayload?: unknown;

  constructor(params: {
    code: TCode;
    message: string;
    httpStatus: number;
    traceId: string;
    causePayload?: unknown;
  });
  constructor(code: TCode, message: string, traceId: string, httpStatus?: number, causePayload?: unknown);
  constructor(
    first: { code: TCode; message: string; httpStatus: number; traceId: string; causePayload?: unknown } | TCode,
    second?: string,
    third?: string,
    fourth?: number,
    fifth?: unknown,
  ) {
    const params =
      typeof first === 'object'
        ? first
        : {
            code: first,
            message: second ?? '',
            traceId: third ?? '',
            httpStatus: fourth ?? 500,
            causePayload: fifth,
          };
    super(params.message);
    this.name = 'SdlcApiError';
    this.code = params.code;
    this.httpStatus = params.httpStatus;
    this.traceId = params.traceId;
    this.causePayload = params.causePayload;
  }
}

export const BusinessError = SdlcApiError;
export type BusinessError = SdlcApiError;

export function isBusinessError(error: unknown): error is SdlcApiError {
  return error instanceof SdlcApiError;
}

/**
 * 按模板规则创建统一信封 Schema：code 为 0 或六位非零正整数，traceId 非空，data 显式 object|null。
 */
export function createEnvelopeSchema<T extends z.ZodType>(payloadSchema: T) {
  return z.object({
    code: z.number().int().refine((n) => n === 0 || /^[1-9]\d{5}$/.test(String(n)), {
      message: 'code 必须为 0 或六位正整数，禁止前导零与字符串',
    }),
    message: z.string(),
    data: z.union([payloadSchema, z.null()]),
    traceId: z.string().min(1),
  });
}

/**
 * 解包统一信封：非 0 业务码转换为携带 code/httpStatus/traceId 的业务异常，不做字段命名转换。
 */
export function unwrapEnvelope<
  R extends { code: number; message: string; data: unknown; traceId: string },
>(schema: { parse(input: unknown): R }, raw: unknown, httpStatus?: number): R['data'] {
  const parsed = schema.parse(raw);
  if (parsed.code !== 0) {
    const stdEntry = SDLC_STANDARD_CODES[parsed.code as keyof typeof SDLC_STANDARD_CODES];
    throw new SdlcApiError({
      code: parsed.code,
      message: parsed.message || '业务处理失败',
      httpStatus: httpStatus ?? (stdEntry ? stdEntry.httpStatus : 500),
      traceId: parsed.traceId,
      causePayload: parsed.data,
    });
  }
  return parsed.data;
}

let memoryToken: string | null = null;

export function setMemoryToken(token: string | null): void {
  memoryToken = token;
}

export function getMemoryToken(): string | null {
  return memoryToken;
}

export function clearMemoryToken(): void {
  memoryToken = null;
}

export type UnauthorizedHandler = (error: SdlcApiError) => void;

let unauthorizedHandler: UnauthorizedHandler | null = null;

/**
 * 注册 100002 未认证响应处理器（由路由层注入，用于清理认证状态并跳转登录页保留原地址）。
 */
export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  unauthorizedHandler = handler;
}

function notifyUnauthorized(error: SdlcApiError): void {
  if (!unauthorizedHandler) {
    return;
  }
  try {
    unauthorizedHandler(error);
  } catch {
    // 认证状态清理或跳转失败不得覆盖原始 100002 业务异常。
  }
}

function generateRandomId(prefix: string): string {
  const globalCrypto = globalThis.crypto;
  if (globalCrypto && typeof globalCrypto.randomUUID === 'function') {
    return `${prefix}-${globalCrypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 12)}`;
}

export function createIdempotencyKey(): string {
  return generateRandomId('idem');
}

export function createTraceId(): string {
  return generateRandomId('trace');
}

type HeaderCollection = Record<string, string>;

function collectHeaders(raw: AxiosRequestConfig['headers']): HeaderCollection {
  if (!raw) {
    return {};
  }
  const candidate = raw as { toJSON?: () => unknown };
  if (typeof candidate.toJSON === 'function') {
    const json = candidate.toJSON();
    if (json && typeof json === 'object') {
      return toStringHeaders(json as Record<string, unknown>);
    }
  }
  if (typeof raw === 'object') {
    return toStringHeaders(raw as Record<string, unknown>);
  }
  return {};
}

function toStringHeaders(raw: Record<string, unknown>): HeaderCollection {
  const result: HeaderCollection = {};
  for (const [key, value] of Object.entries(raw)) {
    if (value !== undefined && value !== null) {
      result[key] = String(value);
    }
  }
  return result;
}

function getHeader(headers: HeaderCollection, name: string): string | undefined {
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower) {
      return value;
    }
  }
  return undefined;
}

function setHeader(headers: HeaderCollection, name: string, value: string): void {
  const lower = name.toLowerCase();
  for (const key of Object.keys(headers)) {
    if (key.toLowerCase() === lower) {
      delete headers[key];
    }
  }
  headers[name] = value;
}

function responseTraceId(response: AxiosResponse<unknown>): string {
  const headers = collectHeaders(response.headers as AxiosRequestConfig['headers']);
  return getHeader(headers, 'X-Trace-Id') ?? '';
}

const WRITE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);
const IDEMPOTENCY_EXEMPT_PATH_KEYWORDS = ['login', 'logout', 'captcha', 'refresh-token', 'callback'];

function isIdempotencyExempt(url: string): boolean {
  const lower = url.toLowerCase();
  return IDEMPOTENCY_EXEMPT_PATH_KEYWORDS.some((keyword) => lower.includes(keyword));
}

export interface RequestConfig extends AxiosRequestConfig {
  /** 同一业务操作重试时由调用方复用同一幂等键；未提供时由请求模块为写请求生成。 */
  idempotencyKey?: string;
  /** 链路追踪标识；未提供时生成并在请求头 X-Trace-Id 传递。 */
  traceId?: string;
}

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '',
  timeout: HTTP_TIMEOUT_MS,
  headers: {
    'Content-Type': 'application/json',
  },
});

export async function request<T>(config: RequestConfig, dataSchema: z.ZodType<T>): Promise<T> {
  const { idempotencyKey, traceId, ...axiosConfig } = config;
  const headers = collectHeaders(axiosConfig.headers);
  const token = getMemoryToken();
  if (token) {
    setHeader(headers, 'Authorization', `Bearer ${token}`);
  }
  const traceHeader = traceId ?? getHeader(headers, 'X-Trace-Id') ?? createTraceId();
  setHeader(headers, 'X-Trace-Id', traceHeader);

  const method = (axiosConfig.method ?? 'GET').toUpperCase();
  const url = axiosConfig.url ?? '';
  if (WRITE_METHODS.has(method) && !isIdempotencyExempt(url)) {
    const key = idempotencyKey ?? getHeader(headers, 'Idempotency-Key') ?? createIdempotencyKey();
    setHeader(headers, 'Idempotency-Key', key);
  } else if (idempotencyKey) {
    setHeader(headers, 'Idempotency-Key', idempotencyKey);
  }

  let response: AxiosResponse<unknown>;
  try {
    response = await apiClient.request({
      ...axiosConfig,
      headers,
      validateStatus: () => true,
    });
  } catch {
    throw new SdlcApiError({
      code: -1,
      message: NETWORK_ERROR_MESSAGE,
      httpStatus: 0,
      traceId: traceHeader,
    });
  }

  const envelopeSchema = createEnvelopeSchema(dataSchema);
  const parsedEnvelope = envelopeSchema.safeParse(response.data);
  if (!parsedEnvelope.success) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: response.status || 500,
      traceId: responseTraceId(response),
    });
  }
  const envelope = parsedEnvelope.data;
  if (envelope.code !== 0) {
    const stdEntry = SDLC_STANDARD_CODES[envelope.code as keyof typeof SDLC_STANDARD_CODES];
    const apiError = new SdlcApiError({
      code: envelope.code,
      message: envelope.message || '业务处理失败',
      httpStatus: response.status || (stdEntry ? stdEntry.httpStatus : 500),
      traceId: envelope.traceId,
      causePayload: envelope.data,
    });
    if (envelope.code === 100002) {
      clearMemoryToken();
      notifyUnauthorized(apiError);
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
  return data;
}
