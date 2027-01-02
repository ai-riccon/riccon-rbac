import { nextTick, onBeforeUnmount, ref, watch, type Ref } from 'vue';

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(',');

const overlayStack: symbol[] = [];

function getFocusableElements(root: HTMLElement): HTMLElement[] {
  return Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR)).filter(
    (element) => !element.hasAttribute('disabled') && element.getAttribute('aria-hidden') !== 'true',
  );
}

/**
 * 审计详情抽屉、完整账号与导出弹窗共用的键盘与焦点管理：打开聚焦初始控件或弹窗、
 * Tab 循环、Esc 仅由最上层覆盖层关闭、关闭后焦点与滚动位置返回触发前状态。
 */
export function useAuditOverlayFocus(
  isOpen: () => boolean,
  onClose: () => void,
  initialFocus?: () => HTMLElement | null,
): Ref<HTMLElement | null> {
  const containerRef = ref<HTMLElement | null>(null);
  let token: symbol | null = null;
  let previousFocus: HTMLElement | null = null;
  let previousOverflow = '';
  let previousScroll = { x: 0, y: 0 };

  function trapTab(event: KeyboardEvent): void {
    const root = containerRef.value;
    if (!root) {
      return;
    }
    const focusable = getFocusableElements(root);
    if (focusable.length === 0) {
      event.preventDefault();
      root.focus();
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    const active = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const inside = active !== null && active !== root && root.contains(active);
    if (event.shiftKey) {
      if (!inside || active === first) {
        event.preventDefault();
        last.focus();
      }
    } else if (!inside || active === last) {
      event.preventDefault();
      first.focus();
    }
  }

  function handleKeydown(event: KeyboardEvent): void {
    if (!token || overlayStack[overlayStack.length - 1] !== token) {
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      onClose();
      return;
    }
    if (event.key === 'Tab') {
      trapTab(event);
    }
  }

  function activate(): void {
    if (token) {
      return;
    }
    token = Symbol('audit-overlay');
    overlayStack.push(token);
    previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    previousScroll = { x: window.scrollX, y: window.scrollY };
    previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', handleKeydown);
    void nextTick(() => {
      const target = initialFocus?.() ?? containerRef.value;
      target?.focus();
    });
  }

  function deactivate(): void {
    if (!token) {
      return;
    }
    const index = overlayStack.indexOf(token);
    if (index >= 0) {
      overlayStack.splice(index, 1);
    }
    token = null;
    document.removeEventListener('keydown', handleKeydown);
    document.body.style.overflow = previousOverflow;
    if (window.scrollX !== previousScroll.x || window.scrollY !== previousScroll.y) {
      try {
        window.scrollTo(previousScroll.x, previousScroll.y);
      } catch {
        // 测试环境不支持 scrollTo 时忽略，滚动位置仍由浏览器在真实页面恢复。
      }
    }
    const target = previousFocus;
    previousFocus = null;
    if (target?.isConnected) {
      target.focus();
    }
  }

  watch(
    isOpen,
    (open) => {
      if (open) {
        activate();
      } else {
        deactivate();
      }
    },
    { immediate: true, flush: 'post' },
  );

  onBeforeUnmount(deactivate);

  return containerRef;
}
