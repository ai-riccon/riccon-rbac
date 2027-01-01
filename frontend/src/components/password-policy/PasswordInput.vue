<script setup lang="ts">
import { ref } from 'vue';

defineOptions({ name: 'PasswordInput' });

const props = withDefaults(
  defineProps<{
    id: string;
    modelValue: string;
    placeholder?: string;
    autocomplete?: string;
    disabled?: boolean;
    required?: boolean;
    invalid?: boolean;
    describedBy?: string;
    maxlength?: number;
  }>(),
  {
    placeholder: '',
    autocomplete: 'off',
    disabled: false,
    required: false,
    invalid: false,
    describedBy: undefined,
    maxlength: 128,
  },
);

const emit = defineEmits<{
  'update:modelValue': [value: string];
  blur: [];
}>();

const isVisible = ref(false);

function handleInput(event: Event): void {
  emit('update:modelValue', (event.target as HTMLInputElement).value);
}

function toggleVisibility(): void {
  if (props.disabled) {
    return;
  }
  isVisible.value = !isVisible.value;
}
</script>

<template>
  <div class="password-input">
    <input
      :id="props.id"
      class="password-input-control"
      :value="props.modelValue"
      :type="isVisible ? 'text' : 'password'"
      :placeholder="props.placeholder"
      :autocomplete="props.autocomplete"
      :maxlength="props.maxlength"
      :disabled="props.disabled"
      :required="props.required"
      :aria-required="props.required ? 'true' : undefined"
      :aria-invalid="props.invalid ? 'true' : undefined"
      :aria-describedby="props.describedBy || undefined"
      @input="handleInput"
      @blur="emit('blur')"
    />
    <button
      type="button"
      class="password-input-toggle"
      :aria-controls="props.id"
      :aria-pressed="isVisible ? 'true' : 'false'"
      :disabled="props.disabled"
      @click="toggleVisibility"
    >
      {{ isVisible ? '隐藏密码' : '显示密码' }}
    </button>
  </div>
</template>

<style scoped lang="scss" src="./PasswordInput.scss"></style>
