<script setup lang="ts">
import RoleBasicFields from '@/views/role/RoleBasicFields.vue';
import RoleInlineError from '@/views/role/components/RoleInlineError.vue';
import {
  ROLE_BASIC_READONLY_HINT,
  type RoleBasicField,
  type RoleBasicFormValues,
  type RoleFormErrors,
} from '@/views/role/roleFormat';

defineOptions({ name: 'RoleConfigBasicTab' });

defineProps<{
  form: RoleBasicFormValues;
  errors: RoleFormErrors;
  canUpdate: boolean;
  error: string;
  showRefresh: boolean;
  showRetry: boolean;
  submitting: boolean;
}>();

const emit = defineEmits<{
  'update:form': [value: RoleBasicFormValues];
  blur: [field: RoleBasicField];
  save: [];
  cancel: [];
  refresh: [];
  retry: [];
}>();
</script>

<template>
  <section id="role-tabpanel-basic" class="tab-panel" role="tabpanel" aria-labelledby="role-tab-basic">
    <h3>基本信息</h3>
    <p v-if="!canUpdate" class="readonly-hint">{{ ROLE_BASIC_READONLY_HINT }}</p>
    <RoleInlineError
      :message="error"
      :show-refresh="showRefresh"
      :show-retry="showRetry"
      :submitting="submitting"
      @refresh="emit('refresh')"
      @retry="emit('retry')"
    />
    <RoleBasicFields
      :model-value="form"
      mode="edit"
      :errors="errors"
      :disabled="!canUpdate || submitting"
      @update:model-value="emit('update:form', $event)"
      @blur="emit('blur', $event)"
    />
    <div class="tab-actions">
      <button type="button" class="secondary-button" :disabled="submitting" @click="emit('cancel')">
        取消
      </button>
      <button
        v-if="canUpdate"
        type="button"
        class="primary-button"
        :disabled="submitting"
        :aria-busy="submitting ? 'true' : undefined"
        @click="emit('save')"
      >
        {{ submitting ? '保存中…' : '保存基本信息' }}
      </button>
    </div>
  </section>
</template>
