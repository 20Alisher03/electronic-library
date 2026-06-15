<script setup>
import { inject, watch, ref, onMounted, computed } from 'vue'
import { useLanguageStore } from '@/shared/lib/language'
import { message } from 'ant-design-vue'
import debounce from 'lodash.debounce'
import api from '@/shared/api'
import Filters from '@/widgets/filters/Filters.vue'

const languageStore = useLanguageStore()
const $t = computed(() => (key) => languageStore.translations[key] || key)

// --- СОСТОЯНИЕ ---
const books = ref([])
const loading = ref(true)
const error = ref(null)
const filters = inject('filters')

const getCleanUserId = () => {
  const rawId = localStorage.getItem('userId')
  return rawId ? rawId.split(':')[0] : null
}
const userId = ref(getCleanUserId())

const selectedRating = ref(0)
const comment = ref('')
const showReviewModal = ref(false)
const currentBook = ref(null)
const showComments = ref({})

// ================= МАППИНГ ФИЛЬТРОВ =================

const genreMap = {
  programming: 'Программирование',
  math: 'Математика',
  physics: 'Физика',
  chemistry: 'Химия',
  biology: 'Биология и Экология',
  engineering: 'Инженерия',
  energy: 'Энергетика',
  history: 'История',
  economics: 'Экономика и Менеджмент'
}

const audienceMap = {
  school: 'Школьники',
  students: 'Студенты',
  teachers: 'Преподаватели',
  specialists: 'Специалисты'
}

const typeMap = {
  textbook: 'Учебник',
  reference: 'Справочник',
  problems: 'Сборник задач',
  popular: 'Научпоп'
}

const languageMap = {
  ru: 'Русский',
  en: 'Английский'
}

// --- ЛОГИКА ---
const calculateAverageRating = (reviews) => {
  if (!reviews || reviews.length === 0) return 0
  const totalRating = reviews.reduce((sum, review) => sum + review.rating, 0)
  return Math.round(totalRating / reviews.length)
}

const fetchReviews = async (bookId) => {
  try {
    const { data } = await api.get(`/reviews/book/${bookId}`)
    return data || []
  } catch (err) {
    return []
  }
}

const fetchBooks = async () => {
  try {
    loading.value = true
    const params = { sort: filters.value.sortBy }

    if (filters.value.searchQuery) {
      params.search = filters.value.searchQuery
      params.field = filters.value.searchField || 'title'
    }

    // Жанры: переводим английские ключи в русские значения БД
    if (filters.value.selectedGenres?.length) {
      params.genres = filters.value.selectedGenres.map((g) => genreMap[g] || g).join(',')
    }

    // Языки: переводим ru/en в Русский/Английский как хранится в БД
    if (filters.value.selectedLanguages?.length) {
      params.languages = filters.value.selectedLanguages.map((l) => languageMap[l] || l).join(',')
    }

    // Аудитория: маппинг английских ключей в русские значения БД
    if (filters.value.selectedAudiences?.length) {
      params.audiences = filters.value.selectedAudiences.map((a) => audienceMap[a] || a).join(',')
    }

    // Типы книг: маппинг английских ключей в русские значения БД
    if (filters.value.selectedTypes?.length) {
      params.types = filters.value.selectedTypes.map((t) => typeMap[t] || t).join(',')
    }

    if (filters.value.selectedRating) {
      params.ratings = filters.value.selectedRating
    }

    const [booksResponse, favoritesResponse] = await Promise.all([
      api.get('/books', { params }),
      userId.value ? api.get(`/favorites/${userId.value}`) : Promise.resolve({ data: [] })
    ])

    books.value = await Promise.all(
      booksResponse.data.map(async (book) => {
        const isFavorite = favoritesResponse.data.some((fav) => fav.id === book.id)
        const reviews = await fetchReviews(book.id)
        return {
          ...book,
          isFavorite,
          imageUrl: book.imageUrl
            ? `http://localhost:9090${book.imageUrl}`
            : '/library/default-book.jpg',
          reviews,
          averageRating: calculateAverageRating(reviews)
        }
      })
    )
  } catch (err) {
    console.error(err)
    error.value = $t.value('home.books_load_error')
  } finally {
    loading.value = false
  }
}

const toggleComments = (bookId) => {
  showComments.value = { ...showComments.value, [bookId]: !showComments.value[bookId] }
}

const openReviewModal = (book) => {
  currentBook.value = book
  selectedRating.value = 0
  comment.value = ''
  showReviewModal.value = true
}

const submitReview = async () => {
  try {
    const cleanId = getCleanUserId()
    if (!cleanId || !currentBook.value) return

    await api.post('/reviews', {
      bookId: currentBook.value.id,
      userId: cleanId,
      rating: selectedRating.value,
      comment: comment.value
    })

    showReviewModal.value = false
    await fetchBooks()
    message.success($t.value('home.review_success') || 'Отзыв успешно добавлен')
  } catch (err) {
    console.error(err)
    if (err.response && err.response.data && err.response.data.message) {
      message.error(err.response.data.message)
    } else {
      message.error($t.value('home.review_error') || 'Не удалось отправить отзыв')
    }
  }
}

const downloadBook = async (book) => {
  try {
    const cleanId = getCleanUserId()
    if (!cleanId) return alert($t.value('favorites.error_not_authorized'))
    const confirmed = window.confirm(
      `${$t.value('home.confirm_download') || 'Добавить в скачанное?'} "${book.title}"`
    )
    if (confirmed) {
      await api.post('/downloads', { bookId: book.id, userId: cleanId })
      alert($t.value('downloads.add_success'))
    }
  } catch (err) {
    alert($t.value('downloads.add_error'))
  }
}

const addToFavorite = async (book) => {
  try {
    const cleanId = getCleanUserId()
    if (!cleanId) return
    if (!book.isFavorite) {
      await api.post(`/favorites/${cleanId}`, { bookId: book.id })
      book.isFavorite = true
    } else {
      await api.delete(`/favorites/${cleanId}/${book.id}`)
      book.isFavorite = false
    }
  } catch (err) {
    console.error(err)
  }
}

const onChangeSelect = (e) => {
  filters.value.sortBy = e.target.value
}
const onChangeSearchField = (e) => {
  filters.value.searchField = e.target.value
}
const onChangeSearchInput = debounce((e) => {
  filters.value.searchQuery = e.target.value
}, 300)

onMounted(fetchBooks)
watch(() => filters.value, fetchBooks, { deep: true })
</script>

<template>
  <div class="home">
    <div class="container">
      <div class="layout-wrapper">
        <aside class="sidebar">
          <Filters />
        </aside>

        <main class="main-content">
          <div class="flex justify-between items-center mb-8 header-controls">
            <h2 class="text-3xl font-bold text-gray-800">{{ $t('home.all_literature') }}</h2>
            <div class="flex gap-4 flex-wrap">
              <select
                @change="onChangeSelect"
                class="py-2 px-3 border rounded-md bg-white shadow-sm text-sm"
              >
                <option value="title">{{ $t('home.sort_by_title') }}</option>
                <option value="-year">{{ $t('home.sort_by_date_newest') }}</option>
                <option value="year">{{ $t('home.sort_by_date_oldest') }}</option>
              </select>
              <select
                @change="onChangeSearchField"
                class="py-2 px-3 border rounded-md bg-white shadow-sm text-sm"
              >
                <option value="title">{{ $t('home.sort_by_title') }}</option>
                <option value="author">{{ $t('home.search_by_author') }}</option>
              </select>
              <div class="relative">
                <img
                  class="absolute left-4 top-3 w-4 h-4 opacity-40"
                  src="/search.svg"
                  alt="search"
                />
                <input
                  @input="onChangeSearchInput"
                  class="border rounded-md py-2 pl-11 pr-4 focus:border-blue-300 bg-white shadow-sm text-sm"
                  type="text"
                  :placeholder="$t('home.search_placeholder')"
                />
              </div>
            </div>
          </div>

          <div v-if="loading" class="text-center py-20 text-gray-500 font-medium">
            {{ $t('home.loading_books') }}
          </div>
          <div v-else-if="books.length === 0" class="no-books">
            {{ $t('home.no_books_found') || 'Книги не найдены' }}
          </div>

          <div v-else class="grid">
            <div v-for="book in books" :key="book.id" class="book-card group">
              <img
                :src="book.isFavorite ? '/like-2.svg' : '/like-1.svg'"
                alt="like"
                class="like-icon"
                @click="addToFavorite(book)"
              />

              <div class="image-container">
                <img :src="book.imageUrl" :alt="book.title" class="book-image" />
              </div>

              <div class="card-content">
                <h3 class="book-title">{{ book.title }}</h3>
                <p class="book-author">{{ book.author }}</p>

                <div class="rating-box">
                  <a-rate
                    :value="book.averageRating"
                    disabled
                    class="text-yellow-400 text-[12px]"
                  />
                  <span class="text-gray-400 text-xs">({{ book.reviews?.length || 0 }})</span>
                </div>

                <div class="flex flex-col gap-2 mt-auto">
                  <button @click="downloadBook(book)" class="btn-primary">
                    {{ $t('home.download') }}
                  </button>
                  <button @click="openReviewModal(book)" class="btn-secondary">
                    {{ $t('home.leave_review') }}
                  </button>
                  <button @click="toggleComments(book.id)" class="toggle-comments-btn">
                    {{ showComments[book.id] ? $t('home.hide_comments') : $t('home.comments') }}
                  </button>
                </div>

                <div v-if="showComments[book.id]" class="comments-list custom-scrollbar">
                  <div v-for="review in book.reviews" :key="review.id" class="comment-item">
                    <div class="comment-author-name">
                      <span>{{
                        review.username ||
                        review.user?.username ||
                        review.user?.email ||
                        review.userEmail ||
                        'Пользователь системы'
                      }}</span>
                    </div>

                    <div class="comment-row">
                      <span class="label">{{ $t('home.comments_block.rating') }}</span>
                      <span class="value stars">
                        <span
                          v-for="i in 5"
                          :key="i"
                          :class="i <= review.rating ? 'text-yellow-400' : 'text-gray-200'"
                          >★</span
                        >
                        <span class="ml-1 text-gray-400">({{ review.rating }}/5)</span>
                      </span>
                    </div>

                    <div class="comment-row">
                      <span class="label">{{ $t('home.comments_block.comment') }}</span>
                      <div class="text-content">{{ review.comment }}</div>
                    </div>
                  </div>
                  <div v-if="!book.reviews?.length" class="empty-comments">
                    {{ $t('home.no_reviews') }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>

    <div v-if="showReviewModal" class="modal-overlay">
      <div class="modal-content">
        <h3 class="text-2xl font-bold mb-4">{{ currentBook?.title }}</h3>
        <div class="mb-5">
          <label class="block text-sm font-bold mb-2">{{ $t('home.rating_label') }}</label>
          <div class="bg-gray-50 p-2 rounded-lg text-center">
            <a-rate v-model:value="selectedRating" />
          </div>
        </div>
        <div class="mb-6">
          <label class="block text-sm font-bold mb-2">{{ $t('home.comment_label') }}</label>
          <textarea
            v-model="comment"
            class="review-textarea"
            rows="4"
            :placeholder="$t('home.comment_placeholder')"
          ></textarea>
        </div>
        <div class="flex justify-end gap-3">
          <button @click="showReviewModal = false" class="modal-btn-cancel">
            {{ $t('home.cancel') }}
          </button>
          <button @click="submitReview" class="modal-btn-submit">{{ $t('home.submit') }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.home {
  background-color: #f8fafc;
  min-height: 100vh;

  .container {
    max-width: 1600px;
    margin: 0 auto;
    padding: 2rem;
  }
  .layout-wrapper {
    display: flex;
    gap: 2rem;
    align-items: flex-start;
  }
  .sidebar {
    width: 300px;
    flex-shrink: 0;
    position: sticky;
    top: 2rem;
  }
  .main-content {
    flex: 1;
  }

  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
    gap: 2rem;
  }

  .no-books {
    text-align: center;
    padding: 5rem;
    background: white;
    border-radius: 20px;
    color: #94a3b8;
    border: 2px dashed #e2e8f0;
  }

  .book-card {
    position: relative;
    background: #fff;
    border-radius: 20px;
    border: 1px solid #eef2f6;
    padding: 24px;
    display: flex;
    flex-direction: column;
    height: 100%;
    transition: all 0.3s ease;
    &:hover {
      transform: translateY(-8px);
      box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.05);
    }
  }

  .image-container {
    height: 200px;
    margin-bottom: 20px;
    display: flex;
    justify-content: center;
    .book-image {
      max-height: 100%;
      object-fit: contain;
      filter: drop-shadow(0 10px 10px rgba(0, 0, 0, 0.1));
    }
  }

  .book-title {
    font-size: 1.1rem;
    font-weight: 800;
    color: #1e293b;
    margin-bottom: 4px;
    line-height: 1.2;
  }
  .book-author {
    color: #64748b;
    font-size: 0.9rem;
    margin-bottom: 12px;
  }

  .btn-primary {
    background: #2563eb;
    color: white;
    padding: 10px;
    border-radius: 12px;
    font-weight: 700;
    width: 100%;
    transition: 0.2s;
    &:hover {
      background: #1d4ed8;
    }
  }
  .btn-secondary {
    background: #f1f5f9;
    color: #475569;
    padding: 10px;
    border-radius: 12px;
    font-weight: 600;
    width: 100%;
    margin-top: 4px;
    &:hover {
      background: #e2e8f0;
    }
  }
  .toggle-comments-btn {
    margin-top: 10px;
    font-size: 0.75rem;
    font-weight: 700;
    color: #3b82f6;
    text-transform: uppercase;
    letter-spacing: 0.5px;
  }

  /* СТИЛИ КОММЕНТАРИЕВ */
  .comments-list {
    margin-top: 15px;
    max-height: 250px;
    overflow-y: auto;
    border-top: 1px solid #f1f5f9;
    padding-top: 12px;
  }

  .comment-item {
    background: #ffffff;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
    padding: 14px;
    margin-bottom: 10px;

    .comment-author-name {
      font-size: 0.8rem;
      font-weight: 600;
      color: #64748b;
      margin-bottom: 8px;
      padding-bottom: 6px;
      border-bottom: 1px dashed #e2e8f0;
    }

    .comment-row {
      margin-bottom: 8px;
      .label {
        font-weight: 800;
        color: #1e293b;
        font-size: 0.85rem;
        display: block;
        margin-bottom: 2px;
      }
      .value {
        font-size: 0.85rem;
        color: #475569;
      }
      .stars {
        font-size: 0.9rem;
      }
      .text-content {
        font-size: 0.85rem;
        color: #475569;
        line-height: 1.5;
        background: #f8fafc;
        padding: 8px 12px;
        border-radius: 8px;
        border: 1px solid #f1f5f9;
      }
    }
  }

  .empty-comments {
    text-align: center;
    padding: 10px;
    color: #94a3b8;
    font-size: 0.8rem;
  }

  /* МОДАЛЬНОЕ ОКНО */
  .modal-overlay {
    position: fixed;
    inset: 0;
    background: rgba(15, 23, 42, 0.6);
    backdrop-filter: blur(4px);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 1000;
  }
  .modal-content {
    background: white;
    padding: 32px;
    border-radius: 24px;
    width: 90%;
    max-width: 480px;
  }
  .review-textarea {
    width: 100%;
    border: 1px solid #e2e8f0;
    padding: 12px;
    border-radius: 12px;
    outline: none;
    &:focus {
      border-color: #3b82f6;
    }
  }
  .modal-btn-submit {
    background: #2563eb;
    color: white;
    padding: 12px 24px;
    border-radius: 12px;
    font-weight: 700;
  }
  .modal-btn-cancel {
    color: #64748b;
    font-weight: 600;
    padding: 12px;
  }

  .like-icon {
    position: absolute;
    top: 15px;
    left: 15px;
    width: 24px;
    cursor: pointer;
    z-index: 10;
  }
}

.custom-scrollbar::-webkit-scrollbar {
  width: 4px;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background: #e2e8f0;
  border-radius: 10px;
}
</style>
