<script setup lang="ts">
import type { LoginLogItem } from '@/api/audit';
import {
  EVENT_TYPE_LABELS,
  RESULT_LABELS,
  displayOrDash,
  formatAuditTime,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'LoginAuditTable' });

defineProps<{ items: LoginLogItem[] }>();
const emit = defineEmits<{ detail: [item: LoginLogItem] }>();
</script>

<template>
  <div class="audit-table-wrap">
    <table class="audit-table">
      <thead>
        <tr>
          <th scope="col">操作时间</th>
          <th scope="col">登录账号</th>
          <th scope="col">事件类型</th>
          <th scope="col">来源地址</th>
          <th scope="col">结果</th>
          <th scope="col">失败原因</th>
          <th scope="col">操作人</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.logId">
          <td>{{ formatAuditTime(item.operateTime) }}</td>
          <td>{{ displayOrDash(item.loginAccount) }}</td>
          <td>
            <span class="audit-badge" :class="item.resultStatus === 'SUCCESS' ? 'is-success' : 'is-failure'">
              {{ EVENT_TYPE_LABELS[item.eventType] }}
            </span>
          </td>
          <td>{{ displayOrDash(item.sourceIp) }}</td>
          <td>{{ RESULT_LABELS[item.resultStatus] }}</td>
          <td>{{ displayOrDash(item.failureReason) }}</td>
          <td>
            {{ item.eventType === 'FORCE_LOGOUT' ? displayOrDash(item.operatorAccount) : '—' }}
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
