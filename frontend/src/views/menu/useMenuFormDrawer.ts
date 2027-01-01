import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue';

import type { MenuTreeNode, MenuType } from '@/api/menu';
import {
  allowedMenuTypes,
  menuTypeLabel,
  validateMenuForm,
  type MenuField,
  type MenuFormErrors,
  type MenuFormMode,
  type MenuFormValues,
  type MenuParentOption,
} from '@/views/menu/menuFormat';

export interface MenuFormDrawerProps {
  mode: MenuFormMode;
  target?: MenuTreeNode | null;
  initialParentId?: string;
  parentOptions: MenuParentOption[];
  submitting?: boolean;
  submitError?: string;
  fieldErrors?: MenuFormErrors;
  showRefresh?: boolean;
  canRetry?: boolean;
  returnFocusTo?: HTMLElement | null;
}

export interface MenuFormDrawerCallbacks {
  submit: (values: MenuFormValues) => void;
  cancel: () => void;
  retry: () => void;
  refresh: () => void;
}

export interface MenuTypeOption {
  value: MenuType;
  label: string;
}

export function useMenuFormDrawer(
  props: MenuFormDrawerProps,
  callbacks: MenuFormDrawerCallbacks,
) {
  const form = reactive<MenuFormValues>({
    parentId: '0',
    menuType: 'DIRECTORY',
    menuName: '',
    permissionCode: '',
    displayOrder: '',
    enableStatus: 'ENABLED',
  });
  const initialFormSnapshot = ref('');
  const localErrors = ref<MenuFormErrors>({});
  const showDiscardConfirm = ref(false);
  const continueButtonRef = ref<HTMLButtonElement | null>(null);
  const cancelButtonRef = ref<HTMLButtonElement | null>(null);
  const errorSummaryRef = ref<HTMLElement | null>(null);
  const dialogRef = ref<HTMLElement | null>(null);
  const discardDialogRef = ref<HTMLElement | null>(null);
  const nameInputRef = ref<HTMLInputElement | null>(null);
  let previouslyFocused: HTMLElement | null = null;
  let discardReturnFocus: HTMLElement | null = null;

  const isEdit = computed(() => props.mode === 'edit');
  const selectedParentOption = computed(() =>
    props.parentOptions.find((option) => option.menuId === form.parentId),
  );
  const allowedTypes = computed(() => allowedMenuTypes(selectedParentOption.value));
  const typeOptions = computed<MenuTypeOption[]>(() => {
    if (isEdit.value) {
      return [{ value: form.menuType, label: menuTypeLabel(form.menuType) }];
    }
    const types = allowedTypes.value.length > 0 ? allowedTypes.value : (['DIRECTORY'] as MenuType[]);
    return types.map((type) => ({ value: type, label: menuTypeLabel(type) }));
  });
  const isDirectory = computed(() => form.menuType === 'DIRECTORY');
  const title = computed(() =>
    isEdit.value && props.target ? `编辑菜单节点「${props.target.menuName}」` : '新增菜单节点',
  );
  const submitLabel = computed(() => (isEdit.value ? '保存修改' : '创建节点'));
  const parentHint = computed(() => {
    const option = selectedParentOption.value;
    if (option?.menuType === 'BUTTON') {
      return '按钮不可包含子节点';
    }
    if (option?.disabled && option.disabledReason) {
      return option.disabledReason;
    }
    if (isEdit.value) {
      return '不可移动到自身或下级节点';
    }
    return '';
  });
  const displayErrors = computed<MenuFormErrors>(() => ({
    ...(props.fieldErrors ?? {}),
    ...localErrors.value,
  }));
  const hasFieldErrors = computed(() => Object.values(displayErrors.value).some(Boolean));
  const summaryMessages = computed(() => {
    const messages = new Set<string>();
    for (const value of Object.values(displayErrors.value)) {
      if (value) {
        messages.add(value);
      }
    }
    if (props.submitError) {
      messages.add(props.submitError);
    }
    return Array.from(messages);
  });
  const snapshotForm = (): string =>
    JSON.stringify({
      parentId: form.parentId,
      menuType: form.menuType,
      menuName: form.menuName,
      permissionCode: form.permissionCode,
      displayOrder: form.displayOrder,
      enableStatus: form.enableStatus,
    });
  const isDirty = computed(() => snapshotForm() !== initialFormSnapshot.value);

  function resolveInitialType(parentId: string): MenuType {
    const option = props.parentOptions.find((item) => item.menuId === parentId);
    const types = allowedMenuTypes(option);
    return types.length > 0 ? types[0] : 'DIRECTORY';
  }

  function initForm(): void {
    if (isEdit.value && props.target) {
      form.parentId = props.initialParentId || props.target.parentId;
      form.menuType = props.target.menuType;
      form.menuName = props.target.menuName;
      form.permissionCode = props.target.permissionCode ?? '';
      form.displayOrder = String(props.target.displayOrder);
      form.enableStatus = props.target.enableStatus;
    } else {
      const parentId = props.initialParentId ?? '0';
      form.parentId = parentId;
      form.menuType = resolveInitialType(parentId);
      form.menuName = '';
      form.permissionCode = '';
      form.displayOrder = '';
      form.enableStatus = 'ENABLED';
    }
    initialFormSnapshot.value = snapshotForm();
    localErrors.value = {};
  }

  function handleBlur(field: MenuField): void {
    const errors = validateMenuForm(form, props.parentOptions);
    const next = { ...localErrors.value };
    if (errors[field]) {
      next[field] = errors[field];
    } else {
      delete next[field];
    }
    localErrors.value = next;
  }

  function handleSubmit(): void {
    if (props.submitting) {
      return;
    }
    localErrors.value = validateMenuForm(form, props.parentOptions);
    if (Object.keys(localErrors.value).length > 0) {
      return;
    }
    callbacks.submit({
      parentId: form.parentId,
      menuType: form.menuType,
      menuName: form.menuName,
      permissionCode: form.permissionCode,
      displayOrder: form.displayOrder,
      enableStatus: form.enableStatus,
    });
  }

  function handleCancel(event?: Event): void {
    if (props.submitting) {
      return;
    }
    if (isDirty.value) {
      const trigger = event?.currentTarget;
      discardReturnFocus =
        trigger instanceof HTMLElement
          ? trigger
          : document.activeElement instanceof HTMLElement
            ? document.activeElement
            : cancelButtonRef.value;
      showDiscardConfirm.value = true;
      void nextTick(() => continueButtonRef.value?.focus());
      return;
    }
    callbacks.cancel();
  }

  function closeDiscardConfirm(): void {
    showDiscardConfirm.value = false;
    const target = discardReturnFocus ?? cancelButtonRef.value;
    discardReturnFocus = null;
    void nextTick(() => target?.focus());
  }

  function continueEditing(): void {
    closeDiscardConfirm();
  }

  function discardAndClose(): void {
    showDiscardConfirm.value = false;
    callbacks.cancel();
  }

  function focusableElements(container: HTMLElement | null): HTMLElement[] {
    if (!container) {
      return [];
    }
    return Array.from(
      container.querySelectorAll<HTMLElement>(
        'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
      ),
    ).filter((element) => element.getAttribute('aria-hidden') !== 'true');
  }

  function handleKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      if (showDiscardConfirm.value) {
        closeDiscardConfirm();
        return;
      }
      if (!props.submitting) {
        handleCancel();
      }
      return;
    }
    if (event.key !== 'Tab') {
      return;
    }
    const container = showDiscardConfirm.value ? discardDialogRef.value : dialogRef.value;
    const focusable = focusableElements(container);
    if (focusable.length === 0) {
      event.preventDefault();
      container?.focus();
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    const active = document.activeElement as HTMLElement | null;
    const inside = active !== null && container?.contains(active) === true;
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

  function handleBeforeUnload(event: BeforeUnloadEvent): void {
    if (isDirty.value && !props.submitting) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  initForm();

  onMounted(() => {
    previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    window.addEventListener('beforeunload', handleBeforeUnload);
    void nextTick(() => nameInputRef.value?.focus());
  });

  onUnmounted(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload);
    const target = props.returnFocusTo ?? previouslyFocused;
    target?.focus();
  });

  watch(
    () => [props.target, props.initialParentId, props.mode],
    () => initForm(),
  );

  watch(
    () => form.menuType,
    (type) => {
      if (type === 'DIRECTORY') {
        form.permissionCode = '';
      }
    },
  );

  watch(
    () => form.parentId,
    (parentId) => {
      if (isEdit.value) {
        return;
      }
      const option = props.parentOptions.find((item) => item.menuId === parentId);
      const types = allowedMenuTypes(option);
      if (types.length > 0 && !types.includes(form.menuType)) {
        form.menuType = types[0];
      }
    },
  );

  watch(
    () => summaryMessages.value.join('\n'),
    (summary) => {
      if (summary.length > 0) {
        void nextTick(() => errorSummaryRef.value?.focus());
      }
    },
    { flush: 'post' },
  );

  return {
    form,
    isEdit,
    isDirectory,
    title,
    submitLabel,
    parentHint,
    typeOptions,
    displayErrors,
    hasFieldErrors,
    summaryMessages,
    showDiscardConfirm,
    continueButtonRef,
    cancelButtonRef,
    errorSummaryRef,
    dialogRef,
    discardDialogRef,
    nameInputRef,
    handleBlur,
    handleSubmit,
    handleCancel,
    continueEditing,
    discardAndClose,
    handleKeydown,
    emitRetry: callbacks.retry,
    emitRefresh: callbacks.refresh,
  };
}
