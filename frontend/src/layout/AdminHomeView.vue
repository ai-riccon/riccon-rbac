<script setup lang="ts">
import { useAuthzStore } from '@/stores/authz';

defineOptions({ name: 'AdminHomeView' });

const authzStore = useAuthzStore();
</script>

<template>
  <section class="home-view" aria-live="polite">
    <h1 class="home-title">Riccon RBAC 管理端</h1>
    <p v-if="authzStore.loading || !authzStore.loaded" class="home-status" role="status">
      正在校验会话并加载权限…
    </p>
    <p v-else class="home-status" role="status">正在进入可用页面…</p>
  </section>
</template>

<style scoped lang="scss" src="./styles/AdminHomeView.scss"></style>
