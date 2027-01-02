<script setup lang="ts">
import type { LoginFilters } from '@/stores/audit';
import {
  EVENT_TYPE_LABELS,
  EVENT_TYPE_OPTIONS,
  RESULT_LABELS,
  RESULT_OPTIONS,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'LoginAuditFilter' });

const props = withDefaults(
  defineProps<{
    filters: LoginFilters;
    loading: boolean;
    selectedConditions: Array<{ field: keyof LoginFilters; label: string }>;
    timeError?: string;
  }>(),
  { timeError: '' },
);

const emit = defineEmits<{
  'update:filters': [value: Partial<LoginFilters>];
  query: [];
  clear: [];
  'remove-condition': [field: keyof LoginFilters];
}>();

function update<K extends keyof LoginFilters>(field: K, value: LoginFilters[K]): void {
  emit('update:filters', { [field]: value } as Pick<LoginFilters, K>);
}
</script>

<template>
  <form class="audit-filter" aria-label="登录日志筛选" @submit.prevent="emit('query')">
    <p class="audit-filter__hint">未指定时间范围时查询当前全部在线日志分区；结束时间不包含在本查询内。</p>
    <div class="audit-filter__grid">
      <label class="audit-field" for="auditLoginAccountFilter">
        <span>登录账号</span>
        <input
          id="auditLoginAccountFilter"
          type="text"
          maxlength="64"
          placeholder="精确匹配"
          :value="props.filters.loginAccount"
          @input="update('loginAccount', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditStartTimeFilter">
        <span>开始时间（含）</span>
        <input
          id="auditStartTimeFilter"
          type="datetime-local"
          :value="props.filters.startTime"
          :aria-invalid="props.timeError ? 'true' : undefined"
          aria-describedby="auditLoginTimeRangeError"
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
          aria-describedby="auditLoginTimeRangeError"
          @input="update('endTime', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditSourceIpFilter">
        <span>来源地址</span>
        <input
          id="auditSourceIpFilter"
          type="text"
          maxlength="64"
          placeholder="精确匹配"
          :value="props.filters.sourceIp"
          @input="update('sourceIp', ($event.target as HTMLInputElement).value)"
        />
      </label>
      <label class="audit-field" for="auditEventTypeFilter">
        <span>事件类型</span>
        <select
          id="auditEventTypeFilter"
          :value="props.filters.eventType"
          @change="update('eventType', ($event.target as HTMLSelectElement).value as LoginFilters['eventType'])"
        >
          <option value="ALL">全部</option>
          <option v-for="item in EVENT_TYPE_OPTIONS" :key="item" :value="item">{{ EVENT_TYPE_LABELS[item] }}</option>
        </select>
      </label>
      <label class="audit-field" for="auditResultStatusFilter">
        <span>结果</span>
        <select
          id="auditResultStatusFilter"
          :value="props.filters.resultStatus"
          @change="update('resultStatus', ($event.target as HTMLSelectElement).value as LoginFilters['resultStatus'])"
        >
          <option value="ALL">全部</option>
          <option v-for="item in RESULT_OPTIONS" :key="item" :value="item">{{ RESULT_LABELS[item] }}</option>
        </select>
      </label>
    </div>
    <p v-if="props.timeError" id="auditLoginTimeRangeError" class="audit-field__error" role="alert">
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
