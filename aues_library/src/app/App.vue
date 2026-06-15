<script setup lang="ts">
import { ref, provide, computed } from 'vue'
import { useRoute } from 'vue-router' // Импортируем для проверки пути
import { Header } from '@/widgets/header'
import { Filters } from '@/widgets/filters'
import AIChatBot from '@/widgets/AIChatBot.vue' // Наш новый ИИ бот

const route = useRoute()
const showFilters = ref(false)
const filters = ref({
  sortBy: 'title',
  searchQuery: '',
  searchField: 'title',
  selectedGenres: [],
  selectedLanguages: [],
  selectedAudiences: [], // ✅ правильное имя
  selectedTypes: [], // ✅ добавлено
  selectedRating: null
})

// Скрываем бота на странице входа
const isAuthPage = computed(() => route.path === '/authorization')

const toggleFilters = () => {
  showFilters.value = !showFilters.value
}

const updateFilters = (newFilters: any) => {
  filters.value = { ...filters.value, ...newFilters }
}

provide('filters', filters)
provide('showFilters', showFilters)
provide('toggleFilters', toggleFilters)
provide('updateFilters', updateFilters)
</script>

<template>
  <div class="relative">
    <div class="bg-white w-4/5 m-auto rounded-xl shadow-xl mt-14">
      <Header v-if="!isAuthPage" />

      <div class="p-10">
        <router-view></router-view>
      </div>
    </div>

    <Filters
      v-if="showFilters"
      :initial-filters="filters"
      @close="showFilters = false"
      @apply-filters="updateFilters"
    />

    <AIChatBot v-if="!isAuthPage" />
  </div>
</template>
