import { defineStore } from 'pinia';

import {
  createDept,
  deleteDept,
  getDeptTree,
  updateDept,
  type CreateDeptRequest,
  type DeptIdVersion,
  type DeptTreeNode,
  type DeptWriteResult,
  type UpdateDeptRequest,
} from '@/api/dept';
import { createIdempotencyKey, isBusinessError } from '@/api/http';
import {
  collectAncestorIds,
  collectDeptCount,
  collectParentIds,
  findDeptById,
} from '@/views/dept/deptFormat';

export type PendingDeptWrite =
  | {
      type: 'create';
      idempotencyKey: string;
      input: CreateDeptRequest;
    }
  | {
      type: 'update';
      idempotencyKey: string;
      deptId: string;
      input: UpdateDeptRequest;
    }
  | {
      type: 'delete';
      idempotencyKey: string;
      deptId: string;
      version: number;
    };

export interface RetryDeptWriteResult {
  type: PendingDeptWrite['type'];
  result: DeptWriteResult<DeptIdVersion | null>;
}

interface DeptState {
  tree: DeptTreeNode[];
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  searchKeyword: string;
  expandedIds: string[];
  expandedInitialized: boolean;
  submitting: boolean;
  pendingWrite: PendingDeptWrite | null;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useDeptStore = defineStore('dept', {
  state: (): DeptState => ({
    tree: [],
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    searchKeyword: '',
    expandedIds: [],
    expandedInitialized: false,
    submitting: false,
    pendingWrite: null,
  }),
  getters: {
    isForbidden(state): boolean {
      return state.errorCode === 100003;
    },
    totalCount(state): number {
      return collectDeptCount(state.tree);
    },
    hasPendingWriteRetry(state): boolean {
      return state.pendingWrite !== null;
    },
  },
  actions: {
    async loadTree(): Promise<void> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.initializing = false;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const result = await getDeptTree();
        if (requestId !== this.requestSeq) {
          return;
        }
        this.tree = result.depts;
        if (!this.expandedInitialized) {
          this.expandedIds = collectParentIds(result.depts);
          this.expandedInitialized = true;
        }
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return;
        }
        this.tree = [];
        this.expandedIds = [];
        this.expandedInitialized = false;
        this.recordError(error);
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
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
    setSearchKeyword(keyword: string): void {
      this.searchKeyword = keyword;
    },
    toggleExpanded(deptId: string): void {
      if (this.expandedIds.includes(deptId)) {
        this.expandedIds = this.expandedIds.filter((id) => id !== deptId);
        return;
      }
      this.expandedIds = [...this.expandedIds, deptId];
    },
    expandAncestorsTo(deptId: string): void {
      const ancestorIds = collectAncestorIds(this.tree, deptId);
      if (ancestorIds.length === 0) {
        return;
      }
      const merged = new Set([...this.expandedIds, ...ancestorIds]);
      this.expandedIds = Array.from(merged);
    },
    async createDept(input: CreateDeptRequest): Promise<DeptWriteResult<DeptIdVersion>> {
      this.pendingWrite = {
        type: 'create',
        idempotencyKey: createIdempotencyKey(),
        input,
      };
      return (await this.submitPendingWrite()) as DeptWriteResult<DeptIdVersion>;
    },
    async updateDept(deptId: string, input: UpdateDeptRequest): Promise<DeptWriteResult<DeptIdVersion>> {
      this.pendingWrite = {
        type: 'update',
        idempotencyKey: createIdempotencyKey(),
        deptId,
        input,
      };
      return (await this.submitPendingWrite()) as DeptWriteResult<DeptIdVersion>;
    },
    async deleteDept(deptId: string, version: number): Promise<DeptWriteResult<null>> {
      this.pendingWrite = {
        type: 'delete',
        idempotencyKey: createIdempotencyKey(),
        deptId,
        version,
      };
      return (await this.submitPendingWrite()) as DeptWriteResult<null>;
    },
    async retryPendingWrite(): Promise<RetryDeptWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的部门写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<DeptWriteResult<DeptIdVersion | null>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的部门写操作');
      }
      this.submitting = true;
      try {
        let result: DeptWriteResult<DeptIdVersion | null>;
        if (pending.type === 'create') {
          result = await createDept(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'update') {
          result = await updateDept(pending.deptId, pending.input, pending.idempotencyKey);
        } else {
          result = await deleteDept(pending.deptId, pending.version, pending.idempotencyKey);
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
    findNode(deptId: string): DeptTreeNode | null {
      return findDeptById(this.tree, deptId);
    },
  },
});

function isNetworkFailure(error: unknown): boolean {
  return isBusinessError(error) && error.code === -1;
}
