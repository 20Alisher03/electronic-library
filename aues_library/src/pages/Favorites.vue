<script setup>
import { ref, onMounted, computed } from 'vue'
import api from '../shared/api'
import { useLanguageStore } from '@/shared/lib/language'
import { LeftCircleOutlined, RightCircleOutlined } from '@ant-design/icons-vue'

const favorites = ref([])
const loading = ref(true)
const languageStore = useLanguageStore()

const getCleanUserId = () => {
  const rawId = localStorage.getItem('userId')
  return rawId ? rawId.split(':')[0] : null
}
const userId = ref(getCleanUserId())

const $t = computed(() => (key) => languageStore.translations[key] || key)

const slidesToShow = computed(() => {
  return favorites.value.length < 4 ? favorites.value.length : 4
})

onMounted(async () => {
  try {
    if (!userId.value) {
      console.error($t.value('favorites.error_not_authorized'))
      loading.value = false
      return
    }

    const { data } = await api.get(`/favorites/${userId.value}`)

    favorites.value = data.map((book) => {
      const img = book.image_url || book.imageUrl
      const finalImg = img?.startsWith('http') ? img : `http://localhost:9090${img || ''}`
      return {
        ...book,
        imageUrl: finalImg || '/library/default-book.jpg'
      }
    })
  } catch (err) {
    console.error('Ошибка загрузки избранного:', err)
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div
    class="favorites-wrapper bg-slate-50 h-[calc(100vh-100px)] overflow-hidden flex flex-col justify-center items-center"
  >
    <div class="w-full max-w-[1500px] px-12">
      <h2 class="text-4xl font-bold mb-10 text-gray-800 text-center">
        {{ $t('favorites.title') }}
      </h2>

      <div v-if="loading" class="text-center py-20 text-gray-500 text-xl font-medium">
        {{ $t('favorites.loading') || 'Загрузка...' }}
      </div>

      <div
        v-else-if="!userId"
        class="text-center py-20 text-red-500 text-xl font-medium bg-white rounded-2xl shadow-sm border border-red-100 mx-auto max-w-2xl"
      >
        {{ $t('favorites.error_not_authorized') || 'Пользователь не авторизован' }}
      </div>

      <div
        v-else-if="!favorites.length"
        class="text-center py-20 text-gray-400 text-xl font-medium bg-white rounded-2xl shadow-sm border border-gray-100 mx-auto max-w-2xl"
      >
        {{ $t('favorites.empty') || 'Список избранного пуст' }}
      </div>

      <div v-else class="carousel-wrapper relative px-6">
        <a-carousel
          arrows
          autoplay
          :slidesToShow="slidesToShow"
          :slidesToScroll="1"
          :dots="false"
          class="pb-4"
        >
          <template #prevArrow>
            <div class="custom-slick-arrow left-arrow">
              <left-circle-outlined />
            </div>
          </template>

          <template #nextArrow>
            <div class="custom-slick-arrow right-arrow">
              <right-circle-outlined />
            </div>
          </template>

          <div v-for="book in favorites" :key="book.id" class="px-4 outline-none">
            <div class="book-card group">
              <div class="image-container">
                <img
                  :src="book.imageUrl"
                  :alt="book.title"
                  class="book-image group-hover:scale-105 transition-transform duration-500"
                />
              </div>

              <div class="card-content">
                <h3 class="book-title truncate" :title="book.title">{{ book.title }}</h3>
                <p class="book-author truncate" :title="book.author">{{ book.author }}</p>

                <div class="rating mt-3">
                  <a-rate
                    :value="Number(book.ratings || 0)"
                    disabled
                    class="text-yellow-400 text-sm"
                  />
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
/* Центрирование карусели */
.carousel-wrapper {
  margin: 0 auto;
}

:deep(.slick-slide) {
  height: auto;
}

:deep(.slick-track) {
  display: flex !important;
  align-items: stretch;
}

/* Увеличенные стрелки */
:deep(.slick-arrow.custom-slick-arrow) {
  width: 50px;
  height: 50px;
  font-size: 50px;
  color: #94a3b8;
  border-radius: 50%;
  transition: all 0.3s ease;
  z-index: 10;
  display: flex !important;
  align-items: center;
  justify-content: center;
}

:deep(.slick-arrow.custom-slick-arrow:hover) {
  color: #3b82f6;
  transform: scale(1.15);
}

.left-arrow {
  left: -50px;
}

.right-arrow {
  right: -50px;
}

/* Увеличенные карточки */
.book-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  padding: 30px; /* Было 20px */
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
}

.book-card:hover {
  box-shadow:
    0 20px 25px -5px rgba(0, 0, 0, 0.1),
    0 10px 10px -5px rgba(0, 0, 0, 0.04);
  transform: translateY(-8px);
  border-color: #cbd5e1;
}

/* Огромная область для картинки */
.image-container {
  height: 340px; /* Было 220px */
  width: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 24px;
  overflow: hidden;
  border-radius: 12px;
}

.book-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  filter: drop-shadow(0 8px 12px rgba(0, 0, 0, 0.15));
}

.card-content {
  width: 100%;
  text-align: center;
  display: flex;
  flex-direction: column;
  flex: 1;
}

/* Увеличенные шрифты */
.book-title {
  font-size: 1.4rem; /* Было 1.1rem */
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 8px;
  line-height: 1.3;
}

.book-author {
  font-size: 1rem; /* Было 0.85rem */
  color: #64748b;
  margin-bottom: 0;
}
</style>
