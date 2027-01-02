import { z } from 'zod';

import {
  apiClient,
  clearMemoryToken,
  createEnvelopeSchema,
  createTraceId,
  getMemoryToken,
  request,
  SdlcApiError,
} from '@/api/http';

export type AuditResultStatus = 'SUCCESS' | 'FAILURE';
export type AuditModuleType = 'AUTH' | 'USER' | 'ROLE' | 'MENU' | 'DEPT' | 'CONFIG' | 'AUDIT';
export type AuditOperationType =
  | 'CREATE'
  | 'UPDATE'
  | 'DELETE'
  | 'ENABLE'
  | 'DISABLE'
  | 'ASSIGN_PERMISSION'
  | 'UPDATE_DATA_SCOPE'
  | 'RESET_PASSWORD'
  | 'UPDATE_SECURITY_POLICY'
  | 'FORCE_LOGOUT'
  | 'CHANGE_PASSWORD'
  | 'VIEW_FULL_INFO'
  | 'EXPORT';
export type AuditTargetType =
  | 'USER'
  | 'ROLE'
  | 'MENU'
  | 'DEPT'
  | 'DICT_TYPE'
  | 'DICT_ITEM'
  | 'PARAM'
  | 'SECURITY_POLICY'
  | 'AUDIT_LOG'
  | 'SESSION';
export type AuditLoginEventType = 'LOGIN_SUCCESS' | 'LOGIN_FAILURE' | 'LOGOUT' | 'FORCE_LOGOUT';
export type AuditLogType = 'OPERATION_LOG' | 'LOGIN_LOG';

export interface OperationLogItem {
  logId: string;
  operateTime: string;
  operatorId: string;
  operatorAccount: string;
  sourceIp: string;
  moduleType: AuditModuleType;
  operationType: AuditOperationType;
  targetType: AuditTargetType;
  targetId: string;
  targetName: string;
  resultStatus: AuditResultStatus;
  changeBefore: string;
  changeAfter: string;
  extraInfo: string;
  failureReason: string;
}

export interface OperationLogPage {
  total: number;
  totalCapped: boolean;
  list: OperationLogItem[];
  nextCursor: string | null;
}

export interface LoginLogItem {
  logId: string;
  operateTime: string;
  loginAccount: string;
  eventType: AuditLoginEventType;
  sourceIp: string;
  resultStatus: AuditResultStatus;
  failureReason: string;
  operatorId: string;
  operatorAccount: string;
}

export interface LoginLogPage {
  total: number;
  totalCapped: boolean;
  list: LoginLogItem[];
  nextCursor: string | null;
}

export interface OperationLogQuery {
  startTime?: string;
  endTime?: string;
  operatorAccount?: string;
  moduleType?: AuditModuleType;
  operationType?: AuditOperationType;
  resultStatus?: AuditResultStatus;
  pageNum?: number;
  pageSize?: number;
  cursor?: string;
}

export interface LoginLogQuery {
  startTime?: string;
  endTime?: string;
  loginAccount?: string;
  sourceIp?: string;
  resultStatus?: AuditResultStatus;
  eventType?: AuditLoginEventType;
  pageNum?: number;
  pageSize?: number;
  cursor?: string;
}

export type OperationLogExportRequest = Omit<OperationLogQuery, 'pageNum' | 'pageSize' | 'cursor'>;

export type LoginLogExportRequest = Omit<LoginLogQuery, 'pageNum' | 'pageSize' | 'cursor'>;

export interface AuditExportFile {
  blob: Blob;
  fileName: string;
}

export interface FullAccountRequest {
  logType: AuditLogType;
  logId: string;
  operateTime: string;
}

export interface FullAccountResult {
  logType: AuditLogType;
  logId: string;
  operateTime: string;
  operatorAccount: string | null;
  loginAccount: string | null;
}

export const operationLogItemSchema = z.object({
  logId: z.string().min(1),
  operateTime: z.string().min(1),
  operatorId: z.string(),
  operatorAccount: z.string(),
  sourceIp: z.string(),
  moduleType: z.enum(['AUTH', 'USER', 'ROLE', 'MENU', 'DEPT', 'CONFIG', 'AUDIT']),
  operationType: z.enum([
    'CREATE', 'UPDATE', 'DELETE', 'ENABLE', 'DISABLE', 'ASSIGN_PERMISSION', 'UPDATE_DATA_SCOPE',
    'RESET_PASSWORD', 'UPDATE_SECURITY_POLICY', 'FORCE_LOGOUT', 'CHANGE_PASSWORD', 'VIEW_FULL_INFO', 'EXPORT',
  ]),
  targetType: z.enum([
    'USER', 'ROLE', 'MENU', 'DEPT', 'DICT_TYPE', 'DICT_ITEM', 'PARAM', 'SECURITY_POLICY', 'AUDIT_LOG', 'SESSION',
  ]),
  targetId: z.string(),
  targetName: z.string(),
  resultStatus: z.enum(['SUCCESS', 'FAILURE']),
  changeBefore: z.string(),
  changeAfter: z.string(),
  extraInfo: z.string(),
  failureReason: z.string(),
});

export const operationLogPageSchema = z.object({
  total: z.number().int().nonnegative(),
  totalCapped: z.boolean(),
  list: z.array(operationLogItemSchema),
  nextCursor: z.string().nullable(),
});

export const loginLogItemSchema = z.object({
  logId: z.string().min(1),
  operateTime: z.string().min(1),
  loginAccount: z.string(),
  eventType: z.enum(['LOGIN_SUCCESS', 'LOGIN_FAILURE', 'LOGOUT', 'FORCE_LOGOUT']),
  sourceIp: z.string(),
  resultStatus: z.enum(['SUCCESS', 'FAILURE']),
  failureReason: z.string(),
  operatorId: z.string(),
  operatorAccount: z.string(),
});

export const loginLogPageSchema = z.object({
  total: z.number().int().nonnegative(),
  totalCapped: z.boolean(),
  list: z.array(loginLogItemSchema),
  nextCursor: z.string().nullable(),
});

export const fullAccountResultSchema = z.object({
  logType: z.enum(['OPERATION_LOG', 'LOGIN_LOG']),
  logId: z.string().min(1),
  operateTime: z.string().min(1),
  operatorAccount: z.string().nullable(),
  loginAccount: z.string().nullable(),
});

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const DEFAULT_AUDIT_EXPORT_TIMEOUT_MS = 310000;
const CONFIGURED_AUDIT_EXPORT_TIMEOUT_MS = Number(import.meta.env.VITE_AUDIT_EXPORT_TIMEOUT_MS);
const AUDIT_EXPORT_TIMEOUT_MS = Number.isFinite(CONFIGURED_AUDIT_EXPORT_TIMEOUT_MS)
  && CONFIGURED_AUDIT_EXPORT_TIMEOUT_MS > 0
  ? CONFIGURED_AUDIT_EXPORT_TIMEOUT_MS
  : DEFAULT_AUDIT_EXPORT_TIMEOUT_MS;

function compactParams(query: OperationLogQuery | LoginLogQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {};
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null) {
      continue;
    }
    if (typeof value === 'string') {
      const trimmed = value.trim();
      if (trimmed.length > 0) {
        params[key] = trimmed;
      }
    } else {
      params[key] = value;
    }
  }
  return params;
}

export function getOperationLogs(query: OperationLogQuery = {}): Promise<OperationLogPage> {
  return request<OperationLogPage>(
    { method: 'get', url: '/v1/audit/operation-logs', params: compactParams(query) },
    operationLogPageSchema,
  );
}

export function getLoginLogs(query: LoginLogQuery = {}): Promise<LoginLogPage> {
  return request<LoginLogPage>(
    { method: 'get', url: '/v1/audit/login-logs', params: compactParams(query) },
    loginLogPageSchema,
  );
}

function compactExportBody(payload: object): Record<string, unknown> {
  const body: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(payload as Record<string, unknown>)) {
    if (value === undefined || value === null) {
      continue;
    }
    if (typeof value === 'string') {
      const trimmed = value.trim();
      if (trimmed.length > 0) {
        body[key] = trimmed;
      }
    } else {
      body[key] = value;
    }
  }
  return body;
}

function headerValue(rawHeaders: unknown, name: string): string | undefined {
  if (!rawHeaders || typeof rawHeaders !== 'object') {
    return undefined;
  }
  const candidate = rawHeaders as {
    get?: (headerName: string) => unknown;
    toJSON?: () => unknown;
  };
  if (typeof candidate.get === 'function') {
    const direct = candidate.get(name);
    if (typeof direct === 'string' && direct.length > 0) {
      return direct;
    }
  }
  let plain: unknown = rawHeaders;
  if (typeof candidate.toJSON === 'function') {
    plain = candidate.toJSON();
  }
  if (!plain || typeof plain !== 'object') {
    return undefined;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(plain as Record<string, unknown>)) {
    if (key.toLowerCase() !== lower) {
      continue;
    }
    if (Array.isArray(value)) {
      return value.length > 0 ? String(value[0]) : undefined;
    }
    return value === undefined || value === null ? undefined : String(value);
  }
  return undefined;
}

function parseAttachmentFileName(disposition: string | undefined, fallback: string): string {
  if (!disposition) {
    return fallback;
  }
  const quoted = disposition.match(/filename="([^"]+)"/i);
  if (quoted) {
    return quoted[1];
  }
  const plain = disposition.match(/filename=([^;]+)/i);
  return plain ? plain[1].trim() : fallback;
}

function isBlobValue(value: unknown): value is Blob {
  return typeof Blob !== 'undefined' && value instanceof Blob;
}

function readBlobText(blob: Blob): Promise<string> {
  if (typeof blob.text === 'function') {
    return blob.text();
  }
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '');
    reader.onerror = () => reject(reader.error ?? new Error('无法读取响应内容'));
    reader.readAsText(blob);
  });
}

interface ExportErrorEnvelope {
  code?: unknown;
  message?: unknown;
  traceId?: unknown;
}

function parseEnvelopeObject(value: unknown): ExportErrorEnvelope | null {
  return value && typeof value === 'object' ? value as ExportErrorEnvelope : null;
}

async function requestExportFile(
  url: string,
  payload: object,
  fallbackFileName: string,
): Promise<AuditExportFile> {
  const traceId = createTraceId();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'X-Trace-Id': traceId,
  };
  const token = getMemoryToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  let rawResponse;
  try {
    rawResponse = await apiClient.request({
      method: 'post',
      url,
      data: compactExportBody(payload),
      responseType: 'blob',
      timeout: AUDIT_EXPORT_TIMEOUT_MS,
      headers,
      validateStatus: () => true,
    });
  } catch {
    throw new SdlcApiError({ code: -1, message: NETWORK_ERROR_MESSAGE, httpStatus: 0, traceId });
  }
  const contentType = headerValue(rawResponse.headers, 'content-type') ?? '';
  const successCsv = rawResponse.status >= 200 && rawResponse.status < 300
    && !contentType.toLowerCase().includes('application/json');
  if (!successCsv) {
    let code = 100500;
    let message = INTERNAL_ERROR_MESSAGE;
    let errorTraceId = headerValue(rawResponse.headers, 'x-trace-id') ?? traceId;
    const data = rawResponse.data;
    let envelopeText: string | null = null;
    if (isBlobValue(data)) {
      try {
        envelopeText = await readBlobText(data);
      } catch {
        envelopeText = null;
      }
    } else if (typeof data === 'string') {
      envelopeText = data;
    } else {
      const directEnvelope = parseEnvelopeObject(data);
      if (directEnvelope && typeof directEnvelope.code === 'number'
        && typeof directEnvelope.message === 'string') {
        code = directEnvelope.code;
        message = directEnvelope.message;
        if (typeof directEnvelope.traceId === 'string' && directEnvelope.traceId) {
          errorTraceId = directEnvelope.traceId;
        }
      }
    }
    if (envelopeText !== null) {
      try {
        const parsed = parseEnvelopeObject(JSON.parse(envelopeText) as unknown);
        if (parsed) {
          if (typeof parsed.code === 'number') {
            code = parsed.code;
          }
          if (typeof parsed.message === 'string' && parsed.message) {
            message = parsed.message;
          }
          if (typeof parsed.traceId === 'string' && parsed.traceId) {
            errorTraceId = parsed.traceId;
          }
        }
      } catch {
        // 非 JSON 错误体按系统内部错误处理，不回显原始内容。
      }
    }
    const apiError = new SdlcApiError({
      code,
      message: message || '业务处理失败',
      httpStatus: rawResponse.status || 500,
      traceId: errorTraceId,
    });
    if (code === 100002) {
      clearMemoryToken();
    }
    throw apiError;
  }
  const blob = isBlobValue(rawResponse.data)
    ? rawResponse.data
    : new Blob([String(rawResponse.data ?? '')], { type: contentType || 'text/csv; charset=UTF-8' });
  const fileName = parseAttachmentFileName(
    headerValue(rawResponse.headers, 'content-disposition'),
    fallbackFileName,
  );
  return { blob, fileName };
}

/**
 * 操作审计同步流式导出：豁免幂等键，不发送 Idempotency-Key，JSON 错误转业务异常。
 */
export function exportOperationLogs(
  payload: OperationLogExportRequest = {},
): Promise<AuditExportFile> {
  return requestExportFile('/v1/audit/operation-logs/export', payload, 'operation-logs.csv');
}

/**
 * 登录日志同步流式导出：豁免幂等键，不发送 Idempotency-Key，JSON 错误转业务异常。
 */
export function exportLoginLogs(payload: LoginLogExportRequest = {}): Promise<AuditExportFile> {
  return requestExportFile('/v1/audit/login-logs/export', payload, 'login-logs.csv');
}

/**
 * 查看完整审计账号：豁免幂等键，必须不发送 Idempotency-Key，且响应含敏感信息不写幂等快照。
 */
export async function viewFullAuditAccounts(payload: FullAccountRequest): Promise<FullAccountResult> {
  const traceId = createTraceId();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'X-Trace-Id': traceId,
  };
  const token = getMemoryToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  let rawResponse;
  try {
    rawResponse = await apiClient.request({
      method: 'post',
      url: '/v1/audit/full-accounts',
      data: {
        logType: payload.logType,
        logId: payload.logId,
        operateTime: payload.operateTime,
      },
      headers,
      validateStatus: () => true,
    });
  } catch {
    throw new SdlcApiError({ code: -1, message: NETWORK_ERROR_MESSAGE, httpStatus: 0, traceId });
  }
  const envelopeSchema = createEnvelopeSchema(fullAccountResultSchema);
  const parsed = envelopeSchema.safeParse(rawResponse.data);
  if (!parsed.success) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: rawResponse.status || 500,
      traceId,
    });
  }
  const envelope = parsed.data;
  if (envelope.code !== 0) {
    const apiError = new SdlcApiError({
      code: envelope.code,
      message: envelope.message || '业务处理失败',
      httpStatus: rawResponse.status || 500,
      traceId: envelope.traceId,
      causePayload: envelope.data,
    });
    if (envelope.code === 100002) {
      clearMemoryToken();
    }
    throw apiError;
  }
  if (rawResponse.status < 200 || rawResponse.status >= 300 || envelope.data === null) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: rawResponse.status || 500,
      traceId: envelope.traceId,
    });
  }
  return envelope.data;
}
