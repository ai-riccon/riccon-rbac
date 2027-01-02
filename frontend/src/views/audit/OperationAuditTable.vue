<script setup lang="ts">
import type { OperationLogItem } from '@/api/audit';
import {
  MODULE_LABELS,
  OPERATION_LABELS,
  RESULT_LABELS,
  displayOrDash,
  formatAuditTime,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'OperationAuditTable' });

defineProps<{ items: OperationLogItem[] }>();
const emit = defineEmits<{ detail: [item: OperationLogItem] }>();
</script>

<template>
  <div class="audit-table-wrap">
    <table class="audit-table">
      <thead>
        <tr>
          <th scope="col">操作时间</th>
          <th scope="col">操作人</th>
          <th scope="col">模块</th>
          <th scope="col">操作类型</th>
          <th scope="col">操作对象</th>
          <th scope="col">结果</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.logId">
          <td>{{ formatAuditTime(item.operateTime) }}</td>
          <td>{{ displayOrDash(item.operatorAccount) }}</td>
          <td>{{ MODULE_LABELS[item.moduleType] }}</td>
          <td>{{ OPERATION_LABELS[item.operationType] }}</td>
          <td>{{ displayOrDash(item.targetName) }}</td>
          <td>
            <span class="audit-badge" :class="item.resultStatus === 'SUCCESS' ? 'is-success' : 'is-failure'">
              {{ RESULT_LABELS[item.resultStatus] }}
            </span>
          </td>
          <td>
            <button type="button" class="text-button" @click="emit('detail', item)">详情</button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped lang="scss" src="./styles/AuditPanels.scss"></style>
