import { watch, type App, type Directive, type DirectiveBinding } from 'vue';

import { useAuthzStore } from '@/stores/authz';

export type PermissionValue = string | string[] | null | undefined;

interface DirectiveState {
  binding: DirectiveBinding<PermissionValue>;
  stop: () => void;
}

const states = new WeakMap<HTMLElement, DirectiveState>();
const installedApps = new WeakSet<App>();

/**
 * 判定权限指令绑定值是否满足：默认全部满足，使用 .any 修饰符时任一满足；
 * 空值一律按默认拒绝处理。
 */
export function isPermissionGranted(
  value: PermissionValue,
  modifiers: Partial<Record<string, boolean>> | undefined,
  hasPermission: (permissionCode: string) => boolean,
): boolean {
  const rawCodes = Array.isArray(value) ? value : typeof value === 'string' ? [value] : [];
  const codes = rawCodes.map((code) => code.trim()).filter((code) => code.length > 0);
  if (codes.length === 0) {
    return false;
  }
  return modifiers?.any === true
    ? codes.some((code) => hasPermission(code))
    : codes.every((code) => hasPermission(code));
}

function applyPermission(
  el: HTMLElement,
  binding: DirectiveBinding<PermissionValue>,
  hasPermission: (permissionCode: string) => boolean,
): void {
  const granted = isPermissionGranted(binding.value, binding.modifiers, hasPermission);
  if (granted) {
    el.hidden = false;
    el.removeAttribute('hidden');
    el.style.display = '';
    el.removeAttribute('aria-hidden');
    el.removeAttribute('data-permission-denied');
    return;
  }
  el.hidden = true;
  el.setAttribute('hidden', '');
  el.style.display = 'none';
  el.setAttribute('aria-hidden', 'true');
  el.setAttribute('data-permission-denied', 'true');
}

/**
 * v-permission 按钮显示控制指令：按权限标识集合隐藏无权限元素，并在权限集合刷新后响应式更新；
 * 仅作体验控制，服务端权限校验始终是最终安全边界。
 */
export const vPermission: Directive<HTMLElement, PermissionValue> = {
  mounted(el, binding) {
    const store = useAuthzStore();
    const state: DirectiveState = { binding, stop: () => undefined };
    applyPermission(el, binding, (code) => store.hasPermission(code));
    state.stop = watch(
      () => store.permissionCodes.join('\u0000'),
      () => applyPermission(el, state.binding, (code) => store.hasPermission(code)),
      { flush: 'post' },
    );
    states.set(el, state);
  },
  updated(el, binding) {
    const state = states.get(el);
    if (!state) {
      return;
    }
    state.binding = binding;
    const store = useAuthzStore();
    applyPermission(el, binding, (code) => store.hasPermission(code));
  },
  unmounted(el) {
    const state = states.get(el);
    if (state) {
      state.stop();
      states.delete(el);
    }
  },
};

/**
 * 向 Vue 应用幂等注册全局 v-permission 指令。
 */
export function installPermissionDirective(app: App): void {
  if (installedApps.has(app)) {
    return;
  }
  installedApps.add(app);
  app.directive('permission', vPermission);
}
