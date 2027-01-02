<script setup lang="ts">
import { computed, reactive, ref } from 'vue';

import type { DictItemItem, DictTypeItem } from '@/api/config-dict';
import {
  validateDictItemForm,
  type DictFormErrors,
  type DictFormMode,
  type DictItemFormValues,
} from '@/views/config/dict/configDictFormat';
import { useDictOverlayFocus } from '@/views/config/dict/useDictOverlayFocus';

defineOptions({ name: 'DictItemFormDrawer' });

const props = withDefaults(
  defineProps<{
    mode: DictFormMode;
    dictType: DictTypeItem;
    target?: DictItemItem | null;
    submitting?: boolean;
    submitError?: string;
    fieldErrors?: DictFormErrors;
    showRefresh?: boolean;
    canRetry?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    target: null,
    submitting: false,
    submitError: '',
    fieldErrors: () => ({}),
    showRefresh: false,
    canRetry: false,
    returnFocusTo: null,
  },
);

const emit = defineEmits<{
  submit: [values: DictItemFormValues];
  'request-close': [dirty: boolean];
  refresh: [];
  retry: [];
}>();

const initial: DictItemFormValues = {
  itemValue: props.target?.itemValue ?? '',
  itemLabel: props.target?.itemLabel ?? '',
  displayOrder: props.target ? String(props.target.displayOrder) : '',
  enableStatus: props.target?.enableStatus ?? 'ENABLED',
};
const values = reactive<DictItemFormValues>({ ...initial });
const localErrors = ref<DictFormErrors>({});
const dialogRef = ref<HTMLElement | null>(null);
const initialFocusRef = ref<HTMLElement | null>(null);
const summaryRef = ref<HTMLElement | null>(null);
const titleId = 'dictItemDrawerTitle';

useDictOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef,
  returnFocusTo: () => props.returnFocusTo,
});

const title = computed(() => (
  props.mode === 'create' ? '新增字典项' : `编辑字典项「${props.target?.itemLabel ?? ''}」`
));
const submitLabel = computed(() => (props.mode === 'create' ? '创建字典项' : '保存修改'));
const isDirty = computed(() => (
  values.itemValue !== initial.itemValue
  || values.itemLabel !== initial.itemLabel
  || values.displayOrder !== initial.displayOrder
  || values.enableStatus !== initial.enableStatus
));
const errorMessages = computed(() => {
  const messages: string[] = [];
  if (props.submitError) {
    messages.push(props.submitError);
  }
  const merged: DictFormErrors = { ...props.fieldErrors, ...localErrors.value };
  for (const message of Object.values(merged)) {
    if (message && !messages.includes(message)) {
      messages.push(message);
    }
  }
  return messages;
});

function fieldError(field: keyof DictItemFormValues): string {
  return localErrors.value[field] ?? props.fieldErrors?.[field] ?? '';
}

function handleSubmit(): void {
  if (props.submitting) {
    return;
  }
  const errors = validateDictItemForm(values);
  localErrors.value = errors;
  if (Object.keys(errors).length > 0) {
    summaryRef.value?.focus();
    return;
  }
  emit('submit', { ...values });
}

function requestClose(): void {
  if (props.submitting) {
    return;
  }
  emit('request-close', isDirty.value);
}
</script>

<template>
  <div class="dict-overlay-backdrop" @keydown.esc.stop="requestClose">
    <section
      ref="dialogRef"
      class="dict-drawer"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="titleId"
      tabindex="-1"
    >
      <header class="drawer-header">
        <div>
          <h2 :id="titleId" class="drawer-title">{{ title }}</h2>
          <p class="drawer-subtitle">所属类型：{{ dictType.dictName }}（{{ dictType.dictCode }}）</p>
        </div>
        <button type="button" class="secondary-button" :disabled="submitting" @click="requestClose">
          取消
        </button>
      </header>
      <form class="drawer-form" novalidate @submit.prevent="handleSubmit">
        <div
          v-if="errorMessages.length > 0"
          ref="summaryRef"
          class="form-error-summary"
          role="alert"
          tabindex="-1"
        >
          <p v-for="message in errorMessages" :key="message">{{ message }}</p>
        </div>

        <div class="form-field">
          <label for="dictItemLabel">字典项标签 *</label>
          <input
            id="dictItemLabel"
            ref="initialFocusRef"
            v-model="values.itemLabel"
            type="text"
            maxlength="128"
            required
            aria-required="true"
            placeholder="例如 启用"
            :aria-invalid="fieldError('itemLabel') ? 'true' : undefined"
            :aria-describedby="fieldError('itemLabel') ? 'dictItemLabelError' : undefined"
          />
          <p v-if="fieldError('itemLabel')" id="dictItemLabelError" class="field-error">
            {{ fieldError('itemLabel') }}
          </p>
        </div>

        <div class="form-field">
          <label for="dictItemValue">字典项值 *</label>
          <input
            id="dictItemValue"
            v-model="values.itemValue"
            type="text"
            maxlength="100"
            required
            aria-required="true"
            placeholder="例如 1"
            :aria-invalid="fieldError('itemValue') ? 'true' : undefined"
            :aria-describedby="fieldError('itemValue') ? 'dictItemValueError' : undefined"
          />
          <p v-if="fieldError('itemValue')" id="dictItemValueError" class="field-error">
            {{ fieldError('itemValue') }}
          </p>
        </div>

        <div class="form-field">
          <label for="dictItemDisplayOrder">显示顺序 *</label>
          <input
            id="dictItemDisplayOrder"
            v-model="values.displayOrder"
            type="text"
            inputmode="numeric"
            required
            aria-required="true"
            placeholder="正整数，例如 1"
            :aria-invalid="fieldError('displayOrder') ? 'true' : undefined"
            :aria-describedby="fieldError('displayOrder') ? 'dictItemDisplayOrderError' : undefined"
          />
          <p v-if="fieldError('displayOrder')" id="dictItemDisplayOrderError" class="field-error">
            {{ fieldError('displayOrder') }}
          </p>
        </div>

        <div class="form-field">
          <template v-if="mode === 'create'">
            <label for="dictItemStatus">状态</label>
            <select id="dictItemStatus" v-model="values.enableStatus">
              <option value="ENABLED">启用</option>
              <option value="DISABLED">停用</option>
            </select>
          </template>
          <template v-else>
            <span class="field-label">状态</span>
            <p id="dictItemEnableStatusReadonly" class="readonly-value">
              {{ values.enableStatus === 'ENABLED' ? '启用' : '停用' }}
            </p>
            <p class="field-hint">状态变更可在列表通过停用或启用操作完成</p>
          </template>
          <p v-if="fieldError('enableStatus')" class="field-error">{{ fieldError('enableStatus') }}</p>
        </div>

        <footer class="drawer-actions">
          <button type="button" class="secondary-button" :disabled="submitting" @click="requestClose">
            取消
          </button>
          <button
            v-if="showRefresh"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            @click="emit('refresh')"
          >
            刷新数据
          </button>
          <button
            v-if="canRetry"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            @click="emit('retry')"
          >
            重试
          </button>
          <button
            type="button"
            class="primary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="handleSubmit"
          >
            {{ submitting ? '处理中…' : submitLabel }}
          </button>
        </footer>
      </form>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/DictFormDrawer.scss"></style>
