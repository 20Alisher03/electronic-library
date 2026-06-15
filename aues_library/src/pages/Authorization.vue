<script setup>
import { reactive, computed, ref, onMounted } from 'vue'
import { UserOutlined, LockOutlined, MailOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import { useRouter, useRoute } from 'vue-router'
import api from '../shared/api'
import { useLanguageStore } from '@/shared/lib/language'

const router = useRouter()
const route = useRoute()
const languageStore = useLanguageStore()

// ─── режимы ───────────────────────────────────────────────
const isLogin = ref(true)
const isForgotPassword = ref(false)
const isResettingPassword = ref(false)
const resetToken = ref('')

const $t = computed(() => (key) => languageStore.translations[key] || key)

// ─── форма ────────────────────────────────────────────────
const formState = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  first_name: '',
  last_name: '',
  middle_name: '',
  phone: '',
  email: '',
  birth_date: null
})

// ─── ВАЛИДАЦИЯ И МАСКА НОМЕРА ТЕЛЕФОНА ────────────────────

// Функция, которая форматирует ввод пользователя «на лету»
const handlePhoneInput = (event) => {
  let input = event.target.value.replace(/\D/g, '') // Удаляем все нецифровые символы

  // Если пользователь стирает всё, очищаем поле
  if (!input) {
    formState.phone = ''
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

  formState.phone = formatted
}

// Регулярное выражение для валидации полной заполненности маски
const phoneRegex = /^\+7\s\(\d{3}\)\s\d{3}-\d{2}-\d{2}$/

const isPhoneValid = computed(() => {
  return phoneRegex.test(formState.phone)
})

// ─── автологин ────────────────────────────────────────────
const autoLogin = (userData, role) => {
  localStorage.setItem('isAuthenticated', 'true')
  localStorage.setItem('userId', userData.id)
  localStorage.setItem('username', userData.username)
  localStorage.setItem('email', userData.email)
  localStorage.setItem('userData', JSON.stringify(userData))
  localStorage.setItem('role', role || 'USER')
  router.push(role === 'ADMIN' ? '/admin' : '/')
}

// ─── onMounted: проверяем query-параметры ─────────────────
onMounted(async () => {
  // токен сброса пароля из письма — показываем форму нового пароля
  const token = route.query.token
  if (token) {
    resetToken.value = token
    isLogin.value = false
    isForgotPassword.value = false
    isResettingPassword.value = true
    return
  }

  // подтверждение email — автологин через userId
  if (route.query.verified === 'true' && route.query.userId) {
    try {
      const response = await api.get(`/profile/${route.query.userId}`)
      const userData = response.data
      message.success('Email подтверждён! Выполняем вход...')
      setTimeout(() => autoLogin(userData, userData.role), 1000)
    } catch {
      message.success('Email подтверждён! Войдите в аккаунт.')
    }
    return
  }

  // подтверждение email без userId (fallback)
  if (route.query.verified === 'true') {
    message.success('Email подтверждён! Теперь вы можете войти.')
  }

  if (route.query.error === 'invalid_token') {
    message.error('Ссылка недействительна или устарела.')
  }
})

// ─── вспомогательные ──────────────────────────────────────
const toggleMode = () => {
  isLogin.value = !isLogin.value
  isForgotPassword.value = false
  isResettingPassword.value = false
  Object.keys(formState).forEach((key) => {
    formState[key] = key === 'birth_date' ? null : ''
  })
}

const showForgotPassword = () => {
  isForgotPassword.value = true
  isLogin.value = false
  isResettingPassword.value = false
  Object.keys(formState).forEach((key) => {
    formState[key] = key === 'birth_date' ? null : ''
  })
}

const backToLogin = () => {
  isLogin.value = true
  isForgotPassword.value = false
  isResettingPassword.value = false
  router.replace({ path: '/authorization' })
  Object.keys(formState).forEach((key) => {
    formState[key] = key === 'birth_date' ? null : ''
  })
}

// ─── сабмит формы ─────────────────────────────────────────
const onFinish = async () => {
  try {
    // 1. Режим «Забыл пароль» — отправляем email
    if (isForgotPassword.value) {
      await api.post('/forgot-password', { email: formState.email })
      message.success('Письмо со ссылкой для сброса пароля отправлено!')
      backToLogin()
      return
    }

    // 2. Режим «Сброс пароля» — устанавливаем новый пароль и сразу логиним
    if (isResettingPassword.value) {
      if (formState.password !== formState.confirmPassword) {
        message.error('Пароли не совпадают!')
        return
      }
      const response = await api.post('/reset-password', {
        token: resetToken.value,
        newPassword: formState.password
      })
      message.success('Пароль изменён! Выполняем вход...')
      setTimeout(() => autoLogin(response.data, response.data.role), 1000)
      return
    }

    // 3. Регистрация
    if (!isLogin.value) {
      // Дополнительная строгая проверка телефона перед отправкой запроса регистрации
      if (!isPhoneValid.value) {
        message.error('Пожалуйста, введите корректный номер телефона в формате +7 (7XX) XXX-XX-XX')
        return
      }

      const regPayload = {
        username: formState.username,
        password: formState.password,
        email: formState.email,
        firstName: formState.first_name,
        lastName: formState.last_name,
        middleName: formState.middle_name,
        phone: formState.phone,
        birthDate: formState.birth_date ? formState.birth_date.format('YYYY-MM-DD') : null
      }
      await api.post('/register', regPayload)
      message.success('Регистрация успешна! Проверьте почту для подтверждения аккаунта.')
      toggleMode()
      return
    }

    // 4. Логин
    const response = await api.post('/login', {
      username: formState.username,
      password: formState.password
    })

    if (response.status === 200) {
      const userId = response.data.user_id || response.data.user?.id || response.data.id
      const userData = response.data.user_data || {
        username: formState.username,
        email: formState.email
      }
      const role = response.data.role || 'USER'

      if (!userId) throw new Error($t.value('authorization.error_no_user_id'))

      localStorage.setItem('isAuthenticated', 'true')
      localStorage.setItem('userId', userId)
      localStorage.setItem('username', userData.username)
      localStorage.setItem('email', userData.email)
      localStorage.setItem('userData', JSON.stringify(userData))
      localStorage.setItem('role', role)

      message.success($t.value('authorization.login_success'))
      router.push(role === 'ADMIN' ? '/admin' : '/')
    }
  } catch (error) {
    const errorMessage = error.response?.data?.error || $t.value('authorization.error_default')
    message.error(errorMessage)
    console.error($t.value('authorization.error_auth'), error)
  }
}

const onFinishFailed = () => {
  message.error($t.value('authorization.error_form_validation'))
}

// ─── disabled ─────────────────────────────────────────────
const disabled = computed(() => {
  if (isForgotPassword.value) return !formState.email
  if (isResettingPassword.value) return !(formState.password && formState.confirmPassword)
  if (isLogin.value) return !(formState.username && formState.password)

  // Для режима регистрации проверяем заполненность всех полей + валидность маски телефона
  return (
    Object.keys(formState).some(
      (key) => !formState[key] && key !== 'birth_date' && key !== 'confirmPassword'
    ) ||
    !formState.birth_date ||
    !isPhoneValid.value
  )
})

// ─── заголовок кнопки ─────────────────────────────────────
const buttonLabel = computed(() => {
  if (isForgotPassword.value) return 'Отправить ссылку'
  if (isResettingPassword.value) return 'Сохранить пароль'
  return isLogin.value
    ? $t.value('authorization.login_button')
    : $t.value('authorization.register_button')
})

// ─── заголовок карточки ───────────────────────────────────
const cardTitle = computed(() => {
  if (isForgotPassword.value) return 'Восстановление пароля'
  if (isResettingPassword.value) return 'Новый пароль'
  return isLogin.value
    ? $t.value('authorization.login_title')
    : $t.value('authorization.register_title')
})
</script>

<template>
  <div class="login-container">
    <div
      class="login-card"
      :class="{ 'is-login': isLogin && !isForgotPassword && !isResettingPassword }"
    >
      <a-form
        :model="formState"
        name="normal_login"
        class="login-form"
        layout="vertical"
        @finish="onFinish"
        @finishFailed="onFinishFailed"
      >
        <div class="login-title-container">
          <h1 class="login-title">{{ cardTitle }}</h1>
        </div>

        <template v-if="isForgotPassword">
          <a-form-item
            label="Email"
            name="email"
            :rules="[
              { required: true, message: 'Введите email' },
              { type: 'email', message: 'Некорректный email' }
            ]"
          >
            <a-input v-model:value="formState.email" size="large">
              <template #prefix>
                <mail-outlined class="site-form-item-icon" />
              </template>
            </a-input>
          </a-form-item>
        </template>

        <template v-else-if="isResettingPassword">
          <a-form-item
            label="Новый пароль"
            name="password"
            :rules="[{ required: true, message: 'Введите новый пароль' }]"
          >
            <a-input-password v-model:value="formState.password" size="large">
              <template #prefix>
                <lock-outlined class="site-form-item-icon" />
              </template>
            </a-input-password>
          </a-form-item>
          <a-form-item
            label="Подтвердите пароль"
            name="confirmPassword"
            :rules="[{ required: true, message: 'Подтвердите новый пароль' }]"
          >
            <a-input-password v-model:value="formState.confirmPassword" size="large">
              <template #prefix>
                <lock-outlined class="site-form-item-icon" />
              </template>
            </a-input-password>
          </a-form-item>
        </template>

        <template v-else>
          <a-form-item
            :label="$t('authorization.username_label')"
            name="username"
            :rules="[{ required: true, message: $t('authorization.username_required') }]"
          >
            <a-input v-model:value="formState.username" size="large">
              <template #prefix>
                <user-outlined class="site-form-item-icon" />
              </template>
            </a-input>
          </a-form-item>

          <template v-if="!isLogin">
            <a-form-item
              :label="$t('authorization.first_name_label')"
              name="first_name"
              :rules="[{ required: true, message: $t('authorization.first_name_required') }]"
            >
              <a-input v-model:value="formState.first_name" size="large" />
            </a-form-item>

            <a-form-item
              :label="$t('authorization.last_name_label')"
              name="last_name"
              :rules="[{ required: true, message: $t('authorization.last_name_required') }]"
            >
              <a-input v-model:value="formState.last_name" size="large" />
            </a-form-item>

            <a-form-item
              :label="$t('authorization.middle_name_label')"
              name="middle_name"
              :rules="[{ required: true, message: $t('authorization.middle_name_required') }]"
            >
              <a-input v-model:value="formState.middle_name" size="large" />
            </a-form-item>

            <a-form-item
              :label="$t('authorization.phone_label')"
              name="phone"
              :rules="[
                { required: true, message: $t('authorization.phone_required') },
                {
                  pattern: phoneRegex,
                  message: 'Неверный формат телефона. Требуется: +7 (7XX) XXX-XX-XX'
                }
              ]"
            >
              <a-input
                v-model:value="formState.phone"
                @input="handlePhoneInput"
                placeholder="+7 (7XX) XXX-XX-XX"
                maxlength="18"
                size="large"
              />
            </a-form-item>

            <a-form-item
              :label="$t('authorization.email_label')"
              name="email"
              :rules="[
                { required: true, message: $t('authorization.email_required') },
                { type: 'email', message: $t('authorization.email_invalid') }
              ]"
            >
              <a-input v-model:value="formState.email" size="large" />
            </a-form-item>

            <a-form-item
              :label="$t('authorization.birth_date_label')"
              name="birth_date"
              :rules="[{ required: true, message: $t('authorization.birth_date_required') }]"
            >
              <a-date-picker
                v-model:value="formState.birth_date"
                format="YYYY-MM-DD"
                size="large"
                style="width: 100%"
              />
            </a-form-item>
          </template>

          <a-form-item
            :label="$t('authorization.password_label')"
            name="password"
            :rules="[{ required: true, message: $t('authorization.password_required') }]"
          >
            <a-input-password v-model:value="formState.password" size="large">
              <template #prefix>
                <lock-outlined class="site-form-item-icon" />
              </template>
            </a-input-password>
          </a-form-item>

          <div v-if="isLogin" class="forgot-password-link">
            <a @click="showForgotPassword">{{ $t('authorization.login_block.forgot_password') }}</a>
          </div>
        </template>

        <a-form-item class="mt-2">
          <a-button
            :disabled="disabled"
            type="primary"
            html-type="submit"
            class="login-form-button"
            size="large"
          >
            {{ buttonLabel }}
          </a-button>

          <div class="mt-4 text-center">
            <template v-if="isForgotPassword || isResettingPassword">
              <a @click="backToLogin" class="toggle-link">← Вернуться ко входу</a>
            </template>
            <template v-else>
              <a @click="toggleMode" class="toggle-link">
                {{ isLogin ? $t('authorization.to_register') : $t('authorization.to_login') }}
              </a>
            </template>
          </div>
        </a-form-item>
      </a-form>
    </div>
  </div>
</template>

<style lang="scss" scoped>
$gradient-from: #6e8efb;
$gradient-to: #a777e3;

.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  overflow: hidden;
  background: linear-gradient(135deg, $gradient-from, $gradient-to);
  padding: 20px;
  box-sizing: border-box;
}

.login-card {
  background: #ffffff;
  border-radius: 24px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15);
  width: 100%;
  max-width: 500px;
  padding: 40px;
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  transition: max-width 0.3s ease;

  &::-webkit-scrollbar {
    width: 6px;
  }
  &::-webkit-scrollbar-thumb {
    background: #cbd5e1;
    border-radius: 6px;
  }
}

.login-card.is-login {
  max-width: 400px;
}

.login-title-container {
  margin-bottom: 30px;
  text-align: center;
}

.login-title {
  font-weight: 800;
  color: #1e293b;
  font-size: 28px;
  margin: 0;
}

.forgot-password-link {
  text-align: right;
  margin-top: -12px;
  margin-bottom: 16px;

  a {
    font-size: 13px;
    color: $gradient-from;
    cursor: pointer;
    transition: color 0.3s;
    &:hover {
      color: $gradient-to;
    }
  }
}

.login-form-button {
  width: 100%;
  background: linear-gradient(135deg, $gradient-from, $gradient-to);
  border: none;
  font-weight: 600;
  border-radius: 12px;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(110, 142, 251, 0.3);

  &:hover:not(:disabled) {
    background: linear-gradient(135deg, $gradient-to, $gradient-from);
    transform: translateY(-2px);
    box-shadow: 0 6px 20px rgba(110, 142, 251, 0.4);
  }

  &:disabled {
    opacity: 0.7;
  }
}

.toggle-link {
  color: $gradient-from;
  font-weight: 500;
  text-decoration: none;
  transition: color 0.3s;
  cursor: pointer;

  &:hover {
    color: $gradient-to;
    text-decoration: underline;
  }
}

@media (max-width: 480px) {
  .login-container {
    padding: 15px;
  }
  .login-card {
    padding: 30px 20px;
    border-radius: 20px;
  }
  .login-title {
    font-size: 24px;
  }
}
</style>
