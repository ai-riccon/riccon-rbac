import { onBeforeUnmount, onMounted, type Ref } from 'vue';

export interface ParamOverlayFocusOptions {
  containerRef: Ref<HTMLElement | null>;
  initialFocusRef: Ref<HTMLElement | null>;
  returnFocusTo?: () => HTMLElement | null | undefined;
}

const FOCUSABLE_SELECTOR = [
  'button:not([disabled])',
  'input:not([disabled])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  'a[href]',
  '[tabindex]:not([tabindex="-1"])',
].join(',');

const overlayStack: HTMLElement[] = [];

/**
 * 参数抽屉与对话框共享的焦点管理：打开时聚焦首个输入或取消按钮，Tab 在容器内循环，关闭后返回触发元素。
 */
export function useParamOverlayFocus(options: ParamOverlayFocusOptions): void {
  function focusableElements(): HTMLElement[] {
    const container = options.containerRef.value;
    if (!container) {
      return [];
    }
    return Array.from(container.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR)).filter(
      (element) => !element.hasAttribute('hidden') && element.getAttribute('aria-hidden') !== 'true',
    );
  }

  function handleKeydown(event: KeyboardEvent): void {
    if (event.key !== 'Tab') {
      return;
    }
    const container = options.containerRef.value;
    if (!container || overlayStack[overlayStack.length - 1] !== container) {
      return;
    }
    const elements = focusableElements();
    if (elements.length === 0) {
      event.preventDefault();
      return;
    }
    const first = elements[0];
    const last = elements[elements.length - 1];
    const active = document.activeElement;
    if (event.shiftKey) {
      if (active === first || !elements.includes(active as HTMLElement)) {
        event.preventDefault();
        last.focus();
      }
      return;
    }
    if (active === last || !elements.includes(active as HTMLElement)) {
      event.preventDefault();
      first.focus();
    }
  }

  onMounted(() => {
    const container = options.containerRef.value;
    if (container) {
      overlayStack.push(container);
    }
    const initial = options.initialFocusRef.value;
    if (initial && !initial.hasAttribute('disabled')) {
      initial.focus();
    } else {
      focusableElements()[0]?.focus();
    }
    document.addEventListener('keydown', handleKeydown);
  });

  onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleKeydown);
    const container = options.containerRef.value;
    if (container) {
      const index = overlayStack.lastIndexOf(container);
      if (index >= 0) {
        overlayStack.splice(index, 1);
      }
    }
    const target = options.returnFocusTo?.();
    if (target) {
      target.focus();
    }
  });
}
