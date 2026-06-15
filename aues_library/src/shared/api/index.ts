import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  headers: {
    'Content-Type': 'application/json'
  }
})

// Добавляем перехватчик запросов для автоматической подстановки токена
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      // Добавляем заголовок авторизации, если токен существует в localStorage
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// Добавляем перехватчик ответов для обработки ошибок авторизации
api.interceptors.response.use(
  (response) => response,
  (error) => {
    // Если сервер вернул 401 (Не авторизован)
    if (error.response?.status === 401) {
      // Проверяем, не находимся ли мы уже на странице авторизации, чтобы избежать цикла
      if (!window.location.pathname.includes('/authorization')) {
        localStorage.removeItem('isAuthenticated')
        localStorage.removeItem('token')
        localStorage.removeItem('userId') // Очищаем и ID пользователя при разлогине
        window.location.href = '/authorization'
      }
    }
    return Promise.reject(error)
  }
)

export default api