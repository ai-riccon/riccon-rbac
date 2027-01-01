import { z } from 'zod';

import {
  apiClient,
  clearMemoryToken,
  createEnvelopeSchema,
  createIdempotencyKey,
  createTraceId,
  getMemoryToken,
  SdlcApiError,
} from '@/api/http';

export const changePasswordRequestSchema = z.object({
  oldPassword: z.string().min(1).max(128),
  newPassword: z.string().min(1).max(128),
  confirmPassword: z.string().min(1).max(128),
});

export type ChangePasswordRequest = z.infer<typeof changePasswordRequestSchema>;

export interface ChangePasswordResult {
  replay: boolean;
}

const PASSWORD_CHANGE_PATH = '/v1/auth/password/change';
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const REPLAY_HEADER = 'Idempotent-Replay';
const TRACE_HEADER = 'X-Trace-Id';
const AUTHORIZATION_HEADER = 'Authorization';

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
      if (Array.isArray(value)) {
        return value.length > 0 ? String(value[0]) : null;
      }
      return value === undefined || value === null ? null : String(value);
    }
  }
  return null;
}

/**
 * 修改本人密码（API-RBAC-001-08）：共享 http.ts 的 request() 将成功 data=null 判为 100500 且不暴露
 * Idempotent-Replay 响应头，故在写域内局部封装，复用统一信封/异常/内存令牌/幂等键/追踪能力；
 * 密码字段仅随请求传输，不写入日志、本地存储或错误映射。
 */
export async function changeOwnPassword(
  payload: ChangePasswordRequest,
  idempotencyKey?: string,
): Promise<ChangePasswordResult> {
  const traceId = createTraceId();
  const parsedPayload = changePasswordRequestSchema.safeParse(payload);
  if (!parsedPayload.success) {
    throw new SdlcApiError({
      code: 100001,
      message: '请求参数不合法',
      httpStatus: 400,
      traceId,
    });
  }
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    [TRACE_HEADER]: traceId,
    [IDEMPOTENCY_HEADER]: idempotencyKey ?? createIdempotencyKey(),
  };
  const token = getMemoryToken();
  if (token) {
    headers[AUTHORIZATION_HEADER] = `Bearer ${token}`;
  }
  let response;
  try {
    response = await apiClient.request({
      method: 'post',
      url: PASSWORD_CHANGE_PATH,
      data: parsedPayload.data,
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
  const envelopeSchema = createEnvelopeSchema(z.null());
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
  if (response.status < 200 || response.status >= 300) {
    throw new SdlcApiError({
      code: 100500,
      message: INTERNAL_ERROR_MESSAGE,
      httpStatus: response.status || 500,
      traceId: envelope.traceId,
    });
  }
  return {
    replay: readResponseHeader(response.headers, REPLAY_HEADER) === 'true',
  };
}
