<script setup lang="ts">
import { computed } from 'vue';

defineOptions({ name: 'AuditPagination' });

const props = defineProps<{
  total: number;
  totalCapped: boolean;
  pageNum: number;
  pageSize: number;
  nextCursor: string | null;
  cursorMode: boolean;
  canPrevCursor: boolean;
  loading: boolean;
}>();

const emit = defineEmits<{
  prev: [];
  next: [];
  'prev-cursor': [];
  reset: [];
  'page-size': [size: number];
}>();

const sizeOptions = [10, 20, 50, 100, 200];
const cursorNext = computed(() =>
  props.cursorMode || props.totalCapped || props.pageNum * props.pageSize > 10000);
const nextDisabled = computed(() => props.loading || props.nextCursor === null);
const prevDisabled = computed(() => props.loading || props.pageNum <= 1);

function onSizeChange(event: Event): void {
  emit('page-size', Number((event.target as HTMLSelectElement).value));
}
</script>

<template>
  <nav class="audit-pagination" aria-label="审计日志分页">
    <p class="audit-pagination__total">
      {{ props.totalCapped ? '共 10,000+ 条（封顶）' : `共 ${props.total} 条` }}
    </p>
    <p v-if="props.cursorMode" class="audit-pagination__notice" role="status">
      结果超过 10,000 条，已使用游标分页继续查看。
    </p>
    <div class="audit-pagination__controls">
      <label class="audit-pagination__size" for="auditPageSize">
        <span>每页条数</span>
        <select id="auditPageSize" :value="props.pageSize" :disabled="props.loading" @change="onSizeChange">
          <option v-for="size in sizeOptions" :key="size" :value="size">{{ size }}</option>
        </select>
      </label>
      <button
        v-if="!props.cursorMode"
        type="button"
        :disabled="prevDisabled"
        @click="emit('prev')"
      >
        上一页
      </button>
      <button
        v-else
        type="button"
        :disabled="props.loading || !props.canPrevCursor"
        @click="emit('prev-cursor')"
      >
        上一页（游标）
      </button>
      <button type="button" :disabled="nextDisabled" @click="emit('next')">
        {{ cursorNext ? '下一页（游标）' : '下一页' }}
      </button>
      <button
        v-if="props.cursorMode || props.pageNum > 1 || props.totalCapped"
        type="button"
        :disabled="props.loading"
        @click="emit('reset')"
      >
        回到第 1 页
      </button>
      <span v-if="props.nextCursor === null" class="audit-pagination__end">已到末页</span>
    </div>
  </nav>
</template>

<style scoped lang="scss" src="./styles/AuditPanels.scss"></style>
