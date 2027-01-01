import { z } from 'zod';

import { request } from '@/api/http';

export const onlineSessionItemSchema = z.object({
  userId: z.string().min(1),
  loginAccount: z.string(),
  loginTime: z.string().min(1),
  lastActiveTime: z.string().min(1),
  sourceIp: z.string(),
});

export type OnlineSessionItem = z.infer<typeof onlineSessionItemSchema>;

export const onlineSessionPageSchema = z.object({
  total: z.number().int().nonnegative(),
  list: z.array(onlineSessionItemSchema),
});

export type OnlineSessionPage = z.infer<typeof onlineSessionPageSchema>;

export interface OnlineSessionQuery {
  loginAccount?: string;
  sourceIp?: string;
  pageNum?: number;
  pageSize?: number;
}

export const forceOfflineRequestSchema = z.object({
  userId: z.string().min(1),
});

export type ForceOfflineRequest = z.infer<typeof forceOfflineRequestSchema>;

export const forceOfflineResultSchema = z.object({
  userId: z.string().min(1),
  invalidatedSessionCount: z.number().int().nonnegative(),
});

export type ForceOfflineResult = z.infer<typeof forceOfflineResultSchema>;

function buildQueryParams(query: OnlineSessionQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {};
  const loginAccount = query.loginAccount?.trim();
  if (loginAccount) {
    params.loginAccount = loginAccount;
  }
  const sourceIp = query.sourceIp?.trim();
  if (sourceIp) {
    params.sourceIp = sourceIp;
  }
  if (query.pageNum !== undefined) {
    params.pageNum = query.pageNum;
  }
  if (query.pageSize !== undefined) {
    params.pageSize = query.pageSize;
  }
  return params;
}

/**
 * 查询在线会话分页列表（API-RBAC-001-04），空串/纯空白筛选参数不传递。
 */
export function listOnlineSessions(query: OnlineSessionQuery = {}): Promise<OnlineSessionPage> {
  return request<OnlineSessionPage>(
    {
      method: 'get',
      url: '/v1/auth/online-sessions',
      params: buildQueryParams(query),
    },
    onlineSessionPageSchema,
  );
}

/**
 * 按用户强制下线（API-RBAC-001-05），调用方按每次新提交生成幂等键，网络重试复用同键。
 */
export function forceOfflineUser(
  requestBody: ForceOfflineRequest,
  idempotencyKey?: string,
): Promise<ForceOfflineResult> {
  return request<ForceOfflineResult>(
    {
      method: 'post',
      url: '/v1/auth/force-offline',
      data: requestBody,
      idempotencyKey,
    },
    forceOfflineResultSchema,
  );
}
