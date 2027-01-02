<script setup lang="ts">
import type { OperationFilters } from '@/stores/audit';
import {
  MODULE_LABELS,
  MODULE_OPTIONS,
  OPERATION_LABELS,
  OPERATION_OPTIONS,
  RESULT_LABELS,
  RESULT_OPTIONS,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'OperationAuditFilter' });

const props = withDefaults(
  defineProps<{
    filters: OperationFilters;
    loading: boolean;
    selectedConditions: Array<{ field: keyof OperationFilters; label: string }>;
    timeError?: string;
  }>(),
  { timeError: '' },
);

const emit = defineEmits<{
  'update:filters': [value: Partial<OperationFilters>];
  query: [];
  clear: [];
  'remove-condition': [field: keyof OperationFilters];
}>();

function update<K extends keyof OperationFilters>(field: K, value: OperationFilters[K]): void {
  emit('update:filters', { [field]: value } as Pick<OperationFilters, K>);
}
</script>

<template>
  <form class="audit-filter" aria-label="操作审计筛选" @submit.prevent="emit('query')">
    <p class="audit-filter__hint">未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。</p>
    <div class="audit-filter__grid">
      <label class="audit-field" for="auditStartTimeFilter">
        <span>开始时间（含）</span>
        <input
          id="auditStartTimeFilter"
          type="datetime-local"
          :value="props.filters.startTime"
          :aria-invalid="props.timeError ? 'true' : undefined"
          aria-describedby="auditTimeRangeError"
          @input="update('startTime', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditEndTimeFilter">
        <span>结束时间（不含）</span>
        <input
          id="auditEndTimeFilter"
          type="datetime-local"
          :value="props.filters.endTime"
          :aria-invalid="props.timeError ? 'true' : undefined"
          aria-describedby="auditTimeRangeError"
          @input="update('endTime', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditOperatorAccountFilter">
        <span>操作人账号</span>
        <input
          id="auditOperatorAccountFilter"
          type="text"
          maxlength="64"
          placeholder="精确匹配"
          :value="props.filters.operatorAccount"
          @input="update('operatorAccount', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditModuleFilter">
        <span>模块</span>
        <select
          id="auditModuleFilter"
          :value="props.filters.moduleType"
          @change="update('moduleType', ($event.target as HTMLSelectElement).value as OperationFilters['moduleType'])"
        >
          <option value="ALL">全部</option>
          <option v-for="item in MODULE_OPTIONS" :key="item" :value="item">{{ MODULE_LABELS[item] }}</option>
        </select>
      </label>
      <label class="audit-field" for="auditOperationTypeFilter">
        <span>操作类型</span>
        <select
          id="auditOperationTypeFilter"
          :value="props.filters.operationType"
          @change="update('operationType', ($event.target as HTMLSelectElement).value as OperationFilters['operationType'])"
        >
          <option value="ALL">全部</option>
          <option v-for="item in OPERATION_OPTIONS" :key="item" :value="item">{{ OPERATION_LABELS[item] }}</option>
        </select>
      </label>
      <label class="audit-field" for="auditResultStatusFilter">
        <span>结果</span>
        <select
          id="auditResultStatusFilter"
          :value="props.filters.resultStatus"
          @change="update('resultStatus', ($event.target as HTMLSelectElement).value as OperationFilters['resultStatus'])"
        >
          <option value="ALL">全部</option>
          <option v-for="item in RESULT_OPTIONS" :key="item" :value="item">{{ RESULT_LABELS[item] }}</option>
        </select>
      </label>
    </div>
    <p v-if="props.timeError" id="auditTimeRangeError" class="audit-field__error" role="alert">
      {{ props.timeError }}
    </p>
    <div class="audit-filter__actions">
      <div class="audit-filter__chips" role="group" aria-label="已选条件">
        <span v-for="chip in props.selectedConditions" :key="chip.field" class="audit-chip">
          {{ chip.label }}
          <button type="button" aria-label="移除筛选" @click="emit('remove-condition', chip.field)">×</button>
        </span>
      </div>
      <div class="audit-filter__buttons">
        <button type="button" class="primary-button" :disabled="props.loading" @click="emit('query')">查询</button>
        <button type="button" :disabled="props.loading" @click="emit('clear')">清除全部筛选</button>
      </div>
    </div>
    <p class="audit-filter__sort">排序：操作时间降序，最新在前</p>
  </form>
</template>

<style scoped lang="scss" src="./styles/AuditPanels.scss"></style>
