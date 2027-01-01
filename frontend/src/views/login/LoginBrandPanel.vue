<script setup lang="ts">
defineOptions({ name: 'LoginBrandPanel' });
</script>

<template>
  <section class="brand-panel" aria-label="Riccon RBAC 品牌介绍">
    <p class="brand-eyebrow">RICCON RBAC</p>
    <p class="brand-title">权限底座管理端</p>
    <p class="brand-description">统一账号认证、角色权限与安全审计，支撑企业内网管理操作。</p>
  </section>
</template>

<style scoped lang="scss">
@use '@/styles/tokens' as tokens;

.brand-panel {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--ric-space-16);
  padding: var(--ric-space-64);
  background: var(--ric-color-nav-bg);
  color: var(--ric-color-nav-text);
}

.brand-eyebrow {
  margin: 0;
  color: var(--ric-color-nav-accent);
  font-size: var(--ric-font-size-12);
  font-weight: var(--ric-font-weight-semibold);
  letter-spacing: var(--ric-font-letter-spacing-tag);
}

.brand-title {
  margin: 0;
  color: var(--ric-color-on-primary);
  font-size: var(--ric-font-size-32);
  font-weight: var(--ric-font-weight-semibold);
  line-height: var(--ric-line-height-heading);
}

.brand-description {
  max-width: 420px;
  margin: 0;
  color: var(--ric-color-nav-text);
  font-size: var(--ric-font-size-16);
}

@media (max-width: tokens.$ric-breakpoint-desktop - 1px) {
  .brand-panel {
    padding: var(--ric-space-24);
  }
}

@media (max-width: tokens.$ric-breakpoint-tablet - 1px) {
  .brand-panel {
    padding: var(--ric-space-16);
  }
}
</style>
