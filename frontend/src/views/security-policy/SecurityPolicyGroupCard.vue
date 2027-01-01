<script setup lang="ts">
import type {
  SecurityPolicyField,
  SecurityPolicyFieldDefinition,
  SecurityPolicyFormErrors,
  SecurityPolicyValues,
} from '@/views/security-policy/securityPolicyFormat';

defineOptions({ name: 'SecurityPolicyGroupCard' });

const props = withDefaults(
  defineProps<{
    title: string;
    fields: SecurityPolicyFieldDefinition[];
    values: SecurityPolicyValues;
    errors?: SecurityPolicyFormErrors;
    readOnly?: boolean;
    disabled?: boolean;
  }>(),
  {
    errors: () => ({}),
    readOnly: false,
    disabled: false,
  },
);

const emit = defineEmits<{
  update: [field: SecurityPolicyField, value: string];
  blur: [field: SecurityPolicyField];
}>();

function handleInput(field: SecurityPolicyField, event: Event): void {
  const target = event.target as HTMLInputElement | null;
  emit('update', field, target?.value ?? '');
}
</script>

<template>
  <section class="policy-group-card">
    <h2 class="group-title">{{ props.title }}</h2>
    <div class="field-list">
      <div v-for="item in props.fields" :key="item.field" class="policy-field">
        <label :for="item.field" class="field-label">{{ item.label }}</label>
        <input
          :id="item.field"
          class="field-input"
          type="text"
          inputmode="numeric"
          :value="props.values[item.field]"
          :readonly="props.readOnly"
          :disabled="props.disabled"
          :aria-invalid="props.errors[item.field] ? 'true' : undefined"
          :aria-describedby="
            props.errors[item.field] ? `${item.field}-error` : `${item.field}-hint`
          "
          :aria-errormessage="props.errors[item.field] ? `${item.field}-error` : undefined"
          @input="handleInput(item.field, $event)"
          @blur="emit('blur', item.field)"
        />
        <p :id="`${item.field}-hint`" class="field-hint">{{ item.hint }}</p>
        <p
          v-if="props.errors[item.field]"
          :id="`${item.field}-error`"
          class="field-error"
          role="alert"
        >
          {{ props.errors[item.field] }}
        </p>
      </div>
    </div>
  </section>
</template>

<style scoped lang="scss" src="./SecurityPolicyGroupCard.scss"></style>
