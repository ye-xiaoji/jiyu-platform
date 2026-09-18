<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'

const route = useRoute()
const sessions = [
  { id: 1, title: '协作机械臂选型', meta: '刚刚 · 3 条消息' },
  { id: 2, title: '控制回路排查', meta: '昨天 · 8 条消息' },
  { id: 3, title: '视觉方案对比', meta: '周一 · 5 条消息' },
]
const activeSession = ref(1)
const sidebarOpen = ref(true)
const draft = ref('')
const messages = ref<{ role: 'assistant' | 'user'; text: string }[]>([])
const typing = ref(false)
const messagesEl = ref<HTMLElement | null>(null)
let typingTimer: number | null = null

const sent = computed(() => messages.value.filter((message) => message.role === 'user').length)
const hasReply = computed(() => messages.value.some((message) => message.role === 'assistant'))
const showReference = computed(() => hasReply.value || route.query.slots === '1')
const activeTitle = computed(() => sessions.find((session) => session.id === activeSession.value)?.title ?? '新的工程对话')

function scrollToLatest() {
  void nextTick(() => {
    if (messagesEl.value) messagesEl.value.scrollTop = messagesEl.value.scrollHeight
  })
}

function chooseExample(question: string) {
  draft.value = question
}

function send() {
  const text = draft.value.trim()
  if (!text || typing.value) return
  messages.value.push({ role: 'user', text })
  draft.value = ''
  startTyping('这是原型静态回应：后续会基于站内资料给出带引用的工程建议。')
}

function startTyping(response: string) {
  if (typingTimer !== null) window.clearInterval(typingTimer)
  messages.value.push({ role: 'assistant', text: '' })
  typing.value = true
  scrollToLatest()
  let index = 0
  const interval = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--typing-interval')) || 22
  typingTimer = window.setInterval(() => {
    const message = messages.value[messages.value.length - 1]
    if (!message || message.role !== 'assistant') return
    message.text += response[index] ?? ''
    index += 1
    scrollToLatest()
    if (index >= response.length) stopTyping()
  }, interval)
}

function stopTyping() {
  if (typingTimer !== null) window.clearInterval(typingTimer)
  typingTimer = null
  typing.value = false
}

function startNewSession() {
  stopTyping()
  messages.value = []
  draft.value = ''
  activeSession.value = 0
}

function selectSession(id: number) {
  stopTyping()
  activeSession.value = id
}

onUnmounted(stopTyping)
</script>

<template>
  <div class="ai-page">
    <header class="ai-topbar">
      <RouterLink class="ai-topbar__brand" to="/" aria-label="返回机域首页"><span class="ai-topbar__mark">R</span><strong>机域</strong></RouterLink>
      <div class="ai-topbar__tools">
        <RouterLink class="ai-home-link" to="/">返回首页 <IconSlot name="arrow" :size="14" /></RouterLink>
        <small class="ai-offline-note">离线原型</small>
      </div>
    </header>
    <div class="ai-shell__body" :class="{ 'ai-shell__body--collapsed': !sidebarOpen }">
      <aside id="ai-sidebar" class="ai-sidebar" aria-label="AI 会话列表" :aria-hidden="!sidebarOpen" :inert="!sidebarOpen">
        <div class="ai-sidebar__intro"><div class="ai-sidebar__intro-row"><div><span class="eyebrow">CONVERSATIONS</span><h1>我的会话</h1></div><button class="ai-sidebar-toggle ai-sidebar-toggle--collapse" type="button" aria-controls="ai-sidebar" aria-label="收起会话栏" :aria-expanded="sidebarOpen" @click="sidebarOpen = false">←</button></div></div>
        <button class="btn btn--primary ai-new-chat" type="button" @click="startNewSession">＋ 新对话</button>
        <nav class="ai-session-list" aria-label="历史会话"><button v-for="session in sessions" :key="session.id" class="ai-session" :class="{ 'ai-session--active': activeSession === session.id }" type="button" @click="selectSession(session.id)"><strong>{{ session.title }}</strong><span>{{ session.meta }}</span></button></nav>
        <div class="ai-sidebar__note"><IconSlot name="shield" :size="15" /><span>会话内容只对本人可见<br />资料仅来自当前站内原型</span></div>
      </aside>
      <main class="ai-main">
        <button v-if="!sidebarOpen" class="ai-sidebar-toggle ai-sidebar-toggle--open" type="button" aria-controls="ai-sidebar" aria-label="打开会话栏" aria-expanded="false" @click="sidebarOpen = true">☰</button>
        <section class="ai-chat" aria-label="AI 对话窗口">
          <header class="ai-chat__head"><div class="ai-chat__head-inner"><div><span class="eyebrow">SESSION {{ activeSession || 'NEW' }}</span><h2>{{ activeTitle }}</h2></div></div></header>
          <div ref="messagesEl" class="ai-messages"><div class="ai-messages__inner">
            <div v-for="(message, index) in messages" :key="`${message.role}-${index}`" class="ai-message" :class="`ai-message--${message.role}`"><span>{{ message.role === 'assistant' ? 'AI 助手' : '你' }}</span><p>{{ message.text }}<i v-if="typing && index === messages.length - 1" class="typing-cursor" aria-hidden="true"></i></p></div>
            <div v-if="!messages.length" class="ai-empty"><IconSlot name="robot" :size="34" /><strong>从一个问题开始</strong><p>把正在做的实验、卡住的参数或想验证的方向告诉我。</p></div>
            <div v-if="showReference" class="ai-inline-reference"><div class="section-title"><div><span class="eyebrow">REFERENCE</span><h2>资料引用</h2></div><span class="tag">随回答给出</span></div><div class="ai-inline-reference__grid"><MediaSlot slot="ai-demo-video" ratio="16:9" label="AI 演示视频参考" /><div><div class="ai-reference__item"><span class="tag">技术文章</span><strong>从参数到场景：一次完整的调试记录</strong><small>来源卡片占位 · 可跳转到文章详情</small></div><div class="notice"><IconSlot name="shield" :size="15" /> 当前页面只展示交互骨架，不发送外部请求。</div></div></div></div>
          </div></div>
          <form class="ai-composer" @submit.prevent="send"><div class="ai-composer__inner">
            <div class="ai-examples"><span>可以这样问</span><button type="button" @click="chooseExample('如何为小型工作站选择协作机械臂？')">如何为小型工作站选择协作机械臂？</button><button type="button" @click="chooseExample('控制回路调试时，应该先检查什么？')">控制回路调试时，应该先检查什么？</button></div>
            <div class="ai-composer__field"><textarea v-model="draft" rows="2" placeholder="输入你的问题…" aria-label="输入你的问题"></textarea><div class="ai-composer__foot"><small>{{ sent }} 条提问 · 本原型不消耗真实额度</small><button class="btn btn--primary" :class="{ 'ai-composer__send--stop': typing }" :type="typing ? 'button' : 'submit'" :aria-label="typing ? '停止生成' : '发送问题'" :disabled="!typing && !draft.trim()" @click="typing && stopTyping()">{{ typing ? '■' : '发送问题' }}<IconSlot v-if="!typing" name="arrow" :size="15" /></button></div></div>
          </div></form>
        </section>
      </main>
    </div>
  </div>
</template>

<style scoped>
.ai-page { display: flex; flex-direction: column; height: 100%; min-height: 0; overflow: hidden; background: var(--color-bg); }.ai-topbar { display: flex; align-items: center; justify-content: space-between; flex: 0 0 56px; height: 56px; padding: 0 22px; border-bottom: 1px solid var(--color-border); background: var(--color-surface); }.ai-topbar__brand { display: inline-flex; align-items: center; gap: 9px; color: var(--color-brand-dark); }.ai-topbar__brand strong { font-size: 17px; letter-spacing: .06em; }.ai-topbar__mark { display: grid; place-items: center; width: 29px; height: 29px; border: 1px solid var(--color-brand); border-radius: 7px; color: var(--color-brand); font: 700 18px/1 Georgia, serif; transform: rotate(-5deg); }.ai-topbar__tools { display: flex; align-items: center; gap: 15px; }.ai-sidebar-toggle, .ai-home-link { display: inline-flex; align-items: center; gap: 5px; border: 0; color: var(--color-muted); background: transparent; cursor: pointer; font-size: 12px; }.ai-sidebar-toggle:hover, .ai-home-link:hover { color: var(--color-brand-dark); }.ai-offline-note { color: var(--color-muted); font-size: 10px; }
.ai-shell__body { position: relative; display: grid; grid-template-columns: 260px minmax(0, 1fr); flex: 0 0 calc(100% - 56px); height: calc(100% - 56px); min-height: 0; overflow: hidden; }.ai-shell__body--collapsed { grid-template-columns: 0 minmax(0, 1fr); }.ai-sidebar { position: relative; z-index: 3; display: flex; flex-direction: column; gap: 12px; min-width: 0; padding: 24px 16px 16px; overflow-y: auto; border-right: 1px solid var(--color-border); background: var(--color-surface); transition: transform var(--motion-duration-ease) var(--motion-ease-out), opacity var(--motion-duration-ease) var(--motion-ease-out); }.ai-shell__body--collapsed .ai-sidebar { position: absolute; inset: 0 auto 0 0; width: 260px; transform: translateX(-100%); opacity: 0; pointer-events: none; }.ai-sidebar__intro { padding: 0 8px 10px; border-bottom: 1px solid var(--color-border); }.ai-sidebar__intro h1 { margin: 7px 0 0; color: var(--color-brand-dark); font-size: 18px; }.ai-new-chat { width: 100%; justify-content: center; min-height: 38px; }.ai-session-list { display: grid; gap: 4px; }.ai-session { display: grid; gap: 5px; width: 100%; padding: 12px 10px; border: 1px solid transparent; border-radius: var(--radius-input); color: var(--color-brand-dark); background: transparent; cursor: pointer; text-align: left; }.ai-session:hover, .ai-session--active { border-color: var(--color-border); background: var(--color-brand-soft); }.ai-session span { color: var(--color-muted); font-size: 11px; }.ai-sidebar__note { display: flex; align-items: start; gap: 7px; margin-top: auto; padding: 14px 8px 0; border-top: 1px solid var(--color-border); color: var(--color-muted); font-size: 10px; line-height: 1.6; }.ai-main { min-width: 0; min-height: 0; overflow: hidden; height: 100%; }.ai-chat { display: flex; flex-direction: column; width: min(840px, calc(100% - 32px)); height: 100%; min-height: 0; margin: 0 auto; background: var(--color-surface); }.ai-chat__head { display: flex; align-items: center; justify-content: space-between; flex: 0 0 auto; gap: 16px; padding: 18px 4px 13px; border-bottom: 1px solid var(--color-border); }.ai-chat__head h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: 17px; }.ai-chat__actions { display: flex; align-items: center; gap: 8px; }.ai-messages { flex: 1 1 auto; min-height: 0; overflow-y: auto; display: grid; align-content: start; gap: 13px; padding: 22px 4px 12px; overscroll-behavior: contain; }.ai-message { max-width: 78%; padding: 12px 14px; border-radius: 10px; }.ai-message span { color: var(--color-brand); font-size: 10px; font-weight: 800; }.ai-message p { margin: 6px 0 0; color: var(--color-ink); font-size: 13px; line-height: 1.7; white-space: pre-wrap; }.ai-message--assistant { border: 1px solid var(--color-border); background: var(--color-surface-alt); }.ai-message--user { justify-self: end; background: var(--color-brand-soft); }.ai-empty { display: grid; justify-items: center; align-content: center; min-height: 250px; color: var(--color-brand); text-align: center; }.ai-empty strong { margin-top: 10px; color: var(--color-brand-dark); }.ai-empty p { color: var(--color-muted); font-size: 12px; }.ai-inline-reference { padding: 8px 0 14px; }.ai-inline-reference__grid { display: grid; grid-template-columns: minmax(0, 240px) minmax(0, 1fr); gap: 16px; align-items: start; margin-top: 10px; }.ai-inline-reference__grid :deep(.media-slot) { min-height: 120px; }.ai-inline-reference .notice { margin-top: 12px; font-size: 10px; }.ai-reference__item { display: grid; gap: 7px; padding: 13px 0; border-bottom: 1px solid var(--color-border); }.ai-reference__item strong { color: var(--color-brand-dark); font-size: 13px; line-height: 1.5; }.ai-reference__item small { color: var(--color-muted); font-size: 10px; }.ai-composer { flex: 0 0 auto; padding: 10px 4px 12px; border-top: 1px solid var(--color-border); background: var(--color-surface); }.ai-examples { display: flex; flex-wrap: wrap; align-items: center; gap: 7px; margin-bottom: 9px; }.ai-examples span { color: var(--color-muted); font-size: 11px; }.ai-examples button { padding: 7px 9px; border: 1px solid var(--color-border); border-radius: 999px; color: var(--color-brand-dark); background: var(--color-surface); cursor: pointer; font-size: 11px; }.ai-composer textarea { display: block; width: 100%; min-height: 54px; resize: none; }.ai-composer__foot { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 9px; }.ai-composer small { color: var(--color-muted); font-size: 10px; }.ai-composer .btn { min-height: 34px; }
@media (max-width: 900px) { .ai-shell__body, .ai-shell__body--collapsed { display: block; }.ai-sidebar { position: fixed; top: 56px; bottom: 0; left: 0; z-index: 20; width: min(280px, 86vw); box-shadow: var(--shadow-md); }.ai-shell__body--collapsed .ai-sidebar { position: fixed; width: min(280px, 86vw); transform: translateX(-100%); }.ai-chat { width: min(840px, calc(100% - 28px)); }.ai-chat__head { padding-top: 14px; } }
@media (max-width: 620px) { .ai-topbar { padding: 0 14px; }.ai-topbar__tools { gap: 9px; }.ai-sidebar-toggle { font-size: 0; }.ai-sidebar-toggle::before { content: '☰'; font-size: 17px; }.ai-offline-note { display: none; }.ai-chat__head { align-items: start; flex-direction: column; }.ai-chat__actions { align-self: stretch; justify-content: end; }.ai-inline-reference__grid { grid-template-columns: 1fr; }.ai-composer__foot { align-items: end; flex-direction: column; }.ai-composer__foot .btn { align-self: stretch; justify-content: center; } }
@media (prefers-reduced-motion: reduce) { .ai-sidebar { transition: none; } }
.ai-sidebar { grid-column: 1; }
.ai-main { grid-column: 2; }
.ai-sidebar__intro-row { display: flex; align-items: start; justify-content: space-between; gap: 8px; }
.ai-sidebar-toggle--collapse { flex: 0 0 auto; width: 28px; height: 28px; justify-content: center; padding: 0; font-size: 18px; line-height: 1; }
.ai-main { position: relative; }
.ai-sidebar-toggle--open { position: absolute; top: 14px; left: 16px; z-index: 4; width: 32px; height: 32px; justify-content: center; padding: 0; font-size: 17px; line-height: 1; }
.ai-chat { width: calc(100% - 32px); }
.ai-chat__head-inner, .ai-messages__inner, .ai-composer__inner { width: min(1240px, 100%); margin-inline: auto; }
.ai-chat__head { padding-inline: 0; }
.ai-messages { padding-inline: 0; }
.ai-composer { padding-inline: 0; }
.ai-chat__head-inner { display: flex; align-items: center; justify-content: space-between; min-width: 0; }
.ai-messages { display: block; }
.ai-messages__inner { min-height: 100%; display: grid; align-content: start; gap: 13px; }
.ai-composer__inner { min-width: 0; }
.ai-shell__body--collapsed .ai-chat__head { padding-left: 48px; }
.ai-composer { padding: 12px 4px 16px; border-top-color: color-mix(in srgb, var(--color-border) 65%, transparent); }
.ai-composer__field { padding: 14px 16px; border: 1px solid var(--color-border); border-radius: var(--radius-composer); background: var(--color-surface-alt); box-shadow: var(--shadow-sm); }
.ai-composer__field:focus-within { border-color: var(--color-brand); box-shadow: 0 0 0 3px var(--color-brand-soft); }
.ai-composer textarea { min-height: 54px; padding: 0; border: 0; outline: 0; background: transparent; box-shadow: none; }
.ai-composer__foot { margin-top: 12px; }
.ai-composer__foot .btn { border-radius: var(--radius-button); }
.ai-composer__send--stop { border-radius: var(--radius-button); }
.ai-examples button { background: var(--color-surface-alt); transition: background-color var(--motion-duration-fast) var(--motion-ease-out), border-color var(--motion-duration-fast) var(--motion-ease-out); }
.ai-examples button:hover { border-color: var(--color-brand); background: var(--color-brand-soft); }
.ai-composer__send--stop { width: 34px; min-width: 34px; height: 34px; padding: 0; font-size: 16px; line-height: 1; }
@media (max-width: 900px) { .ai-chat { width: calc(100% - 28px); } }
@media (prefers-reduced-motion: reduce) { .ai-sidebar-toggle--open { transition: none; } }
</style>
