<script setup lang="ts">
import type { NavItem } from '@/layout/navigation';

defineOptions({ name: 'SidebarNav' });

const props = defineProps<{
  items: NavItem[];
  currentPath: string;
  isLoading: boolean;
}>();

function isActive(routePath: string | null): boolean {
  return routePath !== null && routePath === props.currentPath;
}
</script>

<template>
  <nav class="nav" aria-label="主导航">
    <p v-if="props.isLoading" class="nav-placeholder" role="status">正在加载菜单…</p>
    <p v-else-if="props.items.length === 0" class="nav-placeholder">暂无可访问菜单</p>
    <ul v-else class="nav-list">
      <li v-for="item in props.items" :key="item.key" class="nav-group">
        <template v-if="item.children.length > 0">
          <span class="nav-group-label">{{ item.label }}</span>
          <ul class="nav-sublist">
            <li v-for="child in item.children" :key="child.key">
              <RouterLink
                v-if="child.routePath"
                :to="child.routePath"
                class="nav-link"
                :class="{ 'nav-link--active': isActive(child.routePath) }"
                :aria-current="isActive(child.routePath) ? 'page' : undefined"
              >
                {{ child.label }}
              </RouterLink>
              <span v-else class="nav-label">{{ child.label }}</span>
            </li>
          </ul>
        </template>
        <RouterLink
          v-else-if="item.routePath"
          :to="item.routePath"
          class="nav-link nav-link--top"
          :class="{ 'nav-link--active': isActive(item.routePath) }"
          :aria-current="isActive(item.routePath) ? 'page' : undefined"
        >
          {{ item.label }}
        </RouterLink>
        <span v-else class="nav-group-label">{{ item.label }}</span>
      </li>
    </ul>
  </nav>
</template>

<style scoped lang="scss" src="./styles/SidebarNav.scss"></style>
