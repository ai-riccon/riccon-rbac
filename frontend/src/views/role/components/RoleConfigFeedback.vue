<script setup lang="ts">
import { ref } from 'vue';

defineOptions({ name: 'RoleConfigFeedback' });

defineProps<{
  messages: string[];
  partialFailed: boolean;
}>();

const summaryRef = ref<HTMLElement | null>(null);

function focusSummary(): void {
  summaryRef.value?.focus();
}

defineExpose({ focusSummary });
</script>

<template>
  <p v-if="partialFailed" class="partial-failure-hint" role="status">
    部分数据加载失败：菜单树或部门树暂不可用，对应标签暂不可保存。
  </p>
  <div
    v-if="messages.length > 0"
    ref="summaryRef"
    class="form-error-summary"
    role="alert"
    tabindex="-1"
  >
    <p class="summary-title">请修正以下问题后再继续</p>
    <ul class="summary-list">
      <li v-for="message in messages" :key="message">{{ message }}</li>
    </ul>
  </div>
</template>
