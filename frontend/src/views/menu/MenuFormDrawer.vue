<script setup lang="ts">
import type { MenuTreeNode } from '@/api/menu';
import type { MenuFormErrors, MenuFormValues, MenuParentOption } from '@/views/menu/menuFormat';
import { useMenuFormDrawer } from '@/views/menu/useMenuFormDrawer';

defineOptions({ name: 'MenuFormDrawer' });

const props = withDefaults(
  defineProps<{
    mode: 'create' | 'edit';
    target?: MenuTreeNode | null;
    initialParentId?: string;
    parentOptions: MenuParentOption[];
    submitting?: boolean;
    submitError?: string;
    fieldErrors?: MenuFormErrors;
    showRefresh?: boolean;
    canRetry?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    target: null,
    initialParentId: '0',
    submitting: false,
    submitError: '',
    fieldErrors: () => ({}),
    showRefresh: false,
    canRetry: false,
    returnFocusTo: null,
  },
);

const emit = defineEmits<{
  submit: [values: MenuFormValues];
  cancel: [];
  retry: [];
  refresh: [];
}>();

const {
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
  emitRetry,
  emitRefresh,
} = useMenuFormDrawer(props, {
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
      class="menu-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="menu-drawer-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <header class="drawer-header">
        <h2 id="menu-drawer-title" class="drawer-title">{{ title }}</h2>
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
      <form class="menu-form" novalidate @submit.prevent="handleSubmit">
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
          <label for="menuParentId">上级节点 <span aria-hidden="true">*</span></label>
          <select
            id="menuParentId"
            v-model="form.parentId"
            required
            aria-required="true"
            :disabled="props.submitting"
            :aria-invalid="displayErrors.parentId ? 'true' : undefined"
            :aria-describedby="displayErrors.parentId ? 'menuParentId-error' : undefined"
            :aria-errormessage="displayErrors.parentId ? 'menuParentId-error' : undefined"
            @blur="handleBlur('parentId')"
          >
            <option
              v-for="option in props.parentOptions"
              :key="option.menuId"
              :value="option.menuId"
              :disabled="option.disabled"
            >
              {{ option.label }}{{ option.disabled ? `（${option.disabledReason}）` : '' }}
            </option>
          </select>
          <p v-if="parentHint" class="field-hint">{{ parentHint }}</p>
          <p v-if="displayErrors.parentId" id="menuParentId-error" class="field-error">
            {{ displayErrors.parentId }}
          </p>
        </div>
        <div class="form-field">
          <label for="menuType">节点类型 <span aria-hidden="true">*</span></label>
          <select
            id="menuType"
            v-model="form.menuType"
            required
            aria-required="true"
            :disabled="isEdit || props.submitting"
            :aria-invalid="displayErrors.menuType ? 'true' : undefined"
            :aria-describedby="displayErrors.menuType ? 'menuType-error menuType-hint' : 'menuType-hint'"
            :aria-errormessage="displayErrors.menuType ? 'menuType-error' : undefined"
            @blur="handleBlur('menuType')"
          >
            <option v-for="option in typeOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
          <p v-if="isEdit" id="menuType-hint" class="field-hint">节点类型创建后不可修改</p>
          <p v-if="displayErrors.menuType" id="menuType-error" class="field-error">
            {{ displayErrors.menuType }}
          </p>
        </div>
        <div class="form-field">
          <label for="menuName">名称 <span aria-hidden="true">*</span></label>
          <input
            id="menuName"
            ref="nameInputRef"
            v-model="form.menuName"
            type="text"
            required
            aria-required="true"
            maxlength="64"
            :disabled="props.submitting"
            :aria-invalid="displayErrors.menuName ? 'true' : undefined"
            :aria-describedby="displayErrors.menuName ? 'menuName-error' : undefined"
            :aria-errormessage="displayErrors.menuName ? 'menuName-error' : undefined"
            @blur="handleBlur('menuName')"
          />
          <p v-if="displayErrors.menuName" id="menuName-error" class="field-error">
            {{ displayErrors.menuName }}
          </p>
        </div>
        <div class="form-field">
          <label for="permissionCode">
            权限标识 <span v-if="!isDirectory" aria-hidden="true">*</span>
          </label>
          <input
            id="permissionCode"
            v-model="form.permissionCode"
            type="text"
            class="permission-input"
            :required="!isDirectory"
            :aria-required="!isDirectory ? 'true' : undefined"
            maxlength="100"
            :disabled="isDirectory || props.submitting"
            :aria-invalid="displayErrors.permissionCode ? 'true' : undefined"
            :aria-describedby="displayErrors.permissionCode ? 'permissionCode-error' : undefined"
            :aria-errormessage="displayErrors.permissionCode ? 'permissionCode-error' : undefined"
            @blur="handleBlur('permissionCode')"
          />
          <p v-if="isDirectory" class="field-hint">目录不设置权限标识，保存时置空。</p>
          <p v-if="displayErrors.permissionCode" id="permissionCode-error" class="field-error">
            {{ displayErrors.permissionCode }}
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
          <label for="enableStatus">状态</label>
          <select
            id="enableStatus"
            v-model="form.enableStatus"
            :disabled="isEdit || props.submitting"
            @blur="handleBlur('enableStatus')"
          >
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
          <p v-if="isEdit" class="field-hint">状态变更请在列表中通过启用或停用操作完成</p>
          <p v-if="displayErrors.enableStatus" id="enableStatus-error" class="field-error">
            {{ displayErrors.enableStatus }}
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
          aria-labelledby="menu-discard-title"
          tabindex="-1"
        >
          <h2 id="menu-discard-title" class="drawer-title">放弃未保存的修改？</h2>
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

<style scoped lang="scss" src="./MenuFormDrawer.scss"></style>
