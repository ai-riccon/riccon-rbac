import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import { apiClient, getMemoryToken, setMemoryToken } from '@/api/http';
import { useAuditStore } from '@/stores/audit';
import { EXPORT_SUCCESS_NOTICE } from '@/views/audit/auditExport';
import { csvBlob, headerOf, jsonBlob, response, stubDownload } from './testHelpers';

describe('审计导出状态管理', () => {
  let restoreDownload: (() => void) | null = null;

  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    setMemoryToken(null);
    restoreDownload?.();
    restoreDownload = null;
  });

  it('操作审计导出使用当前筛选请求并成功后关闭弹窗与给出提示', async () => {
    setActivePinia(createPinia());
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const store = useAuditStore();
    store.setOperationFilters({
      startTime: '2026-12-02T00:00',
      endTime: '2026-12-03T00:00',
      operatorAccount: ' admin ',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    });
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      return response(csvBlob('logId\r\n'), 200, {
        'content-type': 'text/csv; charset=UTF-8',
        'content-disposition': 'attachment; filename="operation-logs.csv"',
      });
    };

    store.openExportDialog('operation');
    expect(store.exportOpen).toBe(true);
    await store.confirmExport();

    expect(JSON.parse(String(calls[0].data))).toEqual({
      startTime: '2026-12-02T00:00:00+08:00',
      endTime: '2026-12-03T00:00:00+08:00',
      operatorAccount: 'admin',
      moduleType: 'USER',
      resultStatus: 'SUCCESS',
    });
    expect(headerOf(calls[0], 'Idempotency-Key')).toBeUndefined();
    expect(stub.downloads).toEqual(['operation-logs.csv']);
    expect(store.exportOpen).toBe(false);
    expect(store.exportLoading).toBe(false);
    expect(store.exportNotice).toBe(EXPORT_SUCCESS_NOTICE);
  });

  it('登录日志导出按登录筛选发送并在失败后保留错误与重试', async () => {
    setActivePinia(createPinia());
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const store = useAuditStore();
    store.setLoginFilters({
      loginAccount: ' zhangsan ',
      sourceIp: '10.0.0.1',
      eventType: 'LOGIN_SUCCESS',
    });
    const calls: AxiosRequestConfig[] = [];
    let attempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      attempt += 1;
      if (attempt === 1) {
        return response(
          jsonBlob({ code: 170004, message: '导出并发超限，请稍后重试', data: null, traceId: 't-1' }),
          429,
          { 'content-type': 'application/json' },
        );
      }
      return response(csvBlob('logId\r\n'), 200, {
        'content-type': 'text/csv; charset=UTF-8',
        'content-disposition': 'attachment; filename="login-logs.csv"',
      });
    };

    store.openExportDialog('login');
    await store.confirmExport();

    expect(store.exportOpen).toBe(true);
    expect(store.exportLoading).toBe(false);
    expect(store.exportErrorCode).toBe(170004);
    expect(store.exportError).toBe('导出并发超限，请稍后重试。');
    expect(stub.downloads).toEqual([]);

    await store.confirmExport();

    expect(calls).toHaveLength(2);
    expect(JSON.parse(String(calls[0].data))).toEqual({
      loginAccount: 'zhangsan',
      sourceIp: '10.0.0.1',
      eventType: 'LOGIN_SUCCESS',
    });
    expect(JSON.parse(String(calls[1].data))).toEqual(JSON.parse(String(calls[0].data)));
    expect(store.exportOpen).toBe(false);
    expect(store.exportError).toBe('');
    expect(store.exportNotice).toBe(EXPORT_SUCCESS_NOTICE);
  });

  it('导出进行中阻止重复提交与关闭，关闭后忽略迟到响应', async () => {
    setActivePinia(createPinia());
    const stub = stubDownload();
    restoreDownload = stub.restore;
    const store = useAuditStore();
    let resolveRequest: (value: AxiosResponse) => void = () => undefined;
    let calls = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls += 1;
      expect(config.url).toBe('/v1/audit/operation-logs/export');
      return new Promise<AxiosResponse>((resolve) => {
        resolveRequest = resolve;
      });
    };

    store.openExportDialog('operation');
    const first = store.confirmExport();
    expect(store.exportLoading).toBe(true);
    await store.confirmExport();
    store.closeExportDialog();
    expect(calls).toBe(1);
    expect(store.exportOpen).toBe(true);
    expect(store.exportLoading).toBe(true);

    resolveRequest(response(csvBlob('logId\r\n'), 200, { 'content-type': 'text/csv' }));
    await first;
    expect(store.exportOpen).toBe(false);
    expect(store.exportLoading).toBe(false);
    expect(store.exportNotice).toBe(EXPORT_SUCCESS_NOTICE);
  });

  it('导出 100002 保留错误码并清理内存令牌', async () => {
    setActivePinia(createPinia());
    setMemoryToken('expired-token');
    const store = useAuditStore();
    apiClient.defaults.adapter = async () => response(
      jsonBlob({ code: 100002, message: '未认证或凭证已过期', data: null, traceId: 't-2' }),
      401,
      { 'content-type': 'application/json' },
    );

    store.openExportDialog('operation');
    await store.confirmExport();

    expect(store.exportErrorCode).toBe(100002);
    expect(store.exportError).toBe('会话已过期或已失效，请重新登录。');
    expect(getMemoryToken()).toBeNull();
  });

  it('关闭导出弹窗清理错误并允许重新打开', async () => {
    setActivePinia(createPinia());
    const store = useAuditStore();
    store.openExportDialog('operation');
    store.exportError = '导出失败，未生成文件。请稍后重试；如持续失败请联系管理员。';
    store.exportErrorCode = 170003;

    store.closeExportDialog();

    expect(store.exportOpen).toBe(false);
    expect(store.exportError).toBe('');
    expect(store.exportErrorCode).toBeNull();
  });
});
