import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue(), vueJsx()],
  resolve: {
    alias: {
      // Основной алиас для проекта
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
    // Добавляем расширения, чтобы Vite быстрее находил файлы при импорте без указания .ts/.vue
    extensions: ['.js', '.json', '.jsx', '.mjs', '.ts', '.tsx', '.vue']
  },
  server: {
    port: 5173,
    // Полезно добавить, если работаешь через Docker или подсеть
    host: true
  }
})
