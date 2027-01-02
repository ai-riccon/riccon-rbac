import type { AxiosRequestConfig, AxiosResponse } from 'axios';

import type {
  FullAccountResult,
  LoginLogItem,
  LoginLogPage,
  OperationLogItem,
  OperationLogPage,
} from '@/api/audit';

export function response(data: unknown, status = 200, headers: Record<string, string> = {}): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

export function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-audit' };
}

export function operationItem(overrides: Partial<OperationLogItem> = {}): OperationLogItem {
  return {
    logId: '2000000000000000001',
    operateTime: '2026-12-02T08:00:00+08:00',
    operatorId: '1',
    operatorAccount: 'a***n',
    sourceIp: '10.0.0.4',
    moduleType: 'USER',
    operationType: 'CREATE',
    targetType: 'USER',
    targetId: '101',
    targetName: '张*',
    resultStatus: 'SUCCESS',
    changeBefore: '',
    changeAfter: '{"loginAccount":"t***5"}',
    extraInfo: '',
    failureReason: '',
    ...overrides,
  };
}

export function operationPage(overrides: Partial<OperationLogPage> = {}): OperationLogPage {
  return {
    total: 1,
    totalCapped: false,
    list: [operationItem()],
    nextCursor: null,
    ...overrides,
  };
}

export function loginItem(overrides: Partial<LoginLogItem> = {}): LoginLogItem {
  return {
    logId: '3000000000000000001',
    operateTime: '2026-12-01T10:00:00+08:00',
    loginAccount: 'z***n',
    eventType: 'LOGIN_FAILURE',
    sourceIp: '10.0.0.1',
    resultStatus: 'FAILURE',
    failureReason: '密码错误',
    operatorId: '0',
    operatorAccount: '',
    ...overrides,
  };
}

export function loginPage(overrides: Partial<LoginLogPage> = {}): LoginLogPage {
  return {
    total: 1,
    totalCapped: false,
    list: [loginItem()],
    nextCursor: null,
    ...overrides,
  };
}

export function fullAccount(overrides: Partial<FullAccountResult> = {}): FullAccountResult {
  return {
    logType: 'LOGIN_LOG',
    logId: '3000000000000000001',
    operateTime: '2026-12-01T10:00:00+08:00',
    operatorAccount: 'admin',
    loginAccount: 'zhangsan',
    ...overrides,
  };
}

export type AuditAdapter = (config: AxiosRequestConfig) => Promise<AxiosResponse>;
