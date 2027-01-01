<script setup lang="ts">
import type { OnlineSessionItem } from '@/api/auth-session';
import { formatUtc8DateTime } from '@/views/sessions/sessionFormat';

defineOptions({ name: 'OnlineSessionsTable' });

const props = defineProps<{
  items: OnlineSessionItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  canForceLogout: boolean;
}>();

const emit = defineEmits<{
  pageChange: [pageNum: number];
  pageSizeChange: [pageSize: number];
  forceOffline: [item: OnlineSessionItem, event: MouseEvent];
}>();

const PAGE_SIZE_OPTIONS = [10, 20, 50, 100];

function handlePageSizeChange(event: Event): void {
  const target = event.target as HTMLSelectElement | null;
  const pageSize = Number(target?.value);
  if (Number.isInteger(pageSize) && pageSize > 0) {
    emit('pageSizeChange', pageSize);
  }
}
</script>

<template>
  <div class="table-wrapper">
    <table class="session-table">
      <thead>
        <tr>
          <th scope="col">在线用户</th>
          <th scope="col">登录时间</th>
          <th scope="col">最后活动时间</th>
          <th scope="col">来源地址</th>
          <th scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in props.items" :key="`${item.userId}-${item.loginTime}`">
          <td>{{ item.loginAccount }}</td>
          <td>{{ formatUtc8DateTime(item.loginTime) }}</td>
          <td>{{ formatUtc8DateTime(item.lastActiveTime) }}</td>
          <td class="wrap-cell">{{ item.sourceIp }}</td>
          <td class="actions-cell">
            <button
              v-if="props.canForceLogout"
              type="button"
              class="text-button"
              @click="emit('forceOffline', item, $event)"
            >
              强制下线
            </button>
            <span v-else>—</span>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
  <footer class="pagination">
    <span>共 {{ props.total }} 条</span>
    <label class="page-size-label">
      每页条数
      <select
        class="page-size-select"
        aria-label="每页条数"
        :value="props.pageSize"
        :disabled="props.loading"
        @change="handlePageSizeChange"
      >
        <option v-for="size in PAGE_SIZE_OPTIONS" :key="size" :value="size">{{ size }}</option>
      </select>
    </label>
    <button
      type="button"
      class="secondary-button"
      :disabled="props.loading || props.pageNum <= 1"
      @click="emit('pageChange', props.pageNum - 1)"
    >
      上一页
    </button>
    <span>第 {{ props.pageNum }} 页</span>
    <button
      type="button"
      class="secondary-button"
      :disabled="props.loading || props.pageNum * props.pageSize >= props.total"
      @click="emit('pageChange', props.pageNum + 1)"
    >
      下一页
    </button>
  </footer>
</template>

<style scoped lang="scss">
.table-wrapper {
  overflow-x: auto;
  border: var(--ric-border-width) solid var(--ric-color-border-subtle);
  border-radius: var(--ric-radius-md);
  background: var(--ric-color-bg-surface);
}

.session-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--ric-font-size-14);
}

.session-table th,
.session-table td {
  padding: var(--ric-space-12);
  border-bottom: var(--ric-border-width) solid var(--ric-color-border-subtle);
  text-align: left;
  vertical-align: top;
}

.session-table th {
  background: var(--ric-color-bg-subtle);
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-12);
  font-weight: var(--ric-font-weight-medium);
  white-space: nowrap;
}

.session-table tbody tr:last-child td {
  border-bottom: 0;
}

.wrap-cell {
  overflow-wrap: anywhere;
}

.actions-cell {
  white-space: nowrap;
}

.text-button {
  min-height: var(--ric-control-height-sm);
  padding: 0 var(--ric-space-8);
  border: 0;
  background: transparent;
  color: var(--ric-color-primary-default);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

.text-button:hover {
  color: var(--ric-color-primary-hover);
  text-decoration: underline;
}

.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--ric-space-12);
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
}

.page-size-label {
  display: inline-flex;
  align-items: center;
  gap: var(--ric-space-8);
}

.page-size-select {
  min-height: var(--ric-control-height-sm);
  padding: 0 var(--ric-space-8);
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
}

.secondary-button {
  min-height: var(--ric-control-height);
  padding: 0 var(--ric-space-16);
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
