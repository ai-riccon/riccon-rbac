import { nextTick, watch, type Ref } from 'vue';

export interface DialogFocusOptions {
  open: () => boolean;
  rootRef: Ref<HTMLElement | null>;
  initialFocus?: () => HTMLElement | null;
  onEscape: () => void;
}

/**
 * 自定义弹窗/抽屉焦点管理：打开时聚焦、Tab 圈定、Esc 关闭、关闭后返回触发元素。
 */
export function useDialogFocus(options: DialogFocusOptions) {
  let previous: HTMLElement | null = null;

  watch(
    options.open,
    async (isOpen) => {
      if (isOpen) {
        previous = document.activeElement instanceof HTMLElement ? document.activeElement : null;
        await nextTick();
        const target = options.initialFocus?.() ?? options.rootRef.value;
        target?.focus();
      } else if (previous) {
        const restore = previous;
        previous = null;
        await nextTick();
        if (restore.isConnected) {
          restore.focus();
        }
      }
    },
    { immediate: true },
  );

  function onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      options.onEscape();
      return;
    }
    if (event.key !== 'Tab' || !options.rootRef.value) {
      return;
    }
    const focusable = Array.from(options.rootRef.value.querySelectorAll<HTMLElement>(
      'button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), '
      + '[href], [tabindex]:not([tabindex="-1"])',
    ));
    if (focusable.length === 0) {
      event.preventDefault();
      options.rootRef.value.focus();
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    const active = document.activeElement;
    if (event.shiftKey) {
      if (active === first || !options.rootRef.value.contains(active)) {
        event.preventDefault();
        event.stopPropagation();
        last.focus();
      }
    } else if (active === last || !options.rootRef.value.contains(active)) {
      event.preventDefault();
      event.stopPropagation();
      first.focus();
    }
  }

  return { onKeydown };
}
