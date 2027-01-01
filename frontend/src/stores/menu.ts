import { defineStore } from 'pinia';

import {
  createMenu,
  deleteMenu,
  getMenuTree,
  updateMenu,
  updateMenuStatus,
  type CreateMenuRequest,
  type DeleteMenuResult,
  type MenuEnableStatus,
  type MenuIdVersion,
  type MenuStatusResult,
  type MenuTreeNode,
  type MenuType,
  type MenuWriteResult,
  type UpdateMenuRequest,
  type UpdateMenuStatusRequest,
} from '@/api/menu';
import { createIdempotencyKey, isBusinessError } from '@/api/http';
import {
  collectAncestorIds,
  collectMenuCount,
  collectParentIds,
  findMenuById,
} from '@/views/menu/menuFormat';

export type MenuTypeFilter = MenuType | 'ALL';
export type MenuStatusFilter = MenuEnableStatus | 'ALL';

export type PendingMenuWrite =
  | {
      type: 'create';
      idempotencyKey: string;
      input: CreateMenuRequest;
    }
  | {
      type: 'update';
      idempotencyKey: string;
      menuId: string;
      input: UpdateMenuRequest;
    }
  | {
      type: 'status';
      idempotencyKey: string;
      menuId: string;
      input: UpdateMenuStatusRequest;
    }
  | {
      type: 'delete';
      idempotencyKey: string;
      menuId: string;
      version: number;
    };

export interface RetryMenuWriteResult {
  type: PendingMenuWrite['type'];
  result: MenuWriteResult<MenuIdVersion | MenuStatusResult | DeleteMenuResult>;
}

interface MenuState {
  tree: MenuTreeNode[];
  initializing: boolean;
  loading: boolean;
  requestSeq: number;
  errorCode: number | null;
  errorMessage: string;
  searchKeyword: string;
  typeFilter: MenuTypeFilter;
  statusFilter: MenuStatusFilter;
  expandedIds: string[];
  expandedInitialized: boolean;
  submitting: boolean;
  pendingWrite: PendingMenuWrite | null;
}

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const useMenuStore = defineStore('menu', {
  state: (): MenuState => ({
    tree: [],
    initializing: true,
    loading: false,
    requestSeq: 0,
    errorCode: null,
    errorMessage: '',
    searchKeyword: '',
    typeFilter: 'ALL',
    statusFilter: 'ALL',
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
      return collectMenuCount(state.tree);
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
        const result = await getMenuTree();
        if (requestId !== this.requestSeq) {
          return;
        }
        this.tree = result.menus;
        if (!this.expandedInitialized) {
          this.expandedIds = collectParentIds(result.menus);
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
    setTypeFilter(filter: MenuTypeFilter): void {
      this.typeFilter = filter;
    },
    setStatusFilter(filter: MenuStatusFilter): void {
      this.statusFilter = filter;
    },
    clearFilters(): void {
      this.searchKeyword = '';
      this.typeFilter = 'ALL';
      this.statusFilter = 'ALL';
    },
    toggleExpanded(menuId: string): void {
      if (this.expandedIds.includes(menuId)) {
        this.expandedIds = this.expandedIds.filter((id) => id !== menuId);
        return;
      }
      this.expandedIds = [...this.expandedIds, menuId];
    },
    expandAncestorsTo(menuId: string): void {
      const ancestorIds = collectAncestorIds(this.tree, menuId);
      if (ancestorIds.length === 0) {
        return;
      }
      const merged = new Set([...this.expandedIds, ...ancestorIds]);
      this.expandedIds = Array.from(merged);
    },
    async createMenu(input: CreateMenuRequest): Promise<MenuWriteResult<MenuIdVersion>> {
      this.pendingWrite = {
        type: 'create',
        idempotencyKey: createIdempotencyKey(),
        input,
      };
      return (await this.submitPendingWrite()) as MenuWriteResult<MenuIdVersion>;
    },
    async updateMenu(menuId: string, input: UpdateMenuRequest): Promise<MenuWriteResult<MenuIdVersion>> {
      this.pendingWrite = {
        type: 'update',
        idempotencyKey: createIdempotencyKey(),
        menuId,
        input,
      };
      return (await this.submitPendingWrite()) as MenuWriteResult<MenuIdVersion>;
    },
    async updateMenuStatus(
      menuId: string,
      input: UpdateMenuStatusRequest,
    ): Promise<MenuWriteResult<MenuStatusResult>> {
      this.pendingWrite = {
        type: 'status',
        idempotencyKey: createIdempotencyKey(),
        menuId,
        input,
      };
      return (await this.submitPendingWrite()) as MenuWriteResult<MenuStatusResult>;
    },
    async deleteMenu(menuId: string, version: number): Promise<MenuWriteResult<DeleteMenuResult>> {
      this.pendingWrite = {
        type: 'delete',
        idempotencyKey: createIdempotencyKey(),
        menuId,
        version,
      };
      return (await this.submitPendingWrite()) as MenuWriteResult<DeleteMenuResult>;
    },
    async retryPendingWrite(): Promise<RetryMenuWriteResult> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的菜单写操作');
      }
      const result = await this.submitPendingWrite();
      return { type: pending.type, result };
    },
    async submitPendingWrite(): Promise<MenuWriteResult<MenuIdVersion | MenuStatusResult | DeleteMenuResult>> {
      const pending = this.pendingWrite;
      if (!pending) {
        throw new Error('没有待重试的菜单写操作');
      }
      this.submitting = true;
      try {
        let result: MenuWriteResult<MenuIdVersion | MenuStatusResult | DeleteMenuResult>;
        if (pending.type === 'create') {
          result = await createMenu(pending.input, pending.idempotencyKey);
        } else if (pending.type === 'update') {
          result = await updateMenu(pending.menuId, pending.input, pending.idempotencyKey);
        } else if (pending.type === 'status') {
          result = await updateMenuStatus(pending.menuId, pending.input, pending.idempotencyKey);
        } else {
          result = await deleteMenu(pending.menuId, pending.version, pending.idempotencyKey);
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
    findNode(menuId: string): MenuTreeNode | null {
      return findMenuById(this.tree, menuId);
    },
  },
});

function isNetworkFailure(error: unknown): boolean {
  return isBusinessError(error) && error.code === -1;
}
