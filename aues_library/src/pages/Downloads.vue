<script setup>
import { ref, onMounted, computed } from 'vue'
import api from '../shared/api'
import { useLanguageStore } from '@/shared/lib/language'
import {
  LeftCircleOutlined,
  RightCircleOutlined,
  BookOutlined,
  DownloadOutlined,
  DeleteOutlined
} from '@ant-design/icons-vue'

const downloads = ref([])
const currentPdfUrl = ref(null)
const isLoading = ref(true)
const isRemoving = ref(false)
const notification = ref(null)

const languageStore = useLanguageStore()
const $t = computed(() => (key) => languageStore.translations[key] || key)

const getCleanUserId = () => {
  const rawId = localStorage.getItem('userId')
  if (!rawId) return null

  // Извлекаем только цифры из начала строки (на случай, если там "2:1" или "2:user")
  const match = rawId.match(/^\d+/)
  return match ? match[0] : null
}

const slidesToShow = computed(() => {
  return downloads.value.length < 3 ? downloads.value.length : 3
})

const loadDownloadedBooks = async () => {
  try {
    isLoading.value = true
    const userId = getCleanUserId()
    if (!userId) return

    const { data } = await api.get('/downloads', { params: { userId } })

    downloads.value = data.map((item) => {
      const book = item.book || item
      return {
        ...book,
        downloadDate: item.downloadDate || new Date().toISOString(),
        pdfUrl: book.pdfUrl ? `http://localhost:9090${book.pdfUrl}` : null,
        imageUrl: book.imageUrl
          ? `http://localhost:9090${book.imageUrl}`
          : '/library/default-book.jpg'
      }
    })
  } catch (err) {
    console.error('Error loading downloads:', err)
  } finally {
    isLoading.value = false
  }
}

// Находим твою функцию openBook и меняем её на эту:
const openBook = (book) => {
  if (book.pdfUrl) {
    // window.open открывает ссылку в новой вкладке браузера
    // '_blank' говорит браузеру, что это должна быть именно новая вкладка
    window.open(book.pdfUrl, '_blank')
  } else {
    showNotification('error', $t.value('downloads.pdf_not_found'))
  }
}

const downloadPDF = async (book) => {
  try {
    if (!book.pdfUrl) throw new Error($t.value('downloads.pdf_not_found'))
    showNotification('success', 'Загрузка файла...')

    const response = await fetch(book.pdfUrl)
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)

    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `${book.title}.pdf`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)

    showNotification('success', 'Сохранено!')
  } catch (err) {
    showNotification('error', 'Ошибка скачивания')
  }
}

const removeBook = async (bookId) => {
  if (!window.confirm('Удалить эту книгу из ваших загрузок?')) return

  try {
    const userId = getCleanUserId()
    isRemoving.value = true
    await api.delete(`/downloads/user/${userId}/book/${bookId}`)
    downloads.value = downloads.value.filter((book) => book.id !== bookId)
    showNotification('success', 'Удалено')
  } catch (err) {
    showNotification('error', 'Ошибка при удалении')
  } finally {
    isRemoving.value = false
  }
}

const showNotification = (type, message) => {
  notification.value = { type, message }
  setTimeout(() => {
    notification.value = null
  }, 3000)
}

onMounted(loadDownloadedBooks)
</script>

<template>
  <div
    class="downloads-wrapper bg-slate-50 h-[calc(100vh-100px)] overflow-hidden flex flex-col justify-center items-center"
  >
    <div v-if="notification" :class="['notification', notification.type]">
      {{ notification.message }}
    </div>

    <div class="w-full max-w-[1500px] px-12">
      <h2 class="text-4xl font-bold mb-10 text-gray-800 text-center">
        {{ $t('downloads.title') }}
      </h2>

      <div v-if="isLoading" class="text-center py-20 text-gray-500 text-xl font-medium">
        {{ $t('downloads.loading') }}
      </div>

      <div
        v-else-if="!downloads.length"
        class="text-center py-20 text-gray-400 text-xl font-medium bg-white rounded-2xl shadow-sm border border-gray-100 mx-auto max-w-2xl"
      >
        {{ $t('downloads.empty') }}
      </div>

      <div v-else class="carousel-wrapper relative px-6">
        <a-carousel arrows :slidesToShow="slidesToShow" :slidesToScroll="1" :dots="false">
          <template #prevArrow>
            <div class="custom-slick-arrow left-arrow"><left-circle-outlined /></div>
          </template>
          <template #nextArrow>
            <div class="custom-slick-arrow right-arrow"><right-circle-outlined /></div>
          </template>

          <div v-for="book in downloads" :key="book.id" class="px-4 outline-none">
            <div class="download-card group">
              <div class="image-container">
                <img :src="book.imageUrl" :alt="book.title" class="book-image" />
              </div>

              <div class="card-content">
                <h3 class="book-title truncate">{{ book.title }}</h3>
                <p class="book-author truncate">{{ book.author }}</p>

                <div class="action-buttons-grid">
                  <button @click="openBook(book)" class="btn-action open">
                    <book-outlined /> {{ $t('downloads.open') }}
                  </button>
                  <button @click="downloadPDF(book)" class="btn-action download">
                    <download-outlined /> PDF
                  </button>
                  <button
                    @click="removeBook(book.id)"
                    :disabled="isRemoving"
                    class="btn-action remove"
                  >
                    <delete-outlined />
                  </button>
                </div>
              </div>
            </div>
          </div>
        </a-carousel>
      </div>
    </div>
  </div>
</template>

<style scoped>
.notification {
  position: fixed;
  top: 100px;
  right: 20px;
  padding: 12px 24px;
  border-radius: 12px;
  color: white;
  z-index: 1000;
  font-weight: 600;
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
}
.notification.success {
  background-color: #10b981;
}
.notification.error {
  background-color: #ef4444;
}

/* Карусель и стрелки */
:deep(.slick-arrow.custom-slick-arrow) {
  width: 50px;
  height: 50px;
  font-size: 50px;
  color: #94a3b8;
  z-index: 10;
  display: flex !important;
  align-items: center;
  justify-content: center;
}
.left-arrow {
  left: -50px;
}
.right-arrow {
  right: -50px;
}

/* Карточка */
.download-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 24px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  transition: all 0.4s ease;
}
.download-card:hover {
  transform: translateY(-8px);
  shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1);
}

.image-container {
  height: 300px;
  width: 100%;
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
}
.book-image {
  max-height: 100%;
  object-fit: contain;
  filter: drop-shadow(0 8px 12px rgba(0, 0, 0, 0.1));
}

.book-title {
  font-size: 1.3rem;
  font-weight: 700;
  color: #1e293b;
  text-align: center;
}
.book-author {
  color: #64748b;
  text-align: center;
  margin-bottom: 20px;
}

/* Кнопки */
.action-buttons-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 50px;
  gap: 8px;
  width: 100%;
}

.btn-action {
  padding: 10px 5px;
  border-radius: 10px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: all 0.2s;
}

.open {
  background: #3b82f6;
  color: white;
}
.download {
  background: #10b981;
  color: white;
}
.remove {
  background: #fee2e2;
  color: #ef4444;
}

.btn-action:hover:not(:disabled) {
  opacity: 0.85;
  transform: scale(1.02);
}

/* PDF Viewer */
.pdf-viewer-container {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.9);
  z-index: 2000;
  display: flex;
  flex-direction: column;
}
.pdf-viewer-header {
  background: #1a1a1a;
  padding: 15px;
  display: flex;
  justify-content: flex-end;
}
.close-btn {
  color: white;
  background: #ef4444;
  padding: 8px 20px;
  border-radius: 8px;
  font-weight: bold;
}
.pdf-viewer {
  width: 100%;
  height: 100%;
  border: none;
}
</style>
