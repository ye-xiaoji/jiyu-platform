<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import IconSlot from './IconSlot.vue'

const route = useRoute()
const open = ref(false)
const draft = ref('')
const answered = ref(false)
const replyText = ref('')
const typing = ref(false)
let typingTimer: number | null = null

const productContext = computed(() => route.path.startsWith('/products/') ? 'RoboArm M2 协作机械臂' : '')
const examples = ['这个商品适合实验室吗？', '如何开始一次技术排查？']

function ask() {
  const question = draft.value.trim()
  if (!question) return
  answered.value = true
  replyText.value = ''
  typing.value = true
  if (typingTimer !== null) window.clearInterval(typingTimer)
  const response = '收到。完整对话页会继续整理问题、资料与下一步建议。'
  let index = 0
  const interval = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--typing-interval')) || 22
  typingTimer = window.setInterval(() => {
    replyText.value += response[index] ?? ''
    index += 1
    if (index >= response.length) {
      typing.value = false
      if (typingTimer !== null) window.clearInterval(typingTimer)
      typingTimer = null
    }
  }, interval)
}

function openPanel() {
  open.value = true
}

onMounted(() => window.addEventListener('ai-open', openPanel))
onUnmounted(() => {
  window.removeEventListener('ai-open', openPanel)
  if (typingTimer !== null) window.clearInterval(typingTimer)
})
</script>

<template>
  <div class="ai-float">
    <Transition name="ai-panel">
      <section v-if="open" class="ai-float__panel" aria-label="AI 助手快速咨询">
      <header class="ai-float__header">
        <div><span class="ai-float__eyebrow">机域 AI</span><strong>工程问题，先聊聊</strong></div>
        <button class="ai-float__close" type="button" aria-label="关闭 AI 助手" @click="open = false">×</button>
      </header>
      <div class="ai-float__body">
        <p v-if="productContext" class="ai-float__context">正在咨询：{{ productContext }}</p>
        <div class="ai-float__empty"><IconSlot name="robot" :size="26" /><strong>从一个具体问题开始</strong><p>这是原型中的 AI 入口示意，后续可接入真实会话与引用来源。</p></div>
        <div v-if="answered" class="ai-float__reply"><span>AI 助手</span><p>{{ replyText }}<i v-if="typing" class="typing-cursor" aria-hidden="true"></i></p></div>
        <div class="ai-float__examples"><button v-for="question in examples" :key="question" type="button" @click="draft = question">{{ question }}</button></div>
      </div>
      <form class="ai-float__form" @submit.prevent="ask"><input v-model="draft" aria-label="输入问题" placeholder="输入一个工程问题" /><button type="submit" :disabled="!draft.trim()">发送</button></form>
      <RouterLink class="ai-float__link" to="/ai" @click="open = false">进入完整 AI 对话 <IconSlot name="arrow" :size="14" /></RouterLink>
      </section>
    </Transition>
    <button v-if="!open" class="ai-float__trigger" type="button" aria-label="打开 AI 助手" @click="open = true"><IconSlot name="robot" :size="22" /><span>AI</span></button>
  </div>
</template>

<style scoped>
.ai-float { position: fixed; right: 24px; bottom: 24px; z-index: 30; }.ai-float__trigger { display: inline-flex; align-items: center; gap: 6px; min-width: 58px; height: 58px; padding: 0 15px; border: 1px solid var(--color-ai); border-radius: 999px; color: #fff; background: var(--color-ai); box-shadow: var(--shadow-md); cursor: pointer; font-weight: 800; }.ai-float__panel { display: grid; grid-template-rows: auto 1fr auto auto; width: min(360px, calc(100vw - 32px)); height: 480px; overflow: hidden; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-md); }.ai-panel-enter-active, .ai-panel-leave-active { transition: opacity var(--motion-duration-ease) var(--motion-ease-out), transform var(--motion-duration-ease) var(--motion-ease-out); }.ai-panel-enter-from, .ai-panel-leave-to { opacity: 0; transform: translateY(var(--reveal-distance)); }.ai-float__header { display: flex; align-items: center; justify-content: space-between; padding: 16px 18px; color: #fff; background: var(--gradient-ai); }.ai-float__header strong { display: block; margin-top: 4px; font-size: 15px; }.ai-float__eyebrow { color: var(--color-brand-soft); font-size: 10px; letter-spacing: .12em; }.ai-float__close { width: 28px; height: 28px; border: 1px solid rgb(255 255 255 / 35%); border-radius: 50%; color: #fff; background: transparent; cursor: pointer; font-size: 19px; }.ai-float__body { overflow: auto; padding: 17px; }.ai-float__context { margin: 0 0 14px; padding: 9px 11px; color: var(--color-brand-dark); background: var(--color-brand-soft); border-radius: var(--radius-input); font-size: 12px; }.ai-float__empty { display: grid; justify-items: center; gap: 8px; min-height: 160px; padding: 25px 16px; color: var(--color-brand); background: var(--color-surface-alt); border: 1px dashed var(--color-border-strong); border-radius: var(--radius-input); text-align: center; }.ai-float__empty strong { color: var(--color-brand-dark); }.ai-float__empty p, .ai-float__reply p { margin: 0; color: var(--color-muted); font-size: 12px; line-height: 1.6; }.ai-float__reply { margin-top: 12px; padding: 11px; border-left: 3px solid var(--color-ai); background: var(--color-ai-soft); }.ai-float__reply span { color: var(--color-ai); font-size: 11px; font-weight: 800; }.ai-float__examples { display: grid; gap: 7px; margin-top: 13px; }.ai-float__examples button { padding: 8px 10px; border: 1px solid var(--color-border); border-radius: var(--radius-input); color: var(--color-brand-dark); background: var(--color-surface); cursor: pointer; text-align: left; font-size: 12px; }.ai-float__examples button:hover { border-color: var(--color-brand); }.ai-float__form { display: flex; gap: 7px; padding: 11px 14px; border-top: 1px solid var(--color-border); }.ai-float__form input { min-width: 0; flex: 1; padding: 9px 10px; border: 1px solid var(--color-border-strong); border-radius: var(--radius-input); color: var(--color-ink); background: var(--color-surface); }.ai-float__form button { padding: 0 12px; border: 0; border-radius: var(--radius-input); color: #fff; background: var(--color-ai); cursor: pointer; }.ai-float__form button:disabled { cursor: not-allowed; opacity: .45; }.ai-float__link { display: inline-flex; align-items: center; justify-content: center; gap: 5px; min-height: 36px; color: var(--color-ai); border-top: 1px solid var(--color-border); font-size: 12px; font-weight: 800; }
@media (max-width: 560px) { .ai-float { right: 16px; bottom: 16px; }.ai-float__panel { height: min(480px, calc(100vh - 110px)); } }
@media (prefers-reduced-motion: reduce) { .ai-float__trigger, .ai-float__panel { transition: none; animation: none; }.ai-panel-enter-active, .ai-panel-leave-active { transition: opacity var(--motion-duration-ease) ease; }.ai-panel-enter-from, .ai-panel-leave-to { transform: none; } }
</style>
