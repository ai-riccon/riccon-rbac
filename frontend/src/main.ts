import { createApp } from 'vue';
import { createPinia, setActivePinia } from 'pinia';

import App from '@/App.vue';
import { createAppRouter, installUnauthorizedHandler } from '@/router';
import 'element-plus/es/components/input/style/css';
import 'element-plus/es/components/button/style/css';
import '@/styles/global.scss';

const pinia = createPinia();
setActivePinia(pinia);
const router = createAppRouter();
installUnauthorizedHandler(router);

createApp(App).use(pinia).use(router).mount('#app');
