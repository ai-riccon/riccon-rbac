<script setup lang="ts">
import { computed } from 'vue';

import {
  DEFAULT_PASSWORD_POLICY,
  PASSWORD_REQUIREMENT_TEXT,
  evaluatePasswordPolicy,
  type PasswordPolicySpec,
} from '@/components/password-policy/passwordPolicy';

defineOptions({ name: 'PasswordPolicyHint' });

const props = withDefaults(
  defineProps<{
    password?: string;
    policy?: PasswordPolicySpec;
    id?: string;
  }>(),
  {
    password: '',
    policy: undefined,
    id: undefined,
  },
);

const effectivePolicy = computed<PasswordPolicySpec>(() => props.policy ?? DEFAULT_PASSWORD_POLICY);

const items = computed(() => {
  const evaluation = evaluatePasswordPolicy(props.password, effectivePolicy.value);
  return [
    {
      key: 'min-length',
      label: `长度不少于 ${effectivePolicy.value.minLength} 个字符`,
      met: evaluation.meetsMinLength,
    },
    {
      key: 'max-length',
      label: `长度不超过 ${effectivePolicy.value.maxLength} 个字符`,
      met: evaluation.length > 0 && evaluation.meetsMaxLength,
    },
    {
      key: 'categories',
      label: `包含至少 ${effectivePolicy.value.requiredCategories} 类字符（大写字母、小写字母、数字、特殊字符）`,
      met: evaluation.meetsCategories,
    },
  ];
});
</script>

<template>
  <div :id="props.id" class="password-policy-hint">
    <p class="policy-requirement">{{ PASSWORD_REQUIREMENT_TEXT }}</p>
    <ul class="policy-checklist" aria-live="polite">
      <li
        v-for="item in items"
        :key="item.key"
        class="policy-item"
        :class="{ 'is-met': item.met }"
        :data-met="item.met ? 'true' : 'false'"
      >
        <span class="policy-icon" aria-hidden="true">{{ item.met ? '✓' : '·' }}</span>
        <span class="policy-label">{{ item.label }}</span>
        <span class="policy-status">{{ item.met ? '已满足' : '未满足' }}</span>
      </li>
    </ul>
  </div>
</template>

<style scoped lang="scss" src="./PasswordPolicyHint.scss"></style>
