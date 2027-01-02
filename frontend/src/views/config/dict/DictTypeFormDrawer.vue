<script setup lang="ts">
import { computed, reactive, ref } from 'vue';

import type { DictEnableStatus, DictTypeItem } from '@/api/config-dict';
import {
  toTypeFormValues,
  validateDictTypeForm,
  type DictFormErrors,
  type DictFormMode,
  type DictTypeFormValues,
} from '@/views/config/dict/configDictFormat';
import { useDictOverlayFocus } from '@/views/config/dict/useDictOverlayFocus';

defineOptions({ name: 'DictTypeFormDrawer' });

const props = withDefaults(
  defineProps<{
    mode: DictFormMode;
    target?: DictTypeItem | null;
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
  submit: [values: DictTypeFormValues];
  'request-close': [dirty: boolean];
  refresh: [];
  retry: [];
}>();

const initial = toTypeFormValues(props.target);
const values = reactive<DictTypeFormValues>({ ...initial });
const localErrors = ref<DictFormErrors>({});
const dialogRef = ref<HTMLElement | null>(null);
const initialFocusRef = ref<HTMLElement | null>(null);
const summaryRef = ref<HTMLElement | null>(null);
const titleId = 'dictTypeDrawerTitle';

useDictOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef,
  returnFocusTo: () => props.returnFocusTo,
});

const title = computed(() => (
  props.mode === 'create' ? '新增字典类型' : `编辑字典类型「${props.target?.dictName ?? ''}」`
));
const submitLabel = computed(() => (props.mode === 'create' ? '创建类型' : '保存修改'));
const isDirty = computed(() => (
  values.dictCode !== initial.dictCode
  || values.dictName !== initial.dictName
  || values.enableStatus !== initial.enableStatus
  || values.remark !== initial.remark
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

function fieldError(field: keyof DictTypeFormValues): string {
  return localErrors.value[field] ?? props.fieldErrors?.[field] ?? '';
}

function handleSubmit(): void {
  if (props.submitting) {
    return;
  }
  const errors = validateDictTypeForm(values, props.mode);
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
        <h2 :id="titleId" class="drawer-title">{{ title }}</h2>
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
          <label for="dictTypeCode">字典类型编码 *</label>
          <input
            id="dictTypeCode"
            ref="initialFocusRef"
            v-model="values.dictCode"
            type="text"
            maxlength="64"
            autocomplete="off"
            placeholder="例如 user_status，创建后不可修改"
            :readonly="mode === 'edit'"
            :disabled="mode === 'edit'"
            :required="mode === 'create'"
            :aria-invalid="fieldError('dictCode') ? 'true' : undefined"
            :aria-describedby="fieldError('dictCode') ? 'dictTypeCodeError' : undefined"
          />
          <p v-if="mode === 'edit'" class="field-hint">字典类型编码创建后不可修改</p>
          <p v-if="fieldError('dictCode')" id="dictTypeCodeError" class="field-error">
            {{ fieldError('dictCode') }}
          </p>
        </div>

        <div class="form-field">
          <label for="dictTypeName">字典类型名称 *</label>
          <input
            id="dictTypeName"
            v-model="values.dictName"
            type="text"
            maxlength="128"
            required
            aria-required="true"
            placeholder="请输入字典类型名称"
            :aria-invalid="fieldError('dictName') ? 'true' : undefined"
            :aria-describedby="fieldError('dictName') ? 'dictTypeNameError' : undefined"
          />
          <p v-if="fieldError('dictName')" id="dictTypeNameError" class="field-error">
            {{ fieldError('dictName') }}
          </p>
        </div>

        <div class="form-field">
          <template v-if="mode === 'create'">
            <label for="dictTypeStatus">状态</label>
            <select id="dictTypeStatus" v-model="values.enableStatus">
              <option value="ENABLED">启用</option>
              <option value="DISABLED">停用</option>
            </select>
          </template>
          <template v-else>
            <span class="field-label">状态</span>
            <p id="dictTypeStatusReadonly" class="readonly-value">
              {{ values.enableStatus === 'ENABLED' ? '启用' : '停用' }}
            </p>
            <p class="field-hint">状态变更请在列表通过停用或启用操作完成</p>
          </template>
          <p v-if="fieldError('enableStatus')" class="field-error">{{ fieldError('enableStatus') }}</p>
        </div>

        <div class="form-field">
          <label for="dictTypeRemark">备注</label>
          <textarea
            id="dictTypeRemark"
            v-model="values.remark"
            maxlength="500"
            rows="3"
            placeholder="选填"
            :aria-invalid="fieldError('remark') ? 'true' : undefined"
          ></textarea>
          <p v-if="fieldError('remark')" class="field-error">{{ fieldError('remark') }}</p>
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
