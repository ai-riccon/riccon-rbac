import { onScopeDispose } from 'vue';

import { useAuthzStore } from '@/stores/authz';
import { useMenuStore } from '@/stores/menu';

const MENU_WRITE_ACTIONS = new Set([
  'createMenu',
  'updateMenu',
  'updateMenuStatus',
  'deleteMenu',
  'retryPendingWrite',
]);

/**
 * 订阅菜单写操作：写操作成功后实时刷新当前用户权限集合与可见菜单，联动管理端导航与按钮显示；
 * 授权结果不缓存，组件或作用域销毁时解除订阅。
 */
export function useMenuStatusAuthorizationRefresh(): void {
  const menuStore = useMenuStore();
  const authzStore = useAuthzStore();
  const stop = menuStore.$onAction(({ name, after }) => {
    if (!MENU_WRITE_ACTIONS.has(name)) {
      return;
    }
    after(() => {
      void authzStore.refresh();
    });
  });
  onScopeDispose(stop);
}
