<script setup>
import { ref, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import api from '../shared/api'
import { useRouter } from 'vue-router'
import { useLanguageStore } from '@/shared/lib/language'
import {
  UserOutlined,
  MailOutlined,
  PhoneOutlined,
  CalendarOutlined,
  CameraOutlined
} from '@ant-design/icons-vue'

const router = useRouter()
const fileInput = ref(null) // Ссылка на скрытый input для выбора файла

const profileData = ref({
  id: null,
  username: '',
  firstName: '',
  lastName: '',
  middleName: '',
  birthDate: '',
  phone: '',
  email: '',
  avatarUrl: null // Поле для хранения пути к аватарке
})

const loading = ref(true)
const updating = ref(false)

const languageStore = useLanguageStore()
const $t = computed(() => (key) => languageStore.translations[key] || key)

// Вычисляемый путь к аватарке (учитываем базовый URL бэкенда)
const avatarSource = computed(() => {
  if (profileData.value.avatarUrl) {
    // Если путь начинается с /uploads, добавляем адрес сервера
    return `http://localhost:9090${profileData.value.avatarUrl}`
  }
  return null
})

// --- ВАЛИДАЦИЯ И МАСКА НОМЕРА ТЕЛЕФОНА ---

// Функция, которая форматирует ввод пользователя «на лету»
const handlePhoneInput = (event) => {
  let input = event.target.value.replace(/\D/g, '') // Удаляем все нецифровые символы

  // Если пользователь стирает всё, очищаем поле
  if (!input) {
    profileData.value.phone = ''
    return
  }

  // Если первая цифра 7 или 8, отсекаем её для унификации формата
  if (input[0] === '7' || input[0] === '8') {
    input = input.substring(1)
  }

  // Ограничиваем длину номера (10 цифр без учета +7)
  input = input.substring(0, 10)

  // Форматируем строку по маске +7 (XXX) XXX-XX-XX
  let formatted = '+7'
  if (input.length > 0) {
    formatted += ' (' + input.substring(0, 3)
  }
  if (input.length >= 4) {
    formatted += ') ' + input.substring(3, 6)
  }
  if (input.length >= 7) {
    formatted += '-' + input.substring(6, 8)
  }
  if (input.length >= 9) {
    formatted += '-' + input.substring(8, 10)
  }

  profileData.value.phone = formatted
}

// Регулярное выражение для проверки полной заполненности маски на бэкенд/отправку
// Проверяет точное соответствие формату: +7 (XXX) XXX-XX-XX
const isPhoneValid = computed(() => {
  const phoneRegex = /^\+7\s\(\d{3}\)\s\d{3}-\d{2}-\d{2}$/
  return phoneRegex.test(profileData.value.phone)
})

const loadUserProfile = async () => {
  try {
    const userId = localStorage.getItem('userId')
    if (!userId) {
      message.error($t.value('profile.error_not_authorized'))
      router.push('/login')
      return
    }

    const numericUserId = parseInt(userId, 10)
    const savedUserData = localStorage.getItem('userData')
    if (savedUserData) profileData.value = JSON.parse(savedUserData)

    loading.value = true
    const response = await api.get(`/profile/${numericUserId}`)

    profileData.value = {
      id: response.data.id,
      username: response.data.username || '',
      firstName: response.data.firstName || '',
      lastName: response.data.lastName || '',
      middleName: response.data.middleName || '',
      birthDate: response.data.birthDate || '',
      phone: response.data.phone || '',
      email: response.data.email || '',
      avatarUrl: response.data.avatarUrl || null
    }
    localStorage.setItem('userData', JSON.stringify(profileData.value))
  } catch (error) {
    message.error($t.value('profile.error_loading'))
  } finally {
    loading.value = false
  }
}

const updateProfile = async () => {
  // Проверяем валидность телефона перед отправкой запроса на бэкенд
  if (!isPhoneValid.value) {
    message.error(
      $t.value('profile.error_invalid_phone') ||
        'Пожалуйста, введите корректный номер телефона в формате +7 (7XX) XXX-XX-XX'
    )
    return
  }

  try {
    const userId = localStorage.getItem('userId')
    const numericUserId = parseInt(userId, 10)
    updating.value = true
    await api.put(`/profile/${numericUserId}`, { ...profileData.value })
    message.success($t.value('profile.update_success'))
    localStorage.setItem('userData', JSON.stringify(profileData.value))
  } catch (error) {
    message.error($t.value('profile.error_updating'))
  } finally {
    updating.value = false
  }
}

// Метод для открытия окна выбора файла
const triggerFileUpload = () => {
  fileInput.value.click()
}

// Метод загрузки файла на server
const handleAvatarUpload = async (event) => {
  const file = event.target.files[0]
  if (!file) return

  const formData = new FormData()
  formData.append('file', file)

  try {
    const userId = localStorage.getItem('userId')
    const response = await api.post(`/profile/${userId}/avatar`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    // Обновляем URL аватара в состоянии
    profileData.value.avatarUrl = response.data.avatarUrl

    // Обновляем локальное хранилище, чтобы аватар сохранялся при перезагрузке
    localStorage.setItem('userData', JSON.stringify(profileData.value))

    message.success($t.value('profile.avatar_success') || 'Аватар успешно обновлен')
  } catch (error) {
    console.error(error)
    message.error(error.response?.data?.error || 'Ошибка при загрузке аватара')
  }
}

// Получаем инициалы для аватара
const initials = computed(() => {
  const first = profileData.value.firstName?.[0] || ''
  const last = profileData.value.lastName?.[0] || ''
  return (first + last).toUpperCase() || '?'
})

onMounted(loadUserProfile)
</script>

<template>
  <div class="profile-page">
    <div class="profile-card shadow-2xl">
      <aside class="profile-sidebar">
        <div class="avatar-container">
          <div class="avatar-wrapper" @click="triggerFileUpload">
            <input
              type="file"
              ref="fileInput"
              @change="handleAvatarUpload"
              accept="image/*"
              style="display: none"
            />

            <img v-if="avatarSource" :src="avatarSource" alt="Avatar" class="avatar-image" />
            <div v-else class="avatar-circle">
              {{ initials }}
            </div>

            <div class="avatar-hover-overlay">
              <camera-outlined />
            </div>
          </div>

          <h2 class="username-display">@{{ profileData.username || 'user' }}</h2>
          <p class="status-badge">{{ $t('profile.active_member') || 'Пользователь' }}</p>
        </div>
        <nav class="sidebar-nav">
          <div class="nav-item active"><user-outlined /> {{ $t('profile.personal_data') }}</div>
        </nav>
      </aside>

      <main class="profile-content">
        <header class="content-header">
          <h1>{{ $t('profile.title') }}</h1>
          <p>{{ $t('profile.subtitle') || 'Управляйте своими данными и настройками' }}</p>
        </header>

        <div v-if="loading" class="loader-wrapper">
          <div class="spinner"></div>
          <span>{{ $t('profile.loading') }}</span>
        </div>

        <form v-else @submit.prevent="updateProfile" class="profile-form">
          <div class="form-section">
            <h3 class="section-title">{{ $t('profile.general_info') || 'Основная информация' }}</h3>
            <div class="input-grid">
              <div class="input-group">
                <label>{{ $t('profile.last_name') }}</label>
                <input
                  v-model="profileData.lastName"
                  type="text"
                  :placeholder="$t('profile.last_name_placeholder')"
                />
              </div>
              <div class="input-group">
                <label>{{ $t('profile.first_name') }}</label>
                <input
                  v-model="profileData.firstName"
                  type="text"
                  :placeholder="$t('profile.first_name_placeholder')"
                />
              </div>
              <div class="input-group">
                <label>{{ $t('profile.middle_name') }}</label>
                <input
                  v-model="profileData.middleName"
                  type="text"
                  :placeholder="$t('profile.middle_name_placeholder')"
                />
              </div>
              <div class="input-group">
                <label>{{ $t('profile.birth_date') }}</label>
                <div class="with-icon">
                  <calendar-outlined class="icon" />
                  <input v-model="profileData.birthDate" type="date" />
                </div>
              </div>
            </div>
          </div>

          <div class="form-section">
            <h3 class="section-title">{{ $t('profile.contacts') || 'Контакты' }}</h3>
            <div class="input-grid">
              <div class="input-group">
                <label>{{ $t('profile.phone') }}</label>
                <div class="with-icon">
                  <phone-outlined class="icon" />
                  <input
                    v-model="profileData.phone"
                    @input="handlePhoneInput"
                    type="text"
                    placeholder="+7 (7XX) XXX-XX-XX"
                    maxlength="18"
                  />
                </div>
              </div>
              <div class="input-group">
                <label>{{ $t('profile.email') }}</label>
                <div class="with-icon">
                  <mail-outlined class="icon" />
                  <input v-model="profileData.email" type="email" placeholder="example@mail.com" />
                </div>
              </div>
            </div>
          </div>

          <footer class="form-footer">
            <button type="submit" :disabled="updating" class="save-btn">
              <span v-if="updating" class="small-spinner"></span>
              {{ updating ? $t('profile.saving') : $t('profile.save_changes') }}
            </button>
          </footer>
        </form>
      </main>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.profile-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}

.profile-card {
  width: 100%;
  max-width: 1100px;
  background: white;
  border-radius: 30px;
  display: flex;
  overflow: hidden;
  min-height: 700px;

  @media (max-width: 992px) {
    flex-direction: column;
  }
}

// Sidebar
.profile-sidebar {
  width: 320px;
  background: #1e293b;
  color: white;
  padding: 60px 40px;
  display: flex;
  flex-direction: column;
  align-items: center;

  @media (max-width: 992px) {
    width: 100%;
    padding: 40px;
  }
}

.avatar-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 30px;
}

.avatar-wrapper {
  position: relative;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  cursor: pointer;
  overflow: hidden;
  margin-bottom: 20px;
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.2);
  transition: transform 0.3s ease;

  &:hover {
    transform: scale(1.02);

    .avatar-hover-overlay {
      opacity: 1;
    }
  }
}

.avatar-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-circle {
  width: 100%;
  height: 100%;
  background: linear-gradient(45deg, #3b82f6, #2563eb);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2.5rem;
  font-weight: bold;
  color: white;
}

.avatar-hover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 1.5rem;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.username-display {
  font-size: 1.5rem;
  font-weight: 600;
  margin-bottom: 8px;
}

.status-badge {
  background: rgba(255, 255, 255, 0.1);
  padding: 4px 16px;
  border-radius: 20px;
  font-size: 0.8rem;
  color: #94a3b8;
}

.sidebar-nav {
  width: 100%;
  margin-top: 50px;

  .nav-item {
    padding: 12px 20px;
    border-radius: 12px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 12px;
    transition: 0.3s;

    &.active {
      background: #3b82f6;
      color: white;
    }
  }
}

// Content
.profile-content {
  flex: 1;
  padding: 60px;
  background: #ffffff;

  @media (max-width: 640px) {
    padding: 30px;
  }
}

.content-header {
  margin-bottom: 40px;
  h1 {
    font-size: 2.2rem;
    font-weight: 800;
    color: #0f172a;
    margin-bottom: 8px;
  }
  p {
    color: #64748b;
  }
}

.section-title {
  font-size: 1.1rem;
  font-weight: 700;
  color: #334155;
  margin-bottom: 20px;
  padding-bottom: 8px;
  border-bottom: 2px solid #f1f5f9;
}

.input-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 25px;
  margin-bottom: 40px;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 8px;

  label {
    font-size: 0.85rem;
    font-weight: 600;
    color: #64748b;
    text-transform: uppercase;
    letter-spacing: 0.5px;
  }

  input {
    width: 100%;
    padding: 12px 16px;
    border: 2px solid #e2e8f0;
    border-radius: 12px;
    font-size: 1rem;
    transition: all 0.3s;

    &:focus {
      outline: none;
      border-color: #3b82f6;
      box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.1);
    }
  }
}

.with-icon {
  position: relative;
  .icon {
    position: absolute;
    left: 14px;
    top: 50%;
    transform: translateY(-50%);
    color: #94a3b8;
  }
  input {
    padding-left: 42px;
  }
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.save-btn {
  background: #3b82f6;
  color: white;
  padding: 14px 40px;
  border-radius: 14px;
  font-weight: 700;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  gap: 10px;

  &:hover:not(:disabled) {
    background: #2563eb;
    transform: translateY(-2px);
    box-shadow: 0 10px 20px rgba(37, 99, 235, 0.2);
  }

  &:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }
}

.loader-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  padding: 50px;
  color: #64748b;
}

.spinner {
  width: 40px;
  height: 40px;
  border: 4px solid #f3f3f3;
  border-top: 4px solid #3b82f6;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

.small-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top: 2px solid white;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% {
    transform: rotate(0deg);
  }
  100% {
    transform: rotate(360deg);
  }
}
</style>
