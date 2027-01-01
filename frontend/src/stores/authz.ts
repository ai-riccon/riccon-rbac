import { defineStore } from 'pinia';

import { getCurrentMenus, getCurrentPermissions, type MenuTreeNode } from '@/api/authz';
import { isBusinessError } from '@/api/http';
import { firstVisibleLeafRoute } from '@/layout/navigation';

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

interface AuthzState {
  permissionCodes: string[];
  menus: MenuTreeNode[];
  loaded: boolean;
  loading: boolean;
  errorCode: number | null;
  errorMessage: string;
  requestSeq: number;
  lastAvailableRoute: string | null;
  missingPermission: string | null;
}

function isIgnoredAvailableRoute(path: string): boolean {
  return (
    path === '/'
    || path.startsWith('/login')
    || path.startsWith('/password')
    || path.startsWith('/forbidden')
  );
}

export const useAuthzStore = defineStore('authz', {
  state: (): AuthzState => ({
    permissionCodes: [],
    menus: [],
    loaded: false,
    loading: false,
    errorCode: null,
    errorMessage: '',
    requestSeq: 0,
    lastAvailableRoute: null,
    missingPermission: null,
  }),
  getters: {
    hasPermission: (state) => (permissionCode: string): boolean =>
      permissionCode.length > 0 && state.permissionCodes.includes(permissionCode),
    firstVisibleLeafRoute(state): string | null {
      return firstVisibleLeafRoute(state.menus, state.permissionCodes);
    },
  },
  actions: {
    /**
     * 实时刷新权限集合与可见菜单：每次导航或 100003 响应后重新请求服务端，
     * 失败时清空授权结果并按默认拒绝记录错误码。
     */
    async refresh(): Promise<boolean> {
      const requestId = this.requestSeq + 1;
      this.requestSeq = requestId;
      this.loading = true;
      this.errorCode = null;
      this.errorMessage = '';
      try {
        const [permissions, menus] = await Promise.all([
          getCurrentPermissions(),
          getCurrentMenus(),
        ]);
        if (requestId !== this.requestSeq) {
          return false;
        }
        this.permissionCodes = [...permissions.permissionCodes];
        this.menus = menus.menus;
        this.loaded = true;
        return true;
      } catch (error) {
        if (requestId !== this.requestSeq) {
          return false;
        }
        this.permissionCodes = [];
        this.menus = [];
        this.loaded = false;
        if (isBusinessError(error)) {
          this.errorCode = error.code;
          this.errorMessage = error.message;
        } else {
          this.errorCode = -1;
          this.errorMessage = error instanceof Error && error.message
            ? error.message
            : NETWORK_ERROR_MESSAGE;
        }
        return false;
      } finally {
        if (requestId === this.requestSeq) {
          this.loading = false;
        }
      }
    },
    recordAvailableRoute(fullPath: string): void {
      if (!fullPath || isIgnoredAvailableRoute(fullPath)) {
        return;
      }
      this.lastAvailableRoute = fullPath;
    },
    recordDeniedPermission(permissionCode?: string | null): void {
      const normalized = typeof permissionCode === 'string' ? permissionCode.trim() : '';
      this.missingPermission = normalized.length > 0 ? normalized : null;
    },
    clearDeniedPermission(): void {
      this.missingPermission = null;
    },
    reset(): void {
      this.$reset();
    },
  },
});
