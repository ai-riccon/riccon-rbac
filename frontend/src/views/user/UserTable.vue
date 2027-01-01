<script setup lang="ts">
import { computed } from 'vue';

import type { UserItem } from '@/api/user';
import { USER_CURRENT_USER_DELETE_REASON, USER_INITIAL_ADMIN_REASON } from '@/views/user/userFormat';

defineOptions({ name: 'UserTable' });

const props = defineProps<{
  list: UserItem[];
  total: number;
  pageNum: number;
  pageSize: number;
  loading: boolean;
  canUpdate: boolean;
  canStatus: boolean;
  canReset: boolean;
  canDelete: boolean;
  canSensitive: boolean;
  currentUserId: string;
}>();

const emit = defineEmits<{
  edit: [user: UserItem];
  reset: [user: UserItem];
  'toggle-status': [user: UserItem];
  delete: [user: UserItem];
  'full-info': [user: UserItem];
  'page-change': [page: number];
  'page-size-change': [size: number];
}>();

const pageCount = computed(() => Math.max(1, Math.ceil(props.total / Math.max(1, props.pageSize))));

function canDisableUser(user: UserItem): boolean {
  return props.canStatus && !user.isInitialAdmin;
}

function canDeleteUser(user: UserItem): boolean {
  if (!props.canDelete || user.isInitialAdmin) {
    return false;
  }
  return props.currentUserId !== user.userId;
}

function deleteReason(user: UserItem): string {
  if (user.isInitialAdmin) {
    return USER_INITIAL_ADMIN_REASON;
  }
  if (props.currentUserId === user.userId) {
    return USER_CURRENT_USER_DELETE_REASON;
  }
  return '';
}

function onPageSize(event: Event): void {
  emit('page-size-change', Number((event.target as HTMLSelectElement).value));
}
</script>

<template>
  <section class="table-card">
    <p v-if="loading" class="loading-text" role="status" aria-busy="true">正在加载用户列表…</p>
    <table class="user-table">
      <caption class="sr-only">用户列表</caption>
      <thead>
        <tr>
          <th>用户</th>
          <th>归属部门</th>
          <th>角色</th>
          <th>状态</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="user in list" :key="user.userId">
          <td>
            <div class="user-name">{{ user.realName }}</div>
            <div class="user-account">{{ user.loginAccount }}</div>
            <span v-if="user.isInitialAdmin" class="badge">初始超级管理员</span>
          </td>
          <td>{{ user.deptName || '—' }}</td>
          <td>
            <span v-if="user.roles.length > 0">{{ user.roles.map((role) => role.roleName).join('、') }}</span>
            <span v-else>—</span>
          </td>
          <td>
            <span class="status-badge">{{ user.enableStatus === 'ENABLED' ? '启用' : '停用' }}</span>
          </td>
          <td class="row-actions">
            <button v-if="canSensitive" type="button" class="text-button" @click="emit('full-info', user)">
              查看完整信息
            </button>
            <button v-if="canUpdate" type="button" class="text-button" @click="emit('edit', user)">编辑</button>
            <button v-if="canReset" type="button" class="text-button" @click="emit('reset', user)">重置密码</button>
            <button
              v-if="canStatus"
              type="button"
              class="text-button"
              :disabled="user.enableStatus === 'ENABLED' ? !canDisableUser(user) : false"
              :aria-describedby="user.isInitialAdmin ? `reason-${user.userId}` : undefined"
              @click="emit('toggle-status', user)"
            >
              {{ user.enableStatus === 'ENABLED' ? '停用' : '启用' }}
            </button>
            <button
              v-if="canDelete"
              type="button"
              class="text-button danger-text"
              :disabled="!canDeleteUser(user)"
              :aria-describedby="deleteReason(user) ? `reason-${user.userId}` : undefined"
              @click="emit('delete', user)"
            >
              删除
            </button>
            <span
              v-if="canStatus && user.isInitialAdmin"
              :id="`reason-${user.userId}`"
              class="disabled-reason"
            >
              {{ USER_INITIAL_ADMIN_REASON }}
            </span>
            <span
              v-else-if="canDelete && !canDeleteUser(user)"
              :id="`reason-${user.userId}`"
              class="disabled-reason"
            >
              {{ deleteReason(user) }}
            </span>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="pagination">
      <span>共 {{ total }} 条</span>
      <label for="userPageSize">每页条数</label>
      <select id="userPageSize" :value="pageSize" :disabled="loading" @change="onPageSize">
        <option :value="10">10</option>
        <option :value="20">20</option>
        <option :value="50">50</option>
        <option :value="100">100</option>
      </select>
      <button type="button" :disabled="pageNum <= 1 || loading" @click="emit('page-change', pageNum - 1)">
        上一页
      </button>
      <span>{{ pageNum }} / {{ pageCount }}</span>
      <button type="button" :disabled="pageNum >= pageCount || loading" @click="emit('page-change', pageNum + 1)">
        下一页
      </button>
    </div>
  </section>
</template>

<style scoped lang="scss" src="./styles/UserTable.scss"></style>
