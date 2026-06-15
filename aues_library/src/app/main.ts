import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { autoAnimatePlugin } from '@formkit/auto-animate/vue'
import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css'

// Стили теперь лежат в shared активах
import '@/assets/main.css'

// Импортируем App и роутер (они в этой же папке)
import App from './App.vue'
import router from './router'

// Импортируем логику языка из shared/lib (через index.ts)
import { useLanguageStore } from '@/shared/lib'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(Antd)
app.use(autoAnimatePlugin)

const languageStore = useLanguageStore()
const savedLanguage = localStorage.getItem('language') || 'ru'

// Инициализация стора перед запуском интерфейса
languageStore
  .setLanguage(savedLanguage)
  .then(() => {
    console.log('App initialized with language:', languageStore.currentLanguage)
    app.mount('#app')
  })
  .catch((err) => {
    console.error('Failed to load language, mounting anyway:', err)
    app.mount('#app')
  })
