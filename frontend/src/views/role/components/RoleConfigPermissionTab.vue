<script setup lang="ts">
import type { MenuTreeNode } from '@/api/menu';
import RoleInlineError from '@/views/role/components/RoleInlineError.vue';
import RolePermissionTree from '@/views/role/RolePermissionTree.vue';
import {
  ROLE_MENU_TREE_UNAVAILABLE_CONFIG,
  ROLE_PERMISSION_READONLY_HINT,
  ROLE_PERMISSION_SECTION_HINT,
} from '@/views/role/roleFormat';

defineOptions({ name: 'RoleConfigPermissionTab' });

defineProps<{
  modelValue: string[];
  tree: MenuTreeNode[];
  menuLoading: boolean;
  menuError: boolean;
  menuAvailable: boolean;
  error: string;
  showRefresh: boolean;
  showRetry: boolean;
  canAssign: boolean;
  submitting: boolean;
  assignedText: string;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: string[]];
  save: [];
  cancel: [];
  refresh: [];
  retry: [];
  retryMenu: [];
}>();
</script>

<template>
  <section id="role-tabpanel-permission" class="tab-panel" role="tabpanel" aria-labelledby="role-tab-permission">
    <h3>权限项</h3>
    <p v-if="!canAssign" class="readonly-hint">{{ ROLE_PERMISSION_READONLY_HINT }}</p>
    <p v-else class="section-hint">{{ ROLE_PERMISSION_SECTION_HINT }}</p>
    <RoleInlineError
      :message="error"
      :show-refresh="showRefresh"
      :show-retry="showRetry"
      :submitting="submitting"
      @refresh="emit('refresh')"
      @retry="emit('retry')"
    />
    <p v-if="menuLoading" class="field-hint">正在加载菜单树…</p>
    <div v-else-if="menuError" class="local-error" role="alert">
      <span>{{ ROLE_MENU_TREE_UNAVAILABLE_CONFIG }}</span>
      <button type="button" class="secondary-button" @click="emit('retryMenu')">重试</button>
    </div>
    <RolePermissionTree
      v-if="menuAvailable"
      :model-value="modelValue"
      :tree="tree"
      :disabled="!canAssign || submitting"
      @update:model-value="emit('update:modelValue', $event)"
    />
    <div v-else class="assigned-readonly">
      <p class="field-hint">已分配权限项：{{ assignedText }}</p>
    </div>
    <div class="tab-actions">
      <button type="button" class="secondary-button" :disabled="submitting" @click="emit('cancel')">
        取消
      </button>
      <button
        v-if="canAssign"
        type="button"
        class="primary-button"
        :disabled="!menuAvailable || submitting"
        :aria-busy="submitting ? 'true' : undefined"
        @click="emit('save')"
      >
        {{ submitting ? '保存中…' : '保存权限项' }}
      </button>
    </div>
  </section>
</template>
