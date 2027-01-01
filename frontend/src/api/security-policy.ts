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

export const securityPolicySchema = z.object({
  passwordMinLength: z.number().int().positive(),
  passwordMaxLength: z.number().int().positive(),
  passwordRequiredCategories: z.number().int().positive(),
  passwordExpireDays: z.number().int().positive(),
  sessionIdleMinutes: z.number().int().positive(),
  sessionAbsoluteHours: z.number().int().positive(),
  captchaExpireMinutes: z.number().int().positive(),
  loginFailThreshold: z.number().int().positive(),
  loginLockMinutes: z.number().int().positive(),
  version: z.number().int().nonnegative(),
});

export type SecurityPolicy = z.infer<typeof securityPolicySchema>;

export interface UpdateSecurityPolicyRequest {
  passwordMinLength: number;
  passwordMaxLength: number;
  passwordRequiredCategories: number;
  passwordExpireDays: number;
  sessionIdleMinutes: number;
  sessionAbsoluteHours: number;
  captchaExpireMinutes: number;
  loginFailThreshold: number;
  loginLockMinutes: number;
  version: number;
}

export interface SecurityPolicyWriteResult {
  data: SecurityPolicy;
  replay: boolean;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const INTERNAL_ERROR_MESSAGE = '系统内部错误';
const REPLAY_HEADER = 'Idempotent-Replay';
const IDEMPOTENCY_HEADER = 'Idempotency-Key';
const POLICY_PATH = '/v1/auth/security-policy';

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
 * 查询安全策略 9 项当前值与 version（API-RBAC-001-06），响应经 Zod 边界校验并原样直通 camelCase。
 */
export function getSecurityPolicy(): Promise<SecurityPolicy> {
  return request<SecurityPolicy>(
    {
      method: 'get',
      url: POLICY_PATH,
    },
    securityPolicySchema,
  );
}

/**
 * 保存安全策略（API-RBAC-001-07）：共享 http.ts 的 request() 不暴露 Idempotent-Replay 响应头，
 * 故在写域内局部封装 PUT 请求，复用统一信封/异常/令牌/幂等键/追踪能力并读取重放响应头。
 */
export async function updateSecurityPolicy(
  payload: UpdateSecurityPolicyRequest,
  idempotencyKey?: string,
): Promise<SecurityPolicyWriteResult> {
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
      method: 'put',
      url: POLICY_PATH,
      data: payload,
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
  const envelopeSchema = createEnvelopeSchema(securityPolicySchema);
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
    data,
    replay: readResponseHeader(response.headers, REPLAY_HEADER) === 'true',
  };
}
