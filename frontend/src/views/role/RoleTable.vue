<script setup lang="ts">
import type { RoleItem } from '@/api/role';
import {
  ROLE_BUILTIN_ROW_REASON,
  ROLE_RELATED_USER_REASON,
  dataScopeTypeLabel,
  enableStatusLabel,
} from '@/views/role/roleFormat';

defineOptions({ name: 'RoleTable' });

const props = withDefaults(
  defineProps<{
    roles: RoleItem[];
    readOnly?: boolean;
    canConfig?: boolean;
    canStatus?: boolean;
    canDelete?: boolean;
    submitting?: boolean;
  }>(),
  {
    readOnly: false,
    canConfig: true,
    canStatus: true,
    canDelete: true,
    submitting: false,
  },
);

const emit = defineEmits<{
  config: [role: RoleItem];
  disable: [role: RoleItem];
  enable: [role: RoleItem];
  delete: [role: RoleItem, event: MouseEvent];
}>();

function scopeText(role: RoleItem): string {
  if (role.dataScopeType === 'CUSTOM') {
    return `自定义部门（${role.customDeptIds.length} 个）`;
  }
  return dataScopeTypeLabel(role.dataScopeType);
}

function isRowDisabled(role: RoleItem): boolean {
  return role.isBuiltin || props.submitting;
}

function handleDelete(role: RoleItem, event: MouseEvent): void {
  if (role.isBuiltin || role.userCount > 0) {
    return;
  }
  emit('delete', role, event);
}

function deleteReasonIds(role: RoleItem): string | undefined {
  const ids: string[] = [];
  if (role.isBuiltin) {
    ids.push(`builtin-reason-${role.roleId}`);
  }
  if (role.userCount > 0) {
    ids.push(`related-reason-${role.roleId}`);
  }
  return ids.length > 0 ? ids.join(' ') : undefined;
}
</script>

<template>
  <div class="role-table-wrap">
    <table class="role-table">
      <thead>
        <tr>
          <th scope="col">角色</th>
          <th scope="col">状态</th>
          <th scope="col">数据范围</th>
          <th scope="col">关联用户数</th>
          <th v-if="!props.readOnly" scope="col">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="role in props.roles" :key="role.roleId">
          <td>
            <div class="role-main">
              <span class="role-name">{{ role.roleName }}</span>
              <span v-if="role.isBuiltin" class="builtin-badge">内置</span>
            </div>
            <div class="role-code">{{ role.roleCode }}</div>
            <p v-if="role.remark" class="role-remark">{{ role.remark }}</p>
            <p v-if="role.isBuiltin" :id="`builtin-reason-${role.roleId}`" class="row-disabled-reason">
              {{ ROLE_BUILTIN_ROW_REASON }}
            </p>
          </td>
          <td><span class="status-badge">{{ enableStatusLabel(role.enableStatus) }}</span></td>
          <td>{{ scopeText(role) }}</td>
          <td>{{ role.userCount }}</td>
          <td v-if="!props.readOnly" class="role-actions">
            <button
              v-if="props.canConfig"
              type="button"
              class="link-button"
              :disabled="role.isBuiltin || props.submitting"
              :aria-describedby="role.isBuiltin ? `builtin-reason-${role.roleId}` : undefined"
              @click="emit('config', role)"
            >
              配置
            </button>
            <button
              v-if="props.canStatus"
              type="button"
              class="link-button"
              :disabled="isRowDisabled(role)"
              :aria-busy="props.submitting ? 'true' : undefined"
              :aria-describedby="role.isBuiltin ? `builtin-reason-${role.roleId}` : undefined"
              @click="role.enableStatus === 'ENABLED' ? emit('disable', role) : emit('enable', role)"
            >
              {{ props.submitting ? '处理中…' : (role.enableStatus === 'ENABLED' ? '停用' : '启用') }}
            </button>
            <button
              v-if="props.canDelete"
              type="button"
              class="link-button danger-link"
              :disabled="role.isBuiltin || role.userCount > 0 || props.submitting"
              :aria-busy="props.submitting ? 'true' : undefined"
              :aria-describedby="deleteReasonIds(role)"
              @click="handleDelete(role, $event)"
            >
              {{ props.submitting ? '处理中…' : '删除' }}
            </button>
            <p v-if="role.userCount > 0" :id="`related-reason-${role.roleId}`" class="row-disabled-reason">
              {{ ROLE_RELATED_USER_REASON }}
            </p>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleTable.scss"></style>
