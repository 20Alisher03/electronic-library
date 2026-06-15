<script setup>
import { computed, inject } from 'vue'
import { useLanguageStore } from '@/shared/lib/language'

// Получаем глобальные фильтры
const filters = inject('filters')

const languageStore = useLanguageStore()
const $t = computed(() => (key) => languageStore.translations[key] || key)

// СТАТИЧЕСКИЕ ДАННЫЕ (9 НАУЧНО-ИССЛЕДОВАТЕЛЬСКИХ ЖАНРОВ)
const genres = [
  { value: 'programming', label: 'filters.genre.programming' },
  { value: 'math', label: 'filters.genre.math' },
  { value: 'physics', label: 'filters.genre.physics' },
  { value: 'chemistry', label: 'filters.genre.chemistry' },
  { value: 'biology', label: 'filters.genre.biology' },
  { value: 'engineering', label: 'filters.genre.engineering' },
  { value: 'energy', label: 'filters.genre.energy' },
  { value: 'history', label: 'filters.genre.history' },
  { value: 'economics', label: 'filters.genre.economics' }
]

const audiences = [
  { value: 'school', label: 'filters.audience.school' },
  { value: 'students', label: 'filters.audience.students' },
  { value: 'teachers', label: 'filters.audience.teachers' },
  { value: 'specialists', label: 'filters.audience.specialists' }
]

const bookTypes = [
  { value: 'textbook', label: 'filters.type.textbook' },
  { value: 'reference', label: 'filters.type.reference' },
  { value: 'problems', label: 'filters.type.problems' },
  { value: 'popular', label: 'filters.type.popular' }
]

const ratingDescriptions = computed(() => [
  $t.value('filters.rating.poor'),
  $t.value('filters.rating.not_good'),
  $t.value('filters.rating.average'),
  $t.value('filters.rating.good'),
  $t.value('filters.rating.excellent')
])

// МЕТОДЫ ПЕРЕКЛЮЧЕНИЯ
const toggleFilter = (arrayName, val) => {
  if (!filters.value[arrayName]) {
    filters.value[arrayName] = []
  }

  const index = filters.value[arrayName].indexOf(val)
  if (index > -1) {
    filters.value[arrayName].splice(index, 1)
  } else {
    filters.value[arrayName].push(val)
  }
}

// Логика для Switch (языки)
const isLangActive = (lang) => filters.value.selectedLanguages?.includes(lang) || false

const handleLangSwitch = (checked, lang) => {
  if (checked) {
    if (!filters.value.selectedLanguages.includes(lang)) {
      filters.value.selectedLanguages.push(lang)
    }
  } else {
    const index = filters.value.selectedLanguages.indexOf(lang)
    if (index > -1) filters.value.selectedLanguages.splice(index, 1)
  }
}
</script>

<template>
  <div class="sidebar-filters">
    <div class="filters-header">
      <h2 class="text-xl font-bold">{{ $t('filters.title') }}</h2>
    </div>

    <div class="filters-content">
      <!-- ЖАНРЫ -->
      <div class="filter-section">
        <h3 class="section-title">{{ $t('filters.genres') }}</h3>
        <div class="flex gap-2 flex-wrap">
          <label v-for="item in genres" :key="item.value" class="filter-checkbox">
            <input
              type="checkbox"
              :checked="filters.selectedGenres?.includes(item.value)"
              @change="toggleFilter('selectedGenres', item.value)"
            />
            {{ $t(item.label) }}
          </label>
        </div>
      </div>

      <!-- ТИП ИЗДАНИЯ -->
      <div class="filter-section">
        <h3 class="section-title">{{ $t('filters.book_types') }}</h3>
        <div class="flex gap-2 flex-wrap">
          <label v-for="item in bookTypes" :key="item.value" class="filter-checkbox">
            <input
              type="checkbox"
              :checked="filters.selectedTypes?.includes(item.value)"
              @change="toggleFilter('selectedTypes', item.value)"
            />
            {{ $t(item.label) }}
          </label>
        </div>
      </div>

      <!-- АУДИТОРИЯ -->
      <div class="filter-section">
        <h3 class="section-title">{{ $t('filters.audiences') }}</h3>
        <div class="flex gap-2 flex-wrap">
          <label v-for="item in audiences" :key="item.value" class="filter-checkbox">
            <input
              type="checkbox"
              :checked="filters.selectedAudiences?.includes(item.value)"
              @change="toggleFilter('selectedAudiences', item.value)"
            />
            {{ $t(item.label) }}
          </label>
        </div>
      </div>

      <!-- ЯЗЫК ИЗДАНИЯ -->
      <div class="filter-section">
        <h3 class="section-title">{{ $t('filters.language') }}</h3>
        <div class="flex flex-col gap-3">
          <div class="flex items-center justify-between px-2">
            <span class="text-sm">{{ $t('filters.language.ru') }}</span>
            <a-switch
              :checked="isLangActive('ru')"
              @change="(val) => handleLangSwitch(val, 'ru')"
            />
          </div>
          <div class="flex items-center justify-between px-2">
            <span class="text-sm">{{ $t('filters.language.en') }}</span>
            <a-switch
              :checked="isLangActive('en')"
              @change="(val) => handleLangSwitch(val, 'en')"
            />
          </div>
        </div>
      </div>

      <!-- МИНИМАЛЬНЫЙ РЕЙТИНГ -->
      <div class="filter-section no-border">
        <h3 class="section-title">{{ $t('filters.min_rating') }}</h3>
        <div class="flex flex-col gap-2">
          <a-rate v-model:value="filters.selectedRating" :tooltips="ratingDescriptions" />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.sidebar-filters {
  width: 100%;
  background-color: white;
  border-radius: 12px;
  border: 1px solid #e5e7eb;
  padding: 1.5rem;
}
.filters-header {
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #e5e7eb;
}
.filter-section {
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #f3f4f6;
}
.no-border {
  border-bottom: none;
}
.section-title {
  font-size: 0.9rem;
  font-weight: 600;
  color: #374151;
  margin-bottom: 1rem;
}
.filter-checkbox {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.4rem 0.6rem;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  font-size: 0.85rem;
  transition: 0.2s;
}
.filter-checkbox:hover {
  border-color: #3b82f6;
  background-color: #f9fafb;
}
.filter-checkbox input {
  accent-color: #3b82f6;
}
</style>
