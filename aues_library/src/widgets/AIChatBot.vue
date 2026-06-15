<template>
  <div class="ai-bot-container">
    <button class="bot-toggle-btn" @click="isOpen = !isOpen">
      <span v-if="!isOpen">💬</span>
      <span v-else>✕</span>
    </button>

    <transition name="fade">
      <div v-if="isOpen" class="chat-window">
        <div class="chat-header">
          <h3>AI Помощник</h3>
          <p>На связи мгновенно (Cerebras)</p>
        </div>

        <div class="chat-body" ref="chatBox">
          <div v-for="(msg, i) in history" :key="i" :class="['msg-wrapper', msg.role]">
            <div class="msg-bubble">
              {{ msg.text }}
            </div>
          </div>
          <div v-if="loading" class="msg-wrapper bot">
            <div class="msg-bubble loading">...</div>
          </div>
        </div>

        <div class="chat-footer">
          <input
            v-model="userInput"
            @keyup.enter="sendMessage"
            placeholder="Найди мне детектив..."
          />
          <button @click="sendMessage" :disabled="loading">➤</button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import api from '@/shared/api'

const isOpen = ref(false)
const userInput = ref('')
const loading = ref(false)
const chatBox = ref(null)
const history = ref([
  { role: 'bot', text: 'Привет! Я помогу тебе выбрать книгу из нашей библиотеки. Что ищем?' }
])

const scrollToBottom = async () => {
  await nextTick()
  if (chatBox.value) {
    chatBox.value.scrollTop = chatBox.value.scrollHeight
  }
}

const sendMessage = async () => {
  if (!userInput.value.trim() || loading.value) return

  const message = userInput.value
  history.value.push({ role: 'user', text: message })
  userInput.value = ''
  loading.value = true
  await scrollToBottom()

  try {
    const { data } = await api.post('/ai/chat', { message })
    history.value.push({ role: 'bot', text: data.reply })
  } catch (e) {
    history.value.push({ role: 'bot', text: 'Произошла ошибка при поиске.' })
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}
</script>

<style lang="scss" scoped>
.ai-bot-container {
  position: fixed;
  bottom: 30px;
  right: 30px;
  z-index: 9999;
  font-family: 'Inter', sans-serif;

  .bot-toggle-btn {
    width: 60px;
    height: 60px;
    border-radius: 50%;
    background: #2563eb;
    border: none;
    color: white;
    font-size: 24px;
    cursor: pointer;
    box-shadow: 0 8px 24px rgba(37, 99, 235, 0.3);
    transition: 0.3s;
    &:hover {
      transform: scale(1.1);
    }
  }

  .chat-window {
    position: absolute;
    bottom: 80px;
    right: 0;
    width: 340px;
    height: 480px;
    background: white;
    border-radius: 20px;
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .chat-header {
    background: #2563eb;
    color: white;
    padding: 20px;
    h3 {
      margin: 0;
      font-size: 1.1rem;
    }
    p {
      margin: 4px 0 0;
      font-size: 0.7rem;
      opacity: 0.8;
    }
  }

  .chat-body {
    flex: 1;
    padding: 15px;
    overflow-y: auto;
    background: #f8fafc;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .msg-wrapper {
    display: flex;
    &.user {
      justify-content: flex-end;
      .msg-bubble {
        background: #2563eb;
        color: white;
        border-radius: 18px 18px 0 18px;
      }
    }
    &.bot {
      justify-content: flex-start;
      .msg-bubble {
        background: white;
        color: #1e293b;
        border-radius: 18px 18px 18px 0;
        border: 1px solid #e2e8f0;
      }
    }
  }

  .msg-bubble {
    padding: 10px 14px;
    max-width: 85%;
    font-size: 0.9rem;
    line-height: 1.4;
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.02);
  }

  .chat-footer {
    padding: 15px;
    background: white;
    border-top: 1px solid #f1f5f9;
    display: flex;
    gap: 10px;
    input {
      flex: 1;
      border: 1px solid #e2e8f0;
      border-radius: 10px;
      padding: 8px 12px;
      outline: none;
    }
    button {
      background: #f1f5f9;
      border: none;
      padding: 8px 15px;
      border-radius: 10px;
      cursor: pointer;
      color: #2563eb;
      font-weight: bold;
    }
  }
}

.fade-enter-active,
.fade-leave-active {
  transition:
    opacity 0.3s,
    transform 0.3s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(20px);
}
</style>
