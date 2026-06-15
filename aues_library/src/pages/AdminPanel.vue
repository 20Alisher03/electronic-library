<script setup>
import { ref, onMounted, computed, watch, h } from 'vue'
import api from '../shared/api'
import { message, Modal, Input } from 'ant-design-vue'

import {
  BookOutlined,
  SearchOutlined,
  UploadOutlined,
  DeleteOutlined,
  CommentOutlined,
  DashboardOutlined,
  TeamOutlined,
  ReadOutlined,
  EditOutlined
} from '@ant-design/icons-vue'

import { useLanguageStore } from '@/shared/lib/language'

const selectedKeys = ref(['dashboard'])

// ================= BOOKS =================

const books = ref([])
const searchQuery = ref('')
const currentReviews = ref([])

const addBookModalVisible = ref(false)
const isEditMode = ref(false)
const editingBookId = ref(null)

const reviewsModalVisible = ref(false)
const currentBookId = ref(null)

const fileList = ref([])
const pdfFileList = ref([])

const newBook = ref({
  title: '',
  author: '',
  genre: '',
  language: 'Русский',
  targetAudience: '',
  bookType: '',
  year: ''
})

// ================= SELECT OPTIONS =================

// ✅ ИСПРАВЛЕНО: полный список жанров (10 штук)
const genres = [
  { value: 'Программирование', label: 'filters.genre.programming' },
  { value: 'Математика', label: 'filters.genre.math' },
  { value: 'Физика', label: 'filters.genre.physics' },
  { value: 'Химия', label: 'filters.genre.chemistry' },
  { value: 'Биология и Экология', label: 'filters.genre.biology' },
  { value: 'Инженерия', label: 'filters.genre.engineering' },
  { value: 'Энергетика', label: 'filters.genre.energy' },
  { value: 'История', label: 'filters.genre.history' },
  { value: 'Экономика и Менеджмент', label: 'filters.genre.economics' }
]

const bookTypes = [
  { value: 'Учебник', label: 'filters.type.textbook' },
  { value: 'Справочник', label: 'filters.type.reference' },
  { value: 'Сборник задач', label: 'filters.type.problems' },
  { value: 'Научпоп', label: 'filters.type.popular' }
]

const targetAudiences = [
  { value: 'Школьники', label: 'filters.audience.school' },
  { value: 'Студенты', label: 'filters.audience.students' },
  { value: 'Преподаватели', label: 'filters.audience.teachers' },
  { value: 'Специалисты', label: 'filters.audience.specialists' }
]

const languages = [
  { value: 'Русский', label: 'filters.language.ru' },
  { value: 'Английский', label: 'filters.language.en' }
]

// ================= USERS + DASHBOARD =================

const users = ref([])
const logs = ref([])
const dashboardStats = ref({
  totalBooks: 0,
  totalUsers: 0,
  totalGenres: 0
})

const languageStore = useLanguageStore()
const $t = computed(() => (key) => languageStore.translations[key] || key)

// ================= SEARCH =================

const filteredBooks = computed(() => {
  if (!searchQuery.value) return books.value
  const query = searchQuery.value.toLowerCase()
  return books.value.filter(
    (book) =>
      book.title?.toLowerCase().includes(query) || book.author?.toLowerCase().includes(query)
  )
})

// ================= DASHBOARD STATS =================

const stats = computed(() => [
  {
    title: languageStore.translations['admin.stats.total_books'] || 'Всего книг',
    value: dashboardStats.value.totalBooks,
    icon: ReadOutlined,
    color: '#1890ff'
  },
  {
    title: languageStore.translations['admin.stats.genres'] || 'Жанров',
    value: dashboardStats.value.totalGenres,
    icon: DashboardOutlined,
    color: '#52c41a'
  },
  {
    title: languageStore.translations['admin.stats.users'] || 'Пользователей',
    value: dashboardStats.value.totalUsers,
    icon: TeamOutlined,
    color: '#722ed1'
  }
])

// ================= TABLES =================

const bookColumns = computed(() => [
  {
    title: languageStore.translations['admin.books.col_book'] || 'Книга',
    key: 'book_info'
  },
  {
    title: languageStore.translations['admin.form_genre'] || 'Жанр',
    dataIndex: 'genre',
    key: 'genre'
  },
  {
    title: languageStore.translations['admin.form_lang'] || 'Язык',
    dataIndex: 'language',
    key: 'language'
  },
  {
    title: languageStore.translations['admin.form_year'] || 'Год',
    dataIndex: 'year',
    key: 'year',
    width: 100
  },
  {
    title: languageStore.translations['admin.modal.field.audience'] || 'Аудитория',
    dataIndex: 'targetAudience',
    key: 'targetAudience'
  },
  {
    title: languageStore.translations['admin.modal.field.type'] || 'Тип',
    dataIndex: 'bookType',
    key: 'bookType'
  },
  {
    title: languageStore.translations['admin.books.col_actions'] || 'Действия',
    key: 'actions',
    width: 260
  }
])

const userColumns = computed(() => [
  {
    title: 'ID',
    dataIndex: 'id',
    key: 'id',
    width: 80
  },
  {
    title: languageStore.translations['admin.users.col_email'] || 'Email / Логин',
    dataIndex: 'email',
    key: 'email'
  },
  {
    title: languageStore.translations['admin.users.col_role'] || 'Роль',
    dataIndex: 'role',
    key: 'role',
    width: 140
  },
  {
    title: languageStore.translations['admin.reviews.title'] || 'Отзывы',
    key: 'review_status',
    width: 180
  },
  {
    title: languageStore.translations['admin.books.col_actions'] || 'Действия',
    key: 'actions',
    width: 120
  }
])

// ================= FETCH DATA =================

const fetchBooks = async () => {
  try {
    const response = await api.get('/books')
    books.value = response.data
  } catch (error) {
    console.error(error)
    message.error(languageStore.translations['admin.error.books'] || 'Ошибка загрузки книг')
  }
}

const fetchDashboardData = async () => {
  try {
    const response = await api.get('/admin/stats')
    dashboardStats.value = {
      totalBooks: response.data.totalBooks || 0,
      totalUsers: response.data.totalUsers || 0,
      totalGenres: response.data.totalGenres || 0
    }
    logs.value = response.data.recentLogs || []
  } catch (error) {
    console.error(error)
    message.error(languageStore.translations['admin.error.stats'] || 'Ошибка загрузки статистики')
  }
}

const fetchUsers = async () => {
  try {
    const response = await api.get('/admin/users')
    users.value = response.data
  } catch (error) {
    console.error(error)
    message.error(
      languageStore.translations['admin.error.users'] || 'Ошибка загрузки пользователей'
    )
  }
}

// ================= WATCH MENU =================

watch(selectedKeys, (newVal) => {
  if (newVal[0] === 'dashboard') fetchDashboardData()
  if (newVal[0] === 'books') fetchBooks()
  if (newVal[0] === 'users') fetchUsers()
})

// ================= OPEN ADD MODAL =================
const openAddModal = () => {
  isEditMode.value = false
  editingBookId.value = null
  resetForm()
  addBookModalVisible.value = true
}

// ================= OPEN EDIT MODAL =================
const openEditModal = (book) => {
  isEditMode.value = true
  editingBookId.value = book.id
  newBook.value = {
    title: book.title || '',
    author: book.author || '',
    genre: book.genre || '',
    language: book.language || 'Русский',
    targetAudience: book.targetAudience || '',
    bookType: book.bookType || '',
    year: book.year !== null && book.year !== undefined ? String(book.year) : ''
  }
  fileList.value = []
  pdfFileList.value = []
  addBookModalVisible.value = true
}

// ================= HANDLER OK FOR MODAL =================
const handleModalOk = () => {
  if (isEditMode.value) {
    updateBook()
  } else {
    addBook()
  }
}

// ================= ADD BOOK =================

const addBook = async () => {
  if (
    !newBook.value.title ||
    !newBook.value.author ||
    !newBook.value.genre ||
    !newBook.value.bookType ||
    !newBook.value.targetAudience
  ) {
    return message.warning(
      languageStore.translations['admin.books.fill_required'] || 'Заполните обязательные поля'
    )
  }

  try {
    const formData = new FormData()
    formData.append('title', newBook.value.title)
    formData.append('author', newBook.value.author)
    formData.append('genre', newBook.value.genre)
    formData.append('language', newBook.value.language)
    formData.append('targetAudience', newBook.value.targetAudience)
    formData.append('bookType', newBook.value.bookType)
    formData.append('year', newBook.value.year)

    if (fileList.value.length > 0) {
      formData.append('image', fileList.value[0].originFileObj)
    }
    if (pdfFileList.value.length > 0) {
      formData.append('pdf', pdfFileList.value[0].originFileObj)
    }

    const response = await api.post('/books', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    books.value.unshift(response.data)
    message.success(
      languageStore.translations['admin.books.add_success'] || 'Книга успешно добавлена'
    )
    addBookModalVisible.value = false
    resetForm()
    fetchBooks()
  } catch (error) {
    console.error(error)
    message.error(
      languageStore.translations['admin.books.add_error'] || 'Ошибка при добавлении книги'
    )
  }
}

// ================= UPDATE BOOK =================

const updateBook = async () => {
  if (
    !newBook.value.title ||
    !newBook.value.author ||
    !newBook.value.genre ||
    !newBook.value.bookType ||
    !newBook.value.targetAudience
  ) {
    return message.warning(
      languageStore.translations['admin.books.fill_required'] || 'Заполните обязательные поля'
    )
  }

  try {
    const formData = new FormData()
    formData.append('title', newBook.value.title)
    formData.append('author', newBook.value.author)
    formData.append('genre', newBook.value.genre)
    formData.append('language', newBook.value.language)
    formData.append('targetAudience', newBook.value.targetAudience)
    formData.append('bookType', newBook.value.bookType)
    formData.append('year', newBook.value.year)

    if (fileList.value.length > 0) {
      formData.append('image', fileList.value[0].originFileObj)
    }
    if (pdfFileList.value.length > 0) {
      formData.append('pdf', pdfFileList.value[0].originFileObj)
    }

    const response = await api.put(`/books/${editingBookId.value}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    const index = books.value.findIndex((b) => b.id === editingBookId.value)
    if (index !== -1) {
      books.value[index] = response.data
    }

    message.success('Книга успешно обновлена')
    addBookModalVisible.value = false
    resetForm()
    fetchBooks()
  } catch (error) {
    console.error(error)
    message.error('Ошибка при обновлении книги')
  }
}

// ================= DELETE BOOK =================

const deleteBook = async (id) => {
  try {
    await api.delete(`/books/${id}`)
    books.value = books.value.filter((book) => book.id !== id)
    message.success(languageStore.translations['admin.books.delete_success'] || 'Книга удалена')
    if (selectedKeys.value[0] === 'dashboard') fetchDashboardData()
  } catch (error) {
    console.error(error)
    message.error(languageStore.translations['admin.books.delete_error'] || 'Ошибка удаления книги')
  }
}

// ================= RESET FORM =================

const resetForm = () => {
  newBook.value = {
    title: '',
    author: '',
    genre: '',
    language: 'Русский',
    targetAudience: '',
    bookType: '',
    year: ''
  }
  fileList.value = []
  pdfFileList.value = []
}

// ================= REVIEWS =================

const showReviews = async (bookId) => {
  currentBookId.value = bookId
  try {
    const { data } = await api.get(`/reviews/book/${bookId}`)
    currentReviews.value = data
    reviewsModalVisible.value = true
  } catch (error) {
    console.error(error)
    message.error(
      languageStore.translations['admin.reviews.load_error'] || 'Не удалось загрузить отзывы'
    )
  }
}

const deleteReview = async (reviewId) => {
  try {
    await api.delete(`/reviews/${reviewId}`)
    currentReviews.value = currentReviews.value.filter((review) => review.id !== reviewId)
    message.success(languageStore.translations['admin.reviews.delete_success'] || 'Отзыв удален')
  } catch (error) {
    console.error(error)
    message.error(
      languageStore.translations['admin.reviews.delete_error'] || 'Ошибка удаления отзыва'
    )
  }
}

// ================= USERS =================

const updateUserRole = async (userId, newRole) => {
  try {
    await api.patch(`/admin/users/${userId}/role`, { role: newRole })
    message.success(
      languageStore.translations['admin.users.role_success'] || 'Роль успешно обновлена'
    )
  } catch (error) {
    console.error(error)
    message.error(languageStore.translations['admin.users.role_error'] || 'Ошибка обновления роли')
    fetchUsers()
  }
}

const toggleUserReviewBan = async (user, checked) => {
  if (!checked) {
    let tempReason = ''
    Modal.confirm({
      title: 'Блокировка отзывов',
      content: () =>
        h('div', [
          h('p', 'Укажите причину блокировки для пользователя:'),
          h(Input, {
            placeholder: 'Нарушение правил, нецензурная лексика...',
            onChange: (e) => {
              tempReason = e.target.value
            }
          })
        ]),
      async onOk() {
        const finalReason = tempReason.trim() || 'Нарушение правил публикации отзывов'
        try {
          await api.post(`/admin/users/${user.id}/block-reviews`, { reason: finalReason })
          user.canLeaveReviews = false
          user.reviewBanReason = finalReason
          message.success('Пользователю заблокированы отзывы')
        } catch (error) {
          console.error(error)
          message.error('Не удалось заблокировать отзывы на сервере')
          user.canLeaveReviews = true
        }
      },
      onCancel() {
        user.canLeaveReviews = true
      }
    })
  } else {
    try {
      await api.post(`/admin/users/${user.id}/unblock-reviews`)
      user.canLeaveReviews = true
      user.reviewBanReason = null
      message.success('Доступ к отзывам восстановлен')
    } catch (error) {
      console.error(error)
      message.error('Не удалось снять блокировку отзывов')
      user.canLeaveReviews = false
    }
  }
}

const removeUser = async (userId) => {
  try {
    await api.delete(`/admin/users/${userId}`)
    users.value = users.value.filter((user) => user.id !== userId)
    message.success(
      languageStore.translations['admin.users.delete_success'] || 'Пользователь удален'
    )
    if (selectedKeys.value[0] === 'dashboard') fetchDashboardData()
  } catch (error) {
    console.error(error)
    message.error(
      languageStore.translations['admin.users.delete_error'] || 'Ошибка удаления пользователя'
    )
  }
}

// ================= INIT =================

onMounted(() => {
  fetchDashboardData()
})
</script>

<template>
  <div class="admin-wrapper">
    <a-layout class="main-layout">
      <a-layout-sider width="260" class="modern-sider">
        <div class="sider-logo">
          <div class="logo-dot"></div>
          <span> ADMIN <strong>CORE</strong> </span>
        </div>

        <a-menu v-model:selectedKeys="selectedKeys" mode="inline" class="custom-menu">
          <a-menu-item key="dashboard">
            <template #icon><DashboardOutlined /></template>
            {{ $t('admin.dashboard') }}
          </a-menu-item>
          <a-menu-item key="books">
            <template #icon><BookOutlined /></template>
            {{ $t('admin.manage_books') }}
          </a-menu-item>
          <a-menu-item key="users">
            <template #icon><TeamOutlined /></template>
            {{ $t('admin.users.title') }}
          </a-menu-item>
        </a-menu>
      </a-layout-sider>

      <a-layout-content class="main-content">
        <!-- DASHBOARD -->
        <div v-if="selectedKeys[0] === 'dashboard'">
          <div class="stats-row">
            <div v-for="item in stats" :key="item.title" class="stat-card">
              <div class="stat-icon" :style="{ background: item.color + '20', color: item.color }">
                <component :is="item.icon" />
              </div>
              <div class="stat-info">
                <span class="stat-label">{{ item.title }}</span>
                <span class="stat-value">{{ item.value }}</span>
              </div>
            </div>
          </div>

          <a-card
            :title="$t('admin.dashboard.logs_title')"
            :bordered="false"
            class="table-card mt-6"
          >
            <div v-if="logs.length === 0" class="text-gray-400 py-4">
              {{ $t('admin.dashboard.no_events') }}
            </div>
            <a-timeline v-else>
              <a-timeline-item v-for="log in logs" :key="log.id">
                <span class="text-gray-500 mr-2">{{
                  new Date(log.timestamp).toLocaleString()
                }}</span>
                <strong>{{ log.username }}</strong
                >: {{ log.action }}
              </a-timeline-item>
            </a-timeline>
          </a-card>
        </div>

        <!-- BOOKS -->
        <div v-else-if="selectedKeys[0] === 'books'">
          <a-card :bordered="false" class="table-card">
            <div class="table-header">
              <div class="header-left">
                <h2>{{ $t('admin.library_title') }}</h2>
                <a-input
                  v-model:value="searchQuery"
                  :placeholder="$t('admin.books.search_placeholder')"
                  style="width: 250px"
                >
                  <template #prefix><SearchOutlined /></template>
                </a-input>
              </div>
              <a-button type="primary" size="large" @click="openAddModal" class="gradient-btn">
                {{ $t('admin.add_book_btn') }}
              </a-button>
            </div>

            <a-table
              :columns="bookColumns"
              :data-source="filteredBooks"
              :pagination="{ pageSize: 7 }"
              class="modern-table"
              row-key="id"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'book_info'">
                  <div class="book-cell">
                    <img
                      v-if="record.imageUrl"
                      :src="`http://localhost:9090${record.imageUrl}`"
                      class="book-cover"
                    />
                    <div v-else class="book-avatar">{{ record.title ? record.title[0] : 'Б' }}</div>
                    <div class="book-details">
                      <div class="book-title">{{ record.title }}</div>
                      <div class="book-author">{{ record.author }}</div>
                    </div>
                  </div>
                </template>

                <template v-if="column.key === 'actions'">
                  <div class="action-btns">
                    <a-tooltip :title="$t('admin.books.action.edit_tooltip')">
                      <a-button type="primary" ghost @click="openEditModal(record)">
                        <EditOutlined />
                      </a-button>
                    </a-tooltip>
                    <a-tooltip :title="$t('admin.reviews.title')">
                      <a-button @click="showReviews(record.id)"><CommentOutlined /></a-button>
                    </a-tooltip>
                    <a-popconfirm
                      :title="$t('admin.books.delete_confirm')"
                      @confirm="deleteBook(record.id)"
                    >
                      <a-button danger><DeleteOutlined /></a-button>
                    </a-popconfirm>
                  </div>
                </template>
              </template>
            </a-table>
          </a-card>
        </div>

        <!-- USERS -->
        <div v-else-if="selectedKeys[0] === 'users'">
          <a-card :bordered="false" class="table-card">
            <div class="table-header">
              <h2>{{ $t('admin.users.title') }}</h2>
            </div>

            <a-table
              :columns="userColumns"
              :data-source="users"
              :pagination="{ pageSize: 10 }"
              class="modern-table"
              row-key="id"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'role'">
                  <a-select
                    v-model:value="record.role"
                    style="width: 120px"
                    @change="(newVal) => updateUserRole(record.id, newVal)"
                  >
                    <a-select-option value="USER">User</a-select-option>
                    <a-select-option value="ADMIN">Admin</a-select-option>
                  </a-select>
                </template>

                <template v-if="column.key === 'review_status'">
                  <div style="display: flex; align-items: center; gap: 8px">
                    <a-switch
                      v-model:checked="record.canLeaveReviews"
                      :checked-children="$t('admin.users.status.active')"
                      :un-checked-children="$t('admin.users.status.ban')"
                      @change="(checked) => toggleUserReviewBan(record, checked)"
                    />
                    <a-tooltip
                      v-if="record.canLeaveReviews === false && record.reviewBanReason"
                      :title="`${$t('admin.users.status.reason')}: ${record.reviewBanReason}`"
                    >
                      <span class="review-reason-badge">{{ $t('admin.users.status.reason') }}</span>
                    </a-tooltip>
                  </div>
                </template>

                <template v-if="column.key === 'actions'">
                  <a-popconfirm
                    :title="$t('admin.users.delete_confirm')"
                    @confirm="removeUser(record.id)"
                  >
                    <a-button danger type="text"><DeleteOutlined /></a-button>
                  </a-popconfirm>
                </template>
              </template>
            </a-table>
          </a-card>
        </div>
      </a-layout-content>
    </a-layout>

    <!-- ADD / EDIT BOOK MODAL -->
    <a-modal
      v-model:visible="addBookModalVisible"
      :title="isEditMode ? $t('admin.modal.edit_title') : $t('admin.modal.add_title')"
      width="1000px"
      @ok="handleModalOk"
      :okText="isEditMode ? $t('admin.modal.btn.save_changes') : $t('admin.modal.btn.create')"
      :cancelText="$t('admin.modal.btn.cancel')"
    >
      <div class="book-modal-layout">
        <div class="book-left">
          <a-form layout="vertical">
            <a-form-item :label="$t('admin.modal.field.title')">
              <a-input
                v-model:value="newBook.title"
                size="large"
                :placeholder="$t('admin.modal.field.title')"
              />
            </a-form-item>

            <a-form-item :label="$t('admin.modal.field.author')">
              <a-input
                v-model:value="newBook.author"
                size="large"
                :placeholder="$t('admin.modal.field.author')"
              />
            </a-form-item>

            <div class="double-grid">
              <a-form-item :label="$t('admin.modal.field.genre')">
                <a-select
                  v-model:value="newBook.genre"
                  :placeholder="$t('admin.modal.field.genre')"
                >
                  <a-select-option v-for="genre in genres" :key="genre.value" :value="genre.value">
                    {{ $t(genre.label) }}
                  </a-select-option>
                </a-select>
              </a-form-item>

              <a-form-item :label="$t('admin.modal.field.year')">
                <a-input v-model:value="newBook.year" :placeholder="$t('admin.modal.field.year')" />
              </a-form-item>
            </div>

            <div class="double-grid">
              <a-form-item :label="$t('admin.modal.field.language')">
                <a-select
                  v-model:value="newBook.language"
                  :placeholder="$t('admin.modal.field.language')"
                >
                  <a-select-option
                    v-for="language in languages"
                    :key="language.value"
                    :value="language.value"
                  >
                    {{ $t(language.label) }}
                  </a-select-option>
                </a-select>
              </a-form-item>

              <a-form-item :label="$t('admin.modal.field.audience')">
                <a-select
                  v-model:value="newBook.targetAudience"
                  :placeholder="$t('admin.modal.field.audience')"
                >
                  <a-select-option
                    v-for="audience in targetAudiences"
                    :key="audience.value"
                    :value="audience.value"
                  >
                    {{ $t(audience.label) }}
                  </a-select-option>
                </a-select>
              </a-form-item>
            </div>

            <a-form-item :label="$t('admin.modal.field.type')">
              <a-select
                v-model:value="newBook.bookType"
                :placeholder="$t('admin.modal.field.type')"
              >
                <a-select-option v-for="type in bookTypes" :key="type.value" :value="type.value">
                  {{ $t(type.label) }}
                </a-select-option>
              </a-select>
            </a-form-item>
          </a-form>
        </div>

        <div class="book-right">
          <div class="upload-block">
            <h3>{{ $t('admin.modal.field.cover') }}</h3>
            <a-upload-dragger
              v-model:file-list="fileList"
              :max-count="1"
              :before-upload="() => false"
              accept="image/*"
            >
              <p class="ant-upload-drag-icon"><UploadOutlined /></p>
              <p class="ant-upload-text">{{ $t('admin.modal.upload_img') }}</p>
            </a-upload-dragger>
          </div>

          <div class="upload-block mt-4">
            <h3>{{ $t('admin.modal.field.pdf') }}</h3>
            <a-upload-dragger
              v-model:file-list="pdfFileList"
              :max-count="1"
              :before-upload="() => false"
              accept=".pdf"
            >
              <p class="ant-upload-drag-icon"><UploadOutlined /></p>
              <p class="ant-upload-text">{{ $t('admin.modal.upload_pdf') }}</p>
            </a-upload-dragger>
          </div>
        </div>
      </div>
    </a-modal>

    <!-- REVIEWS MODAL -->
    <a-modal
      v-model:visible="reviewsModalVisible"
      :title="$t('admin.reviews.title')"
      width="600px"
      :footer="null"
    >
      <div v-if="currentReviews.length === 0" class="py-10 text-center text-gray-400">
        {{ $t('admin.reviews.empty') }}
      </div>

      <div v-else class="reviews-manage-list">
        <div v-for="review in currentReviews" :key="review.id" class="rev-admin-item">
          <div class="rev-info">
            <div class="flex justify-between">
              <strong>{{
                review.username ||
                review.user?.username ||
                review.user?.email ||
                review.userEmail ||
                $t('admin.reviews.default_user')
              }}</strong>
              <span class="text-yellow-500"
                >{{ $t('home.comments_block.rating') }} ★ {{ review.rating }}</span
              >
            </div>
            <p class="mt-1 text-gray-600">
              <strong>{{ $t('home.comments_block.comment') }}</strong> {{ review.comment }}
            </p>
          </div>
          <a-popconfirm
            :title="$t('admin.reviews.delete_confirm')"
            @confirm="deleteReview(review.id)"
          >
            <a-button type="text" danger><DeleteOutlined /></a-button>
          </a-popconfirm>
        </div>
      </div>
    </a-modal>
  </div>
</template>

<style lang="scss" scoped>
.reviews-manage-list {
  max-height: 400px;
  overflow-y: auto;
  .rev-admin-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px;
    border-bottom: 1px solid #f0f0f0;
    &:hover {
      background: #fafafa;
    }
    .rev-info {
      flex: 1;
      margin-right: 15px;
    }
  }
}

.admin-wrapper {
  min-height: 100vh;
  background: #f4f7fe;
}

.main-layout {
  background: transparent;
}

.modern-sider {
  background: #fff;
  border-right: 1px solid #eef2f6;
  height: 100vh;
  position: sticky;
  top: 0;
  .sider-logo {
    padding: 30px;
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 1.2rem;
    letter-spacing: 1px;
    .logo-dot {
      width: 10px;
      height: 10px;
      background: #1890ff;
      border-radius: 50%;
    }
  }
}

.custom-menu {
  border-right: none;
  .ant-menu-item {
    margin: 8px 16px;
    border-radius: 10px;
    width: calc(100% - 32px);
    &.ant-menu-item-selected {
      background: #e6f7ff;
      color: #1890ff;
    }
  }
}

.main-content {
  padding: 40px;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 24px;
  margin-bottom: 32px;
}

.stat-card {
  background: #fff;
  padding: 24px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  gap: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
  .stat-icon {
    width: 56px;
    height: 56px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 24px;
  }
  .stat-label {
    display: block;
    color: #8c8c8c;
    font-size: 0.9rem;
  }
  .stat-value {
    display: block;
    font-size: 1.5rem;
    font-weight: 700;
    color: #262626;
  }
}

.table-card {
  border-radius: 20px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.05);
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  h2 {
    margin: 0;
    font-weight: 800;
  }
  .header-left {
    display: flex;
    align-items: center;
    gap: 20px;
  }
}

.book-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.book-cover {
  width: 55px;
  height: 75px;
  object-fit: cover;
  border-radius: 10px;
}

.book-avatar {
  width: 55px;
  height: 75px;
  background: #f0f2f5;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  color: #1890ff;
}

.book-title {
  font-weight: 600;
  color: #262626;
}

.book-author {
  font-size: 0.85rem;
  color: #8c8c8c;
}

.action-btns {
  display: flex;
  gap: 10px;
}

.gradient-btn {
  background: linear-gradient(135deg, #1890ff 0%, #0050b3 100%);
  border: none;
  height: 45px;
  border-radius: 10px;
  color: white;
  &:hover {
    opacity: 0.9;
    transform: translateY(-1px);
  }
}

.book-modal-layout {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 30px;
}

.double-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.book-right {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.upload-block {
  display: flex;
  flex-direction: column;
  h3 {
    margin-bottom: 8px;
    font-size: 14px;
    font-weight: 700;
    color: #262626;
  }
  :deep(.ant-upload-drag) {
    border-radius: 16px;
    background: #fafafa;
    min-height: 160px;
    border: 1px dashed #d9d9d9;
    .ant-upload-drag-container {
      display: flex !important;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 16px;
    }
    &:hover {
      border-color: #1890ff;
    }
  }
}

.review-reason-badge {
  font-size: 12px;
  color: #ff4d4f;
  cursor: pointer;
  text-decoration: underline dashed;
  margin-left: 4px;
}

.mt-6 {
  margin-top: 0;
}
.mt-4 {
  margin-top: 16px;
}
.mr-2 {
  margin-right: 8px;
}
.ml-2 {
  margin-left: 8px;
}
</style>
