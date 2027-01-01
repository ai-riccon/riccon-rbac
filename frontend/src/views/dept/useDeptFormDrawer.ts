import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue';

import type { DeptTreeNode } from '@/api/dept';
import {
  validateDeptForm,
  type DeptField,
  type DeptFormErrors,
  type DeptFormValues,
  type DeptParentOption,
} from '@/views/dept/deptFormat';

export interface DeptFormDrawerProps {
  mode: 'create' | 'edit';
  target?: DeptTreeNode | null;
  initialParentId?: string;
  parentOptions: DeptParentOption[];
  submitting?: boolean;
  submitError?: string;
  fieldErrors?: DeptFormErrors;
  showRefresh?: boolean;
  canRetry?: boolean;
  returnFocusTo?: HTMLElement | null;
}

export interface DeptFormDrawerCallbacks {
  submit: (values: DeptFormValues) => void;
  cancel: () => void;
  retry: () => void;
  refresh: () => void;
}

export function useDeptFormDrawer(
  props: DeptFormDrawerProps,
  callbacks: DeptFormDrawerCallbacks,
) {
  const form = reactive<DeptFormValues>({ parentId: '', deptName: '', displayOrder: '', remark: '' });
  const initialFormSnapshot = ref('');
  const localErrors = ref<DeptFormErrors>({});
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
  const isRootTarget = computed(() => isEdit.value && props.target?.isRoot === true);
  const title = computed(() =>
    isEdit.value && props.target ? `编辑部门「${props.target.deptName}」` : '新增部门',
  );
  const submitLabel = computed(() => (isEdit.value ? '保存修改' : '创建部门'));
  const displayErrors = computed<DeptFormErrors>(() => ({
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
      deptName: form.deptName,
      displayOrder: form.displayOrder,
      remark: form.remark,
    });
  const isDirty = computed(() => snapshotForm() !== initialFormSnapshot.value);

  function initForm(): void {
    if (isEdit.value && props.target) {
      form.parentId = props.target.isRoot ? '0' : props.initialParentId || props.target.parentId;
      form.deptName = props.target.deptName;
      form.displayOrder = String(props.target.displayOrder);
      form.remark = props.target.remark;
    } else {
      form.parentId = props.initialParentId ?? '';
      form.deptName = '';
      form.displayOrder = '';
      form.remark = '';
    }
    initialFormSnapshot.value = snapshotForm();
    localErrors.value = {};
  }

  function handleBlur(field: DeptField): void {
    const errors = validateDeptForm(form);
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
    localErrors.value = validateDeptForm(form);
    if (Object.keys(localErrors.value).length > 0) {
      return;
    }
    callbacks.submit({
      parentId: form.parentId,
      deptName: form.deptName,
      displayOrder: form.displayOrder,
      remark: form.remark,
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
    isRootTarget,
    title,
    submitLabel,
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
