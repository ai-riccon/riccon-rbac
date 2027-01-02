import { defineStore } from 'pinia';

import {
  createDictItem,
  createDictType,
  deleteDictItem,
  deleteDictType,
  getDictTypes,
  listDictItems,
  updateDictItem,
  updateDictType,
  type CreateDictItemRequest,
  type CreateDictTypeRequest,
  type DictEnableStatus,
  type DictItemIdVersion,
  type DictItemItem,
  type DictItemPage,
  type DictTypeIdVersion,
  type DictTypeItem,
  type DictTypePage,
  type DictWriteResult,
  type UpdateDictItemRequest,
  type UpdateDictTypeRequest,
} from '@/api/config-dict';
import { createIdempotencyKey, isBusinessError } from '@/api/http';
import type { DictExistenceStatus } from '@/views/config/dict/configDictFormat';

export interface DictTypeFilters {
  dictName: string;
  dictCode: string;
  enableStatus: DictEnableStatus | 'ALL';
}

export interface DictItemFilters {
  itemLabel: string;
  itemValue: string;
}

export type PendingConfigDictWrite =
  | { type: 'createDictType'; idempotencyKey: string; input: CreateDictTypeRequest }
  | { type: 'updateDictType'; idempotencyKey: string; dictTypeId: string; input: UpdateDictTypeRequest }
  | { type: 'deleteDictType'; idempotencyKey: string; dictTypeId: string; version: number }
  | { type: 'createDictItem'; idempotencyKey: string; dictTypeId: string; input: CreateDictItemRequest }
  | { type: 'updateDictItem'; idempotencyKey: string; dictItemId: string; input: UpdateDictItemRequest }
  | { type: 'deleteDictItem'; idempotencyKey: string; dictItemId: string; version: number };

export type DictWritePayload = DictTypeIdVersion | DictItemIdVersion | null;

export interface RetryConfigDictWriteResult {
  type: PendingConfigDictWrite['type'];
  result: DictWriteResult<DictWritePayload>;
}

interface ConfigDictState {
  typeList: DictTypeItem[];
  typeTotal: number;
  typePageNum: number;
  typePageSize: number;
  typeFilters: DictTypeFilters;
  selectedTypeId: string | null;
  selectedType: DictTypeItem | null;
  typeInitializing: boolean;
  typeLoading: boolean;
  typeRequestSeq: number;
  typeErrorCode: number | null;
  typeErrorMessage: string;
  itemList: DictItemItem[];
  itemTotal: number;
  itemPageNum: number;
  itemPageSize: number;
  itemFilters: DictItemFilters;
  itemLoading: boolean;
  itemRequestSeq: number;
  itemErrorCode: number | null;
  itemErrorMessage: string;
  existenceStatusById: Record<string, DictExistenceStatus>;
  existenceTotalById: Record<string, number | null>;
  submitting: boolean;
  pendingWrite: PendingConfigDictWrite | null;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useConfigDictStore = defineStore('config-dict', {
  state: (): ConfigDictState => ({
    typeList: [],
    typeTotal: 0,
    typePageNum: 1,
    typePageSize: 20,
    typeFilters: { dictName: '', dictCode: '', enableStatus: 'ALL' },
    selectedTypeId: null,
    selectedType: null,
    typeInitializing: true,
    typeLoading: false,
    typeRequestSeq: 0,
    typeErrorCode: null,
    typeErrorMessage: '',
    itemList: [],
    itemTotal: 0,
    itemPageNum: 1,
    itemPageSize: 20,
    itemFilters: { itemLabel: '', itemValue: '' },
    itemLoading: false,
    itemRequestSeq: 0,
    itemErrorCode: null,
    itemErrorMessage: '',
    existenceStatusById: {},
    existenceTotalById: {},
    submitting: false,
    pendingWrite: null,
  }),
  getters: {
    isTypeForbidden(state): boolean {
      return state.typeErrorCode === 100003;
    },
    hasPendingWrite(state): boolean {
      return state.pendingWrite !== null;
    },
  },
  actions: {
    setTypeFilters(next: Partial<DictTypeFilters>): void {
      this.typeFilters = { ...this.typeFilters, ...next };
    },
    clearTypeFilters(): void {
      this.typeFilters = { dictName: '', dictCode: '', enableStatus: 'ALL' };
    },
    setTypePageNum(pageNum: number): void {
      this.typePageNum = Math.max(1, pageNum);
    },
    setTypePageSize(pageSize: number): void {
      this.typePageSize = pageSize;
      this.typePageNum = 1;
    },
    setItemFilters(next: Partial<DictItemFilters>): void {
      this.itemFilters = { ...this.itemFilters, ...next };
    },
    clearItemFilters(): void {
      this.itemFilters = { itemLabel: '', itemValue: '' };
    },
    setItemPageNum(pageNum: number): void {
      this.itemPageNum = Math.max(1, pageNum);
    },
    setItemPageSize(pageSize: number): void {
      this.itemPageSize = pageSize;
      this.itemPageNum = 1;
    },
    async loadDictTypes(): Promise<void> {
      const requestId = this.typeRequestSeq + 1;
      this.typeRequestSeq = requestId;
      this.typeLoading = true;
      this.typeInitializing = false;
      this.typeErrorCode = null;
      this.typeErrorMessage = '';
      try {
        const result = await getDictTypes({
          dictName: this.typeFilters.dictName.trim() || undefined,
          dictCode: this.typeFilters.dictCode.trim() || undefined,
          enableStatus: this.typeFilters.enableStatus === 'ALL' ? undefined : this.typeFilters.enableStatus,
          pageNum: this.typePageNum,
          pageSize: this.typePageSize,
        });
        if (requestId !== this.typeRequestSeq) {
          return;
        }
        this.applyTypeList(result);
      } catch (error) {
        if (requestId !== this.typeRequestSeq) {
          return;
        }
        this.typeList = [];
        this.typeTotal = 0;
        this.recordTypeError(error);
      } finally {
        if (requestId === this.typeRequestSeq) {
          this.typeLoading = false;
          this.typeInitializing = false;
        }
      }
    },
    applyTypeList(result: DictTypePage): void {
      this.typeList = result.list;
      this.typeTotal = result.total;
      if (this.selectedTypeId) {
        const refreshed = result.list.find((item) => item.dictTypeId === this.selectedTypeId);
        if (refreshed) {
          this.selectedType = refreshed;
        }
      }
    },
    recordTypeError(error: unknown): void {
      if (isBusinessError(error)) {
        this.typeErrorCode = error.code;
        this.typeErrorMessage = error.message;
        return;
      }
      this.typeErrorCode = -1;
      this.typeErrorMessage = error instanceof Error ? error.message : NETWORK_ERROR_MESSAGE;
    },
    async selectType(type: DictTypeItem): Promise<void> {
      this.selectedTypeId = type.dictTypeId;
      this.selectedType = type;
      this.itemFilters = { itemLabel: '', itemValue: '' };
      this.itemPageNum = 1;
      this.itemErrorCode = null;
      this.itemErrorMessage = '';
      this.itemList = [];
      this.itemTotal = 0;
      await Promise.all([
        this.loadItemExistence(type.dictTypeId),
        this.loadDictItems(),
      ]);
    },
    async loadItemExistence(dictTypeId: string): Promise<void> {
      this.existenceStatusById = { ...this.existenceStatusById, [dictTypeId]: 'loading' };
      this.existenceTotalById = { ...this.existenceTotalById, [dictTypeId]: null };
      try {
        const result = await listDictItems(dictTypeId, { pageNum: 1, pageSize: 1 });
        this.existenceStatusById = { ...this.existenceStatusById, [dictTypeId]: 'ready' };
        this.existenceTotalById = { ...this.existenceTotalById, [dictTypeId]: result.total };
      } catch {
        this.existenceStatusById = { ...this.existenceStatusById, [dictTypeId]: 'error' };
        this.existenceTotalById = { ...this.existenceTotalById, [dictTypeId]: null };
      }
    },
    async loadDictItems(): Promise<void> {
      const dictTypeId = this.selectedTypeId;
      if (!dictTypeId) {
        return;
      }
      const requestId = this.itemRequestSeq + 1;
      this.itemRequestSeq = requestId;
      this.itemLoading = true;
      this.itemErrorCode = null;
      this.itemErrorMessage = '';
      try {
        const result: DictItemPage = await listDictItems(dictTypeId, {
          itemLabel: this.itemFilters.itemLabel.trim() || undefined,
          itemValue: this.itemFilters.itemValue.trim() || undefined,
          pageNum: this.itemPageNum,
          pageSize: this.itemPageSize,
        });
        if (requestId !== this.itemRequestSeq) {
          return;
        }
        this.itemList = result.list;
        this.itemTotal = result.total;
      } catch (error) {
        if (requestId !== this.itemRequestSeq) {
          return;
        }
        this.itemList = [];
        this.itemTotal = 0;
        this.recordItemError(error);
      } finally {
        if (requestId === this.itemRequestSeq) {
          this.itemLoading = false;
        }
      }
    },
    recordItemError(error: unknown): void {
      if (isBusinessError(error)) {
        this.itemErrorCode = error.code;
        this.itemErrorMessage = error.message;
        return;
      }
      this.itemErrorCode = -1;
      this.itemErrorMessage = error instanceof Error ? error.message : NETWORK_ERROR_MESSAGE;
    },
    async createDictType(input: CreateDictTypeRequest): Promise<DictWriteResult<DictTypeIdVersion>> {
      this.pendingWrite = { type: 'createDictType', idempotencyKey: createIdempotencyKey(), input };
      return (await this.submitPendingWrite()) as DictWriteResult<DictTypeIdVersion>;
    },
    async updateDictType(
      dictTypeId: string,
      input: UpdateDictTypeRequest,
    ): Promise<DictWriteResult<DictTypeIdVersion>> {
      this.pendingWrite = { type: 'updateDictType', idempotencyKey: createIdempotencyKey(), dictTypeId, input };
      return (await this.submitPendingWrite()) as DictWriteResult<DictTypeIdVersion>;
    },
    async deleteDictType(dictTypeId: string, version: number): Promise<DictWriteResult<null>> {
      this.pendingWrite = { type: 'deleteDictType', idempotencyKey: createIdempotencyKey(), dictTypeId, version };
      return (await this.submitPendingWrite()) as DictWriteResult<null>;
    },
    async createDictItem(
      dictTypeId: string,
      input: CreateDictItemRequest,
    ): Promise<DictWriteResult<DictItemIdVersion>> {
      this.pendingWrite = { type: 'createDictItem', idempotencyKey: createIdempotencyKey(), dictTypeId, input };
      return (await this.submitPendingWrite()) as DictWriteResult<DictItemIdVersion>;
    },
    async updateDictItem(
      dictItemId: string,
      input: UpdateDictItemRequest,
    ): Promise<DictWriteResult<DictItemIdVersion>> {
      this.pendingWrite = { type: 'updateDictItem', idempotencyKey: createIdempotencyKey(), dictItemId, input };
      return (await this.submitPendingWrite()) as DictWriteResult<DictItemIdVersion>;
    },
    async deleteDictItem(dictItemId: string, version: number): Promise<DictWriteResult<null>> {
      this.pendingWrite = { type: 'deleteDictItem', idempotencyKey: createIdempotencyKey(), dictItemId, version };
      return (await this.submitPendingWrite()) as DictWriteResult<null>;
    },
    async retryPendingWrite(): Promise<RetryConfigDictWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的字典写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<DictWriteResult<DictWritePayload>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待提交的字典写操作');
      }
      this.submitting = true;
      try {
        let result: DictWriteResult<DictWritePayload>;
        if (pending.type === 'createDictType') {
          result = await createDictType(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'updateDictType') {
          result = await updateDictType(pending.dictTypeId, pending.input, pending.idempotencyKey);
        } else if (pending.type === 'deleteDictType') {
          result = await deleteDictType(pending.dictTypeId, pending.version, pending.idempotencyKey);
        } else if (pending.type === 'createDictItem') {
          result = await createDictItem(pending.dictTypeId, pending.input, pending.idempotencyKey);
        } else if (pending.type === 'updateDictItem') {
          result = await updateDictItem(pending.dictItemId, pending.input, pending.idempotencyKey);
        } else {
          result = await deleteDictItem(pending.dictItemId, pending.version, pending.idempotencyKey);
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
