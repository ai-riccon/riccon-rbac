<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';

import { validateFilterLengths } from '@/views/sessions/sessionFormat';

defineOptions({ name: 'OnlineSessionsFilterPanel' });

const props = defineProps<{
  loading: boolean;
  appliedLoginAccount: string;
  appliedSourceIp: string;
}>();

const emit = defineEmits<{
  query: [filters: { loginAccount: string; sourceIp: string }];
  clear: [];
  removeFilter: [key: 'loginAccount' | 'sourceIp'];
}>();

const loginAccountInput = ref(props.appliedLoginAccount);
const sourceIpInput = ref(props.appliedSourceIp);
const fieldErrors = reactive<{ loginAccount?: string; sourceIp?: string }>({});
const showErrorSummary = ref(false);

const errorSummaryItems = computed(() => {
  const items: string[] = [];
  if (fieldErrors.loginAccount) {
    items.push(fieldErrors.loginAccount);
  }
  if (fieldErrors.sourceIp) {
    items.push(fieldErrors.sourceIp);
  }
  return items;
});

const activeFilterChips = computed(() => {
  const chips: Array<{ key: 'loginAccount' | 'sourceIp'; label: string; value: string }> = [];
  if (props.appliedLoginAccount) {
    chips.push({ key: 'loginAccount', label: '登录账号', value: props.appliedLoginAccount });
  }
  if (props.appliedSourceIp) {
    chips.push({ key: 'sourceIp', label: '来源地址', value: props.appliedSourceIp });
  }
  return chips;
});

watch(
  () => [props.appliedLoginAccount, props.appliedSourceIp],
  ([loginAccount, sourceIp]) => {
    loginAccountInput.value = loginAccount;
    sourceIpInput.value = sourceIp;
  },
);

function validateField(field: 'loginAccount' | 'sourceIp'): void {
  const errors = validateFilterLengths(loginAccountInput.value, sourceIpInput.value);
  if (field === 'loginAccount') {
    fieldErrors.loginAccount = errors.loginAccountError;
  } else {
    fieldErrors.sourceIp = errors.sourceIpError;
  }
  showErrorSummary.value = false;
}

function submitQuery(): void {
  const errors = validateFilterLengths(loginAccountInput.value, sourceIpInput.value);
  fieldErrors.loginAccount = errors.loginAccountError;
  fieldErrors.sourceIp = errors.sourceIpError;
  showErrorSummary.value = Boolean(errors.loginAccountError || errors.sourceIpError);
  if (showErrorSummary.value) {
    return;
  }
  emit('query', {
    loginAccount: loginAccountInput.value,
    sourceIp: sourceIpInput.value,
  });
}

function clearAll(): void {
  fieldErrors.loginAccount = undefined;
  fieldErrors.sourceIp = undefined;
  showErrorSummary.value = false;
  loginAccountInput.value = '';
  sourceIpInput.value = '';
  emit('clear');
}
</script>

<template>
  <section class="filter-panel" aria-label="筛选">
    <div v-if="showErrorSummary && errorSummaryItems.length > 0" class="error-summary" role="alert">
      <p class="error-summary-title">请修正以下问题后再查询：</p>
      <ul>
        <li v-for="message in errorSummaryItems" :key="message">{{ message }}</li>
      </ul>
    </div>
    <div class="filter-field">
      <label for="sessionLoginAccount" class="field-label">登录账号</label>
      <input
        id="sessionLoginAccount"
        v-model="loginAccountInput"
        class="text-input"
        type="text"
        maxlength="64"
        placeholder="按登录账号包含筛选，最多 64 个字符"
        :disabled="props.loading"
        :aria-invalid="Boolean(fieldErrors.loginAccount)"
        :aria-describedby="fieldErrors.loginAccount ? 'sessionLoginAccount-error' : undefined"
        :aria-errormessage="fieldErrors.loginAccount ? 'sessionLoginAccount-error' : undefined"
        @blur="validateField('loginAccount')"
      />
      <p v-if="fieldErrors.loginAccount" id="sessionLoginAccount-error" class="field-error">
        {{ fieldErrors.loginAccount }}
      </p>
    </div>
    <div class="filter-field">
      <label for="sessionSourceIp" class="field-label">来源地址</label>
      <input
        id="sessionSourceIp"
        v-model="sourceIpInput"
        class="text-input"
        type="text"
        maxlength="64"
        placeholder="按来源地址精确筛选，最多 64 个字符"
        :disabled="props.loading"
        :aria-invalid="Boolean(fieldErrors.sourceIp)"
        :aria-describedby="fieldErrors.sourceIp ? 'sessionSourceIp-error' : undefined"
        :aria-errormessage="fieldErrors.sourceIp ? 'sessionSourceIp-error' : undefined"
        @blur="validateField('sourceIp')"
      />
      <p v-if="fieldErrors.sourceIp" id="sessionSourceIp-error" class="field-error">
        {{ fieldErrors.sourceIp }}
      </p>
    </div>
    <div class="filter-actions">
      <button type="button" class="primary-button" :disabled="props.loading" @click="submitQuery">查询</button>
      <button type="button" class="secondary-button" :disabled="props.loading" @click="clearAll">
        清除全部筛选
      </button>
    </div>
    <p class="sort-note">排序：登录时间倒序，其次用户标识升序</p>
    <div v-if="activeFilterChips.length > 0" class="filter-chips">
      <span v-for="chip in activeFilterChips" :key="chip.key" class="filter-chip">
        {{ chip.label }}：{{ chip.value }}
        <button
          type="button"
          class="chip-remove"
          :aria-label="`移除${chip.label}筛选`"
          :disabled="props.loading"
          @click="emit('removeFilter', chip.key)"
        >
          ×
        </button>
      </span>
    </div>
  </section>
</template>

<style scoped lang="scss">
.filter-panel {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--ric-space-12);
  align-items: end;
  padding: var(--ric-space-16);
  border: var(--ric-border-width) solid var(--ric-color-border-subtle);
  border-radius: var(--ric-radius-md);
  background: var(--ric-color-bg-surface);
}

.error-summary {
  grid-column: 1 / -1;
  padding: var(--ric-space-12);
  border: var(--ric-border-width) solid var(--ric-color-danger-default);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-danger-subtle);
  color: var(--ric-color-danger-text);
  font-size: var(--ric-font-size-12);
}

.error-summary-title {
  margin: 0 0 var(--ric-space-4);
  font-weight: var(--ric-font-weight-medium);
}

.error-summary ul {
  margin: 0;
  padding-left: var(--ric-space-16);
}

.filter-field {
  display: flex;
  flex-direction: column;
  gap: var(--ric-space-4);
}

.field-label {
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
  font-weight: var(--ric-font-weight-medium);
}

.text-input {
  min-height: var(--ric-control-height);
  padding: 0 var(--ric-space-12);
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
}

.text-input:disabled {
  background: var(--ric-color-bg-disabled);
  color: var(--ric-color-text-disabled);
}

.field-error {
  margin: 0;
  color: var(--ric-color-danger-text);
  font-size: var(--ric-font-size-12);
}

.filter-actions {
  display: flex;
  gap: var(--ric-space-8);
}

.sort-note {
  grid-column: 1 / -1;
  margin: 0;
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
}

.filter-chips {
  grid-column: 1 / -1;
  display: flex;
  flex-wrap: wrap;
  gap: var(--ric-space-8);
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: var(--ric-space-4);
  padding: var(--ric-badge-padding-y) var(--ric-space-8);
  border-radius: var(--ric-radius-pill);
  background: var(--ric-color-primary-subtle);
  color: var(--ric-color-info-text);
  font-size: var(--ric-font-size-12);
}

.chip-remove {
  min-width: var(--ric-hit-target-min);
  min-height: var(--ric-hit-target-min);
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
}

.primary-button,
.secondary-button {
  min-height: var(--ric-control-height);
  padding: 0 var(--ric-space-16);
  border-radius: var(--ric-radius-sm);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

.primary-button {
  border: var(--ric-border-width) solid var(--ric-color-primary-default);
  background: var(--ric-color-primary-default);
  color: var(--ric-color-on-primary);
}

.secondary-button {
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 767px) {
  .filter-panel {
    grid-template-columns: 1fr;
  }
}
</style>
