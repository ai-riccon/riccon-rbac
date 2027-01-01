<script setup lang="ts">
import { computed, ref } from 'vue';

import ForbiddenLogoutDialog from '@/views/forbidden/ForbiddenLogoutDialog.vue';
import {
  FORBIDDEN_LOADING_TEXT,
  FORBIDDEN_NO_MENU_DESCRIPTION,
  FORBIDDEN_NO_TARGET_REASON,
  FORBIDDEN_TITLE,
  buildForbiddenDescription,
  resolveReturnTarget,
} from '@/views/forbidden/forbiddenFormat';

defineOptions({ name: 'ForbiddenPage' });

const props = withDefaults(
  defineProps<{
    loading?: boolean;
    missingPermission?: string | null;
    hasVisibleMenus?: boolean;
    lastAvailableRoute?: string | null;
    firstVisibleLeafRoute?: string | null;
  }>(),
  {
    loading: false,
    missingPermission: null,
    hasVisibleMenus: true,
    lastAvailableRoute: null,
    firstVisibleLeafRoute: null,
  },
);

const emit = defineEmits<{
  back: [target: string];
  logout: [];
  'change-password': [];
}>();

const isLogoutOpen = ref(false);
const logoutTriggerRef = ref<HTMLButtonElement | null>(null);

const description = computed(() => buildForbiddenDescription(props.missingPermission));
const returnTarget = computed(() =>
  props.hasVisibleMenus
    ? resolveReturnTarget(props.lastAvailableRoute, props.firstVisibleLeafRoute)
    : null,
);
const canReturn = computed(() => props.hasVisibleMenus && returnTarget.value !== null);

function handleBack(): void {
  if (returnTarget.value !== null) {
    emit('back', returnTarget.value);
  }
}

function openLogout(): void {
  isLogoutOpen.value = true;
}

function closeLogout(): void {
  isLogoutOpen.value = false;
}

function confirmLogout(): void {
  isLogoutOpen.value = false;
  emit('logout');
}
</script>

<template>
  <main v-if="props.loading" class="forbidden-page" aria-busy="true">
    <section class="result-card result-card--loading" role="status" aria-live="polite">
      <p class="loading-text">{{ FORBIDDEN_LOADING_TEXT }}</p>
    </section>
  </main>
  <main
    v-else
    class="forbidden-page"
    :class="{ 'forbidden-page--fullscreen': !props.hasVisibleMenus }"
  >
    <section
      class="result-card"
      :inert="isLogoutOpen ? true : undefined"
      :aria-hidden="isLogoutOpen ? 'true' : undefined"
      aria-labelledby="forbidden-title"
    >
      <h1 id="forbidden-title" class="page-title">{{ FORBIDDEN_TITLE }}</h1>
      <p v-if="!props.hasVisibleMenus" class="page-description">
        {{ FORBIDDEN_NO_MENU_DESCRIPTION }}
      </p>
      <p v-else class="page-description">{{ description }}</p>
      <div class="actions">
        <button
          type="button"
          class="primary-button"
          :disabled="!canReturn"
          :aria-disabled="!canReturn ? 'true' : undefined"
          :aria-describedby="!canReturn ? 'forbidden-return-reason' : undefined"
          @click="handleBack"
        >
          返回上一个可用页面
        </button>
        <button
          v-if="!props.hasVisibleMenus"
          type="button"
          class="link-button"
          @click="emit('change-password')"
        >
          修改密码
        </button>
        <button
          ref="logoutTriggerRef"
          type="button"
          class="danger-text-button"
          @click="openLogout"
        >
          退出登录
        </button>
      </div>
      <p v-if="!canReturn" id="forbidden-return-reason" class="disabled-reason">
        {{ FORBIDDEN_NO_TARGET_REASON }}
      </p>
    </section>
    <ForbiddenLogoutDialog
      v-if="isLogoutOpen"
      :return-focus-to="logoutTriggerRef"
      @confirm="confirmLogout"
      @cancel="closeLogout"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/ForbiddenPage.scss"></style>
