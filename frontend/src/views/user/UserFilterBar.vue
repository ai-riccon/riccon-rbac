<script setup lang="ts">
import { computed } from 'vue';

import type { UserEnableStatus } from '@/api/user';
import type { UserFilters } from '@/stores/user';
import { USER_SORT_DESCRIPTION } from '@/views/user/userFormat';
import type { DeptOption, OptionState } from '@/views/user/useUserReferenceOptions';

defineOptions({ name: 'UserFilterBar' });

const props = defineProps<{
  filters: UserFilters;
  deptOptions: DeptOption[];
  deptState: OptionState;
  loading: boolean;
  selectedConditions: Array<{ field: 'loginAccount' | 'realName' | 'deptId' | 'enableStatus'; label: string }>;
}>();

const emit = defineEmits<{
  'update:filters': [patch: Partial<UserFilters>];
  query: [];
  clear: [];
  'remove-filter': [field: 'loginAccount' | 'realName' | 'deptId' | 'enableStatus'];
  'retry-dept': [];
}>();

const loginAccount = computed({
  get: () => props.filters.loginAccount,
  set: (value: string) => emit('update:filters', { loginAccount: value }),
});
const realName = computed({
  get: () => props.filters.realName,
  set: (value: string) => emit('update:filters', { realName: value }),
});
const deptId = computed({
  get: () => props.filters.deptId,
  set: (value: string) => emit('update:filters', { deptId: value }),
});
const enableStatus = computed({
  get: () => props.filters.enableStatus,
  set: (value: UserEnableStatus | 'ALL') => emit('update:filters', { enableStatus: value }),
});
</script>

<template>
  <section class="filter-section">
    <div class="filter-bar" aria-label="用户筛选">
      <label for="userLoginAccountFilter">登录账号</label>
      <input
        id="userLoginAccountFilter"
        v-model="loginAccount"
        type="text"
        maxlength="64"
        placeholder="按登录账号包含筛选"
        :disabled="loading"
      />
      <label for="userRealNameFilter">姓名</label>
      <input
        id="userRealNameFilter"
        v-model="realName"
        type="text"
        maxlength="64"
        placeholder="按姓名包含筛选"
        :disabled="loading"
      />
      <label for="userDeptFilter">归属部门</label>
      <select id="userDeptFilter" v-model="deptId" :disabled="loading || deptState !== 'ready'">
        <option value="">全部部门</option>
        <option v-for="dept in deptOptions" :key="dept.deptId" :value="dept.deptId">
          {{ '　'.repeat(dept.depth) + dept.deptName }}
        </option>
      </select>
      <span v-if="deptState !== 'ready'" class="field-hint">
        {{ deptState === 'loading' ? '正在加载部门选项…' : '部门选项加载失败/无权限，已显示用户列表。' }}
      </span>
      <button v-if="deptState === 'error'" type="button" class="text-button" @click="emit('retry-dept')">
        重试加载
      </button>
      <label for="userEnableStatusFilter">状态</label>
      <select id="userEnableStatusFilter" v-model="enableStatus" :disabled="loading">
        <option value="ALL">全部状态</option>
        <option value="ENABLED">启用</option>
        <option value="DISABLED">停用</option>
      </select>
      <button type="button" class="primary-button" :disabled="loading" @click="emit('query')">查询</button>
      <button type="button" :disabled="loading" @click="emit('clear')">清除全部筛选</button>
      <span class="sort-hint">{{ USER_SORT_DESCRIPTION }}</span>
    </div>
    <div v-if="selectedConditions.length > 0" class="filter-chips" aria-label="已选条件">
      <span>已选条件：</span>
      <span v-for="chip in selectedConditions" :key="chip.field" class="filter-chip">
        {{ chip.label }}
        <button type="button" :aria-label="`移除筛选：${chip.label}`" @click="emit('remove-filter', chip.field)">
          移除
        </button>
      </span>
    </div>
  </section>
</template>

<style scoped lang="scss" src="./styles/UserFilterBar.scss"></style>
