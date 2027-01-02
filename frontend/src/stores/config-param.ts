import { defineStore } from 'pinia';

import {
  createParam,
  deleteParam,
  listParams,
  updateParam,
  updateParamStatus,
  type CreateParamRequest,
  type ParamEnableStatus,
  type ParamIdVersion,
  type ParamItem,
  type ParamStatusResult,
  type ParamWriteResult,
  type UpdateParamRequest,
  type UpdateParamStatusRequest,
} from '@/api/config-param';
import { createIdempotencyKey, isBusinessError } from '@/api/http';

export interface ParamFilters {
  paramName: string;
  paramCode: string;
  enableStatus: ParamEnableStatus | 'ALL';
}

export type PendingConfigParamWrite =
  | { type: 'createParam'; idempotencyKey: string; input: CreateParamRequest }
  | { type: 'updateParam'; idempotencyKey: string; paramId: string; input: UpdateParamRequest }
  | {
    type: 'updateParamStatus';
    idempotencyKey: string;
    paramId: string;
    input: UpdateParamStatusRequest;
  }
  | { type: 'deleteParam'; idempotencyKey: string; paramId: string; version: number };

export type ParamWritePayload = ParamIdVersion | ParamStatusResult | null;

export interface RetryConfigParamWriteResult {
  type: PendingConfigParamWrite['type'];
  result: ParamWriteResult<ParamWritePayload>;
}

interface ConfigParamState {
  list: ParamItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  filters: ParamFilters;
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  submitting: boolean;
  pendingWrite: PendingConfigParamWrite | null;
}

const DEFAULT_FILTERS: ParamFilters = { paramName: '', paramCode: '', enableStatus: 'ALL' };
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useConfigParamStore = defineStore('config-param', {
  state: (): ConfigParamState => ({
    list: [],
    total: 0,
    pageNum: 1,
    pageSize: 20,
    filters: { ...DEFAULT_FILTERS },
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    submitting: false,
    pendingWrite: null,
  }),
  getters: {
    isForbidden(state): boolean {
      return state.errorCode === 100003;
    },
    hasPendingWrite(state): boolean {
      return state.pendingWrite !== null;
    },
  },
  actions: {
    setFilters(next: Partial<ParamFilters>): void {
      this.filters = { ...this.filters, ...next };
    },
    clearFilters(): void {
      this.filters = { ...DEFAULT_FILTERS };
    },
    setPageNum(pageNum: number): void {
      this.pageNum = Math.max(1, pageNum);
    },
    setPageSize(pageSize: number): void {
      this.pageSize = pageSize;
      this.pageNum = 1;
    },
    async loadParams(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const result = await listParams({
          paramName: this.filters.paramName.trim() || undefined,
          paramCode: this.filters.paramCode.trim() || undefined,
          enableStatus: this.filters.enableStatus === 'ALL' ? undefined : this.filters.enableStatus,
          pageNum: this.pageNum,
          pageSize: this.pageSize,
        });
        if (requestId !== this.requestSeq) {
          return;
        }
        this.list = result.list;
        this.total = result.total;
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return;
        }
        this.list = [];
        this.total = 0;
        this.recordError(error);
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
          this.initializing = false;
        }
      }
    },
    recordError(error: unknown): void {
      if (isBusinessError(error)) {
        this.errorCode = error.code;
        this.errorMessage = error.message;
        return;
      }
      this.errorCode = -1;
      this.errorMessage = error instanceof Error ? error.message : NETWORK_ERROR_MESSAGE;
    },
    async createParam(input: CreateParamRequest): Promise<ParamWriteResult<ParamIdVersion>> {
      this.pendingWrite = { type: 'createParam', idempotencyKey: createIdempotencyKey(), input };
      return (await this.submitPendingWrite()) as ParamWriteResult<ParamIdVersion>;
    },
    async updateParam(
      paramId: string,
      input: UpdateParamRequest,
    ): Promise<ParamWriteResult<ParamIdVersion>> {
      this.pendingWrite = { type: 'updateParam', idempotencyKey: createIdempotencyKey(), paramId, input };
      return (await this.submitPendingWrite()) as ParamWriteResult<ParamIdVersion>;
    },
    async updateParamStatus(
      paramId: string,
      input: UpdateParamStatusRequest,
    ): Promise<ParamWriteResult<ParamStatusResult>> {
      this.pendingWrite = { type: 'updateParamStatus', idempotencyKey: createIdempotencyKey(), paramId, input };
      return (await this.submitPendingWrite()) as ParamWriteResult<ParamStatusResult>;
    },
    async deleteParam(paramId: string, version: number): Promise<ParamWriteResult<null>> {
      this.pendingWrite = { type: 'deleteParam', idempotencyKey: createIdempotencyKey(), paramId, version };
      return (await this.submitPendingWrite()) as ParamWriteResult<null>;
    },
    async retryPendingWrite(): Promise<RetryConfigParamWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的参数写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<ParamWriteResult<ParamWritePayload>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待提交的参数写操作');
      }
      this.submitting = true;
      try {
        let result: ParamWriteResult<ParamWritePayload>;
        if (pending.type === 'createParam') {
          result = await createParam(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'updateParam') {
          result = await updateParam(pending.paramId, pending.input, pending.idempotencyKey);
        } else if (pending.type === 'updateParamStatus') {
          result = await updateParamStatus(pending.paramId, pending.input, pending.idempotencyKey);
        } else {
          result = await deleteParam(pending.paramId, pending.version, pending.idempotencyKey);
        }
        this.pendingWrite = null;
        return result;
      } catch (error) {
        if (!isNetworkFailure(error)) {
          this.pendingWrite = null;
        }
        throw error;
      } finally {
        this.submitting = false;
      }
    },
  },
});

function isNetworkFailure(error: unknown): boolean {
  return isBusinessError(error) && error.code === -1;
}
