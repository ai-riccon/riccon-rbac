<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue';

import {
  toParamFormValues,
  validateParamForm,
  type ParamFormErrors,
  type ParamFormMode,
  type ParamFormValues,
} from '@/views/config/param/configParamFormat';
import { useParamOverlayFocus } from '@/views/config/param/useParamOverlayFocus';
import type { ParamItem } from '@/api/config-param';

defineOptions({ name: 'ParamFormDrawer' });

const props = withDefaults(
  defineProps<{
    mode: ParamFormMode;
    target?: ParamItem | null;
    submitting?: boolean;
    submitError?: string;
    fieldErrors?: ParamFormErrors;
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
  submit: [values: ParamFormValues];
  'request-close': [dirty: boolean];
  refresh: [];
  retry: [];
}>();

const initial = toParamFormValues(props.target);
const values = reactive<ParamFormValues>({ ...initial });
const localErrors = ref<ParamFormErrors>({});
const dialogRef = ref<HTMLElement | null>(null);
const initialFocusRef = ref<HTMLElement | null>(null);
const summaryRef = ref<HTMLElement | null>(null);
const titleId = 'paramFormDrawerTitle';

useParamOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef,
  returnFocusTo: () => props.returnFocusTo,
});

const title = computed(() => (
  props.mode === 'create' ? '新增参数' : `编辑参数「${props.target?.paramName ?? ''}」`
));
const submitLabel = computed(() => (props.mode === 'create' ? '创建参数' : '保存修改'));
const isDirty = computed(() => (
  values.paramCode !== initial.paramCode
  || values.paramName !== initial.paramName
  || values.paramValue !== initial.paramValue
  || values.remark !== initial.remark
  || values.enableStatus !== initial.enableStatus
));
const errorMessages = computed(() => {
  const messages: string[] = [];
  if (props.submitError) {
    messages.push(props.submitError);
  }
  const merged: ParamFormErrors = { ...props.fieldErrors, ...localErrors.value };
  for (const message of Object.values(merged)) {
    if (message && !messages.includes(message)) {
      messages.push(message);
    }
  }
  return messages;
});

function fieldError(field: keyof ParamFormValues): string {
  return localErrors.value[field] ?? props.fieldErrors?.[field] ?? '';
}

function validateField(field: keyof ParamFormValues): void {
  const errors = validateParamForm(values, props.mode);
  const next: ParamFormErrors = { ...localErrors.value };
  if (errors[field]) {
    next[field] = errors[field];
  } else {
    delete next[field];
  }
  localErrors.value = next;
}

watch(
  () => [props.submitError, props.fieldErrors] as const,
  ([submitError, fieldErrors]) => {
    if ((submitError && submitError.length > 0) || Object.keys(fieldErrors ?? {}).length > 0) {
      void nextTick(() => summaryRef.value?.focus());
    }
  },
);

function handleSubmit(): void {
  if (props.submitting) {
    return;
  }
  const errors = validateParamForm(values, props.mode);
  localErrors.value = errors;
  if (Object.keys(errors).length > 0) {
    void nextTick(() => summaryRef.value?.focus());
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
  <div class="param-overlay-backdrop" @keydown.esc.stop="requestClose">
    <section
      ref="dialogRef"
      class="param-drawer"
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
          <label for="paramCode">参数编码 <span aria-hidden="true">*</span></label>
          <input
            id="paramCode"
            ref="initialFocusRef"
            v-model="values.paramCode"
            type="text"
            maxlength="100"
            autocomplete="off"
            placeholder="例如 sys.upload.limit，创建后不可修改"
            :readonly="mode === 'edit'"
            :disabled="mode === 'edit'"
            :required="mode === 'create'"
            :aria-required="mode === 'create' ? 'true' : undefined"
            :aria-invalid="fieldError('paramCode') ? 'true' : undefined"
            :aria-describedby="fieldError('paramCode') ? 'paramCodeError' : undefined"
            @blur="validateField('paramCode')"
          />
          <p v-if="mode === 'edit'" class="field-hint">参数编码创建后不可修改</p>
          <p v-if="fieldError('paramCode')" id="paramCodeError" class="field-error">
            {{ fieldError('paramCode') }}
          </p>
        </div>

        <div class="form-field">
          <label for="paramName">参数名称 <span aria-hidden="true">*</span></label>
          <input
            id="paramName"
            v-model="values.paramName"
            type="text"
            maxlength="128"
            required
            aria-required="true"
            placeholder="请输入参数名称"
            :aria-invalid="fieldError('paramName') ? 'true' : undefined"
            :aria-describedby="fieldError('paramName') ? 'paramNameError' : undefined"
            @blur="validateField('paramName')"
          />
          <p v-if="fieldError('paramName')" id="paramNameError" class="field-error">
            {{ fieldError('paramName') }}
          </p>
        </div>

        <div class="form-field">
          <label for="paramValue">参数值 <span aria-hidden="true">*</span></label>
          <textarea
            id="paramValue"
            v-model="values.paramValue"
            maxlength="2000"
            rows="4"
            required
            aria-required="true"
            placeholder="请输入参数值"
            :aria-invalid="fieldError('paramValue') ? 'true' : undefined"
            :aria-describedby="fieldError('paramValue') ? 'paramValueError' : undefined"
            @blur="validateField('paramValue')"
          ></textarea>
          <p v-if="fieldError('paramValue')" id="paramValueError" class="field-error">
            {{ fieldError('paramValue') }}
          </p>
        </div>

        <div class="form-field">
          <template v-if="mode === 'create'">
            <label for="paramEnableStatus">状态</label>
            <select
              id="paramEnableStatus"
              v-model="values.enableStatus"
              :aria-invalid="fieldError('enableStatus') ? 'true' : undefined"
            >
              <option value="ENABLED">启用</option>
              <option value="DISABLED">停用</option>
            </select>
          </template>
          <template v-else>
            <span class="field-label">状态</span>
            <p class="readonly-value">
              {{ values.enableStatus === 'ENABLED' ? '启用' : '停用' }}
            </p>
            <p class="field-hint">状态变更可在列表通过停用或启用操作完成</p>
          </template>
          <p v-if="fieldError('enableStatus')" class="field-error">{{ fieldError('enableStatus') }}</p>
        </div>

        <div class="form-field">
          <label for="paramRemark">备注</label>
          <textarea
            id="paramRemark"
            v-model="values.remark"
            maxlength="500"
            rows="3"
            placeholder="选填"
            :aria-invalid="fieldError('remark') ? 'true' : undefined"
            @blur="validateField('remark')"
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

<style scoped lang="scss" src="./styles/ParamFormDrawer.scss"></style>
