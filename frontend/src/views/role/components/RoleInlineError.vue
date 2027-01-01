<script setup lang="ts">
withDefaults(
  defineProps<{
    message: string;
    showRefresh?: boolean;
    showRetry?: boolean;
    submitting?: boolean;
  }>(),
  { showRefresh: false, showRetry: false, submitting: false },
);

const emit = defineEmits<{ refresh: []; retry: [] }>();
</script>

<template>
  <div v-if="message" class="page-error" role="alert">
    <span>{{ message }}</span>
    <button
      v-if="showRefresh"
      type="button"
      class="secondary-button"
      :disabled="submitting"
      :aria-busy="submitting ? 'true' : undefined"
      @click="emit('refresh')"
    >
      {{ submitting ? '处理中…' : '刷新数据' }}
    </button>
    <button
      v-if="showRetry"
      type="button"
      class="secondary-button"
      :disabled="submitting"
      :aria-busy="submitting ? 'true' : undefined"
      @click="emit('retry')"
    >
      {{ submitting ? '处理中…' : '重试' }}
    </button>
  </div>
</template>
