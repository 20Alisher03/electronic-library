import { defineStore } from 'pinia'
import api from '@/shared/api' // Теперь обращаемся к Axios по FSD-пути

interface LanguageState {
  currentLanguage: string
  translations: Record<string, string> // Типизируем как объект ключ-значение
}

export const useLanguageStore = defineStore('language', {
  state: (): LanguageState => ({
    currentLanguage: localStorage.getItem('language') || 'ru',
    translations: {}
  }),
  actions: {
    async setLanguage(lang: string) {
      this.currentLanguage = lang
      localStorage.setItem('language', lang)
      try {
        // Указываем, что ожидаем в ответ Record<string, string>
        const response = await api.get<Record<string, string>>('/translations', {
          headers: {
            'Accept-Language': lang
          }
        })

        this.translations = response.data
        console.log('Updated translations:', this.translations) // Для отладки
      } catch (error) {
        console.error('Error fetching translations:', error)
      }
    }
  }
})
