<template>
  <div class="language-switcher select-none">
    <span :class="{ active: currentLanguage === 'ru' }" @click="switchLanguage('ru')"> RU </span>
    <span class="separator">|</span>
    <span :class="{ active: currentLanguage === 'en' }" @click="switchLanguage('en')"> EN </span>
    <span class="separator">|</span>
    <span :class="{ active: currentLanguage === 'kz' }" @click="switchLanguage('kz')"> KZ </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLanguageStore } from '@/shared/lib/language'

const languageStore = useLanguageStore()

// Получаем текущий активный язык из Pinia-стора
const currentLanguage = computed(() => languageStore.currentLanguage)

// Метод смены языка с использованием 'kz'
const switchLanguage = (lang: string) => {
  if (currentLanguage.value !== lang) {
    languageStore.setLanguage(lang)
  }
}
</script>

<style scoped>
.language-switcher {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  color: #6b7280; /* Соответствует text-gray-500 */
  font-weight: bold;
}

.language-switcher span:not(.separator) {
  transition: color 0.2s ease;
}

.language-switcher span:not(.separator):hover {
  color: #000000;
}

.language-switcher span.active {
  color: #000000;
  font-weight: 800;
}

.separator {
  color: #e2e8f0; /* Соответствует border-slate-200 */
  cursor: default;
}
</style>
