import { afterEach, describe, expect, it } from 'vitest';

import type { LoginFilters, OperationFilters } from '@/stores/audit';
import {
  EXPORT_DEFAULT_SUMMARY,
  EXPORT_PROGRESS_TEXT,
  EXPORT_SUCCESS_NOTICE,
  buildLoginExportPayload,
  buildOperationExportPayload,
  downloadExportFile,
  exportConfirmBody,
  loginExportSummary,
  mapExportError,
  operationExportSummary,
  validateExportTimeRange,
} from '@/views/audit/auditExport';
import { stubDownload } from './testHelpers';

function operationFilters(overrides: Partial<OperationFilters> = {}): OperationFilters {
  return {
    startTime: '',
    endTime: '',
    operatorAccount: '',
    moduleType: 'ALL',
    operationType: 'ALL',
    resultStatus: 'ALL',
    ...overrides,
  };
}

function loginFilters(overrides: Partial<LoginFilters> = {}): LoginFilters {
  return {
    startTime: '',
    endTime: '',
    loginAccount: '',
    sourceIp: '',
    eventType: 'ALL',
    resultStatus: 'ALL',
    ...overrides,
  };
}

describe('审计导出校验、摘要与错误映射', () => {
  let restoreDownload: (() => void) | null = null;

  afterEach(() => {
    restoreDownload?.();
    restoreDownload = null;
  });

  it('导出时间范围校验：单边缺失、倒置、相等与超过 366 天均非法', () => {
    expect(validateExportTimeRange('', '')).toBeNull();
    expect(validateExportTimeRange('2026-12-02T00:00', '2026-12-03T00:00')).toBeNull();
    expect(validateExportTimeRange('2026-01-01T00:00', '2027-01-02T00:00')).toBeNull();
    expect(validateExportTimeRange('2026-12-02T00:00', '')).toEqual({
      message: '开始时间与结束时间必须同时提供或同时省略。',
      startInvalid: false,
      endInvalid: true,
    });
    expect(validateExportTimeRange('', '2026-12-03T00:00')).toEqual({
      message: '开始时间与结束时间必须同时提供或同时省略。',
      startInvalid: true,
      endInvalid: false,
    });
    expect(validateExportTimeRange('2026-12-02T10:00', '2026-12-02T10:00')).toEqual({
      message: '时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。',
      startInvalid: true,
      endInvalid: true,
    });
    expect(validateExportTimeRange('2026-12-03T00:00', '2026-12-02T00:00')).toEqual({
      message: '时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。',
      startInvalid: true,
      endInvalid: true,
    });
    expect(validateExportTimeRange('2026-01-01T00:00', '2027-01-02T00:00:01')).toEqual({
      message: '时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。',
      startInvalid: true,
      endInvalid: true,
    });
  });

  it('导出 payload 将时间转为 +08:00 并省略未设置筛选', () => {
    expect(buildOperationExportPayload(operationFilters())).toEqual({});
    expect(buildOperationExportPayload(operationFilters({
      startTime: '2026-12-02T00:00',
      endTime: '2026-12-03T00:00',
      operatorAccount: ' admin ',
      moduleType: 'USER',
      operationType: 'EXPORT',
      resultStatus: 'SUCCESS',
    }))).toEqual({
      startTime: '2026-12-02T00:00:00+08:00',
      endTime: '2026-12-03T00:00:00+08:00',
      operatorAccount: 'admin',
      moduleType: 'USER',
      operationType: 'EXPORT',
      resultStatus: 'SUCCESS',
    });
    expect(Object.keys(buildLoginExportPayload(loginFilters()))).toEqual([]);
    expect(buildLoginExportPayload(loginFilters({
      loginAccount: ' zhangsan ',
      sourceIp: ' 10.0.0.1 ',
      eventType: 'LOGIN_FAILURE',
      resultStatus: 'FAILURE',
    }))).toEqual({
      loginAccount: 'zhangsan',
      sourceIp: '10.0.0.1',
      eventType: 'LOGIN_FAILURE',
      resultStatus: 'FAILURE',
    });
  });

  it('导出筛选摘要与确认框正文按 P11A/P11B 文案生成', () => {
    expect(operationExportSummary(operationFilters())).toBe(EXPORT_DEFAULT_SUMMARY);
    expect(operationExportSummary(operationFilters({
      operatorAccount: 'admin',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    }))).toBe('操作人账号：admin；模块：用户管理；结果：成功');
    expect(loginExportSummary(loginFilters())).toBe(EXPORT_DEFAULT_SUMMARY);
    expect(loginExportSummary(loginFilters({
      loginAccount: 'zhangsan',
      eventType: 'LOGIN_SUCCESS',
    }))).toBe('登录账号：zhangsan；事件类型：登录成功');
    expect(EXPORT_PROGRESS_TEXT).toBe('正在按筛选条件查询并流式生成文件，耗时取决于记录数量，请勿关闭页面。');
    expect(EXPORT_SUCCESS_NOTICE).toBe('导出已开始，文件将自动下载；已记录导出审计。');
    expect(exportConfirmBody('operation', operationExportSummary(operationFilters()))).toBe(
      '将按当前筛选条件导出匹配的记录（CSV）：未设置筛选条件：导出当前全部在线保留期内的记录。'
        + '导出文件保留完整操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；'
        + '若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。');
    expect(exportConfirmBody('login', loginExportSummary(loginFilters()))).toBe(
      '将按当前筛选条件导出匹配的记录（CSV）：未设置筛选条件：导出当前全部在线保留期内的记录。'
        + '导出文件保留完整登录账号与强制下线操作人账号；开始导出即尝试写入导出成功审计，写入失败时不开始导出；'
        + '若导出中断会尝试追加失败审计，且追加失败时会记录错误日志与告警。');
  });

  it('导出错误码映射约定提示文案', () => {
    expect(mapExportError(170001)).toBe('时间范围不合法：结束时间必须晚于开始时间且跨度不超过 366 天。');
    expect(mapExportError(170003)).toBe('导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。');
    expect(mapExportError(170004)).toBe('导出并发超限，请稍后重试。');
    expect(mapExportError(100003)).toBe('无导出权限，未生成文件；本次尝试将记录失败操作审计。');
    expect(mapExportError(-1)).toBe('导出中断，文件可能不完整；系统将尝试追加失败审计，请重新导出。');
    expect(mapExportError(100001, '请求参数不合法')).toBe('请求参数不合法');
    expect(mapExportError(100002)).toBe('会话已过期或已失效，请重新登录。');
    expect(mapExportError(100007)).toBe('系统繁忙，请稍后重试。');
    expect(mapExportError(100500)).toBe('服务暂时不可用，请稍后重试；若持续出现请联系管理员。');
  });

  it('下载自觉触发浏览器附件下载并释放对象 URL', () => {
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const blob = new Blob(['csv'], { type: 'text/csv' });

    downloadExportFile(blob, 'operation-logs.csv');

    expect(URL.createObjectURL).toHaveBeenCalledWith(blob);
    expect(stub.downloads).toEqual(['operation-logs.csv']);
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:audit-export');
  });
});
