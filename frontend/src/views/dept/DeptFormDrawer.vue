<script setup lang="ts">
import type { DeptTreeNode } from '@/api/dept';
import type { DeptFormErrors, DeptFormValues, DeptParentOption } from '@/views/dept/deptFormat';
import { useDeptFormDrawer } from '@/views/dept/useDeptFormDrawer';

defineOptions({ name: 'DeptFormDrawer' });

const props = withDefaults(
  defineProps<{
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
  }>(),
  {
    target: null,
    initialParentId: '',
    submitting: false,
    submitError: '',
    fieldErrors: () => ({}),
    showRefresh: false,
    canRetry: false,
    returnFocusTo: null,
  },
);

const emit = defineEmits<{
  submit: [values: DeptFormValues];
  cancel: [];
  retry: [];
  refresh: [];
}>();

const {
  form,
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
  emitRetry,
  emitRefresh,
} = useDeptFormDrawer(props, {
  submit: (values) => emit('submit', values),
  cancel: () => emit('cancel'),
  retry: () => emit('retry'),
  refresh: () => emit('refresh'),
});
</script>

<template>
  <div class="drawer-overlay">
    <section
      ref="dialogRef"
      class="dept-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="dept-drawer-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <header class="drawer-header">
        <h2 id="dept-drawer-title" class="drawer-title">{{ title }}</h2>
        <button
          type="button"
          class="close-button"
          aria-label="关闭"
          :disabled="props.submitting"
          @click="handleCancel($event)"
        >
          ×
        </button>
      </header>
      <form class="dept-form" novalidate @submit.prevent="handleSubmit">
        <div
          v-if="summaryMessages.length > 0"
          ref="errorSummaryRef"
          class="form-error-summary"
          role="alert"
          tabindex="-1"
        >
          <p v-if="hasFieldErrors" class="summary-title">请修正以下问题后再提交</p>
          <ul class="summary-list">
            <li v-for="message in summaryMessages" :key="message">{{ message }}</li>
          </ul>
        </div>
        <div class="form-field">
          <label for="deptParentId">上级部门 <span aria-hidden="true">*</span></label>
          <select
            id="deptParentId"
            v-model="form.parentId"
            required
            aria-required="true"
            :disabled="isRootTarget || props.submitting"
            :aria-invalid="displayErrors.parentId ? 'true' : undefined"
            :aria-describedby="displayErrors.parentId ? 'deptParentId-error' : undefined"
            :aria-errormessage="displayErrors.parentId ? 'deptParentId-error' : undefined"
            @blur="handleBlur('parentId')"
          >
            <template v-if="isRootTarget">
              <option value="0">无上级（根部门）</option>
            </template>
            <template v-else>
              <option value="">请选择上级部门</option>
              <option v-for="option in props.parentOptions" :key="option.deptId" :value="option.deptId">
                {{ option.label }}
              </option>
            </template>
          </select>
          <p v-if="isRootTarget" class="field-hint">根部门不可调整上级，上级固定为无。</p>
          <p v-else-if="props.mode === 'edit'" class="field-hint">不可移动到自身或下级部门</p>
          <p v-if="displayErrors.parentId" id="deptParentId-error" class="field-error">
            {{ displayErrors.parentId }}
          </p>
        </div>
        <div class="form-field">
          <label for="deptName">部门名称 <span aria-hidden="true">*</span></label>
          <input
            id="deptName"
            ref="nameInputRef"
            v-model="form.deptName"
            type="text"
            required
            aria-required="true"
            :disabled="props.submitting"
            :aria-invalid="displayErrors.deptName ? 'true' : undefined"
            :aria-describedby="displayErrors.deptName ? 'deptName-error' : undefined"
            :aria-errormessage="displayErrors.deptName ? 'deptName-error' : undefined"
            @blur="handleBlur('deptName')"
          />
          <p v-if="displayErrors.deptName" id="deptName-error" class="field-error">
            {{ displayErrors.deptName }}
          </p>
        </div>
        <div class="form-field">
          <label for="displayOrder">显示顺序 <span aria-hidden="true">*</span></label>
          <input
            id="displayOrder"
            v-model="form.displayOrder"
            type="text"
            inputmode="numeric"
            required
            aria-required="true"
            :disabled="props.submitting"
            :aria-invalid="displayErrors.displayOrder ? 'true' : undefined"
            :aria-describedby="displayErrors.displayOrder ? 'displayOrder-error' : undefined"
            :aria-errormessage="displayErrors.displayOrder ? 'displayOrder-error' : undefined"
            @blur="handleBlur('displayOrder')"
          />
          <p v-if="displayErrors.displayOrder" id="displayOrder-error" class="field-error">
            {{ displayErrors.displayOrder }}
          </p>
        </div>
        <div class="form-field">
          <label for="remark">备注</label>
          <textarea
            id="remark"
            v-model="form.remark"
            rows="3"
            :disabled="props.submitting"
            :aria-invalid="displayErrors.remark ? 'true' : undefined"
            :aria-describedby="displayErrors.remark ? 'remark-error' : undefined"
            :aria-errormessage="displayErrors.remark ? 'remark-error' : undefined"
            @blur="handleBlur('remark')"
          ></textarea>
          <p v-if="displayErrors.remark" id="remark-error" class="field-error">
            {{ displayErrors.remark }}
          </p>
        </div>
        <footer class="drawer-actions">
          <button
            ref="cancelButtonRef"
            type="button"
            class="secondary-button"
            :disabled="props.submitting"
            @click="handleCancel($event)"
          >
            取消
          </button>
          <button
            v-if="props.showRefresh"
            type="button"
            class="secondary-button"
            :disabled="props.submitting"
            @click="emitRefresh"
          >
            刷新数据
          </button>
          <button
            v-if="props.canRetry"
            type="button"
            class="secondary-button"
            :disabled="props.submitting"
            @click="emitRetry"
          >
            重试
          </button>
          <button type="submit" class="primary-button" :disabled="props.submitting" :aria-busy="props.submitting">
            {{ submitLabel }}
          </button>
        </footer>
      </form>
      <div v-if="showDiscardConfirm" class="discard-overlay">
        <section
          ref="discardDialogRef"
          class="discard-dialog"
          role="dialog"
          aria-modal="true"
          aria-labelledby="dept-discard-title"
          tabindex="-1"
        >
          <h2 id="dept-discard-title" class="drawer-title">放弃未保存的修改？</h2>
          <p class="dialog-body">你在此页面有尚未保存的内容，离开后将丢失。</p>
          <footer class="drawer-actions">
            <button ref="continueButtonRef" type="button" class="secondary-button" @click="continueEditing">
              继续编辑
            </button>
            <button type="button" class="danger-button" @click="discardAndClose">放弃修改</button>
          </footer>
        </section>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./DeptFormDrawer.scss"></style>
