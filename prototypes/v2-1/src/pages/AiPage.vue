<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'

const sessions = [
  { id: 1, title: '协作机械臂选型', meta: '刚刚 · 3 条消息' },
  { id: 2, title: '控制回路排查', meta: '昨天 · 8 条消息' },
  { id: 3, title: '视觉方案对比', meta: '周一 · 5 条消息' },
]
const activeSession = ref(1)
// 会话列表按所有者定的形态收进左侧抽屉，默认收起（打开页面直接进对话）。
const drawerOpen = ref(false)
const draft = ref('')
const messages = ref<{ role: 'assistant' | 'user'; text: string }[]>([])
const sent = computed(() => messages.value.filter((message) => message.role === 'user').length)
// 资料引用只在有回答之后作为对话内联卡片出现，不再单独占一栏。
const hasReply = computed(() => messages.value.some((message) => message.role === 'assistant'))
const typing = ref(false)
let typingTimer: number | null = null

function chooseExample(question: string) {
  draft.value = question
}

function send() {
  const text = draft.value.trim()
  if (!text) return
  messages.value.push({ role: 'user', text })
  draft.value = ''
  startTyping('这是原型静态回应：后续会基于站内资料给出带引用的工程建议。')
}

function startTyping(response: string) {
  if (typingTimer !== null) window.clearInterval(typingTimer)
  messages.value.push({ role: 'assistant', text: '' })
  typing.value = true
  let index = 0
  const interval = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--typing-interval')) || 22
  typingTimer = window.setInterval(() => {
    const message = messages.value[messages.value.length - 1]
    if (!message || message.role !== 'assistant') return
    message.text += response[index] ?? ''
    index += 1
    if (index >= response.length) stopTyping()
  }, interval)
}

function stopTyping() {
  if (typingTimer !== null) window.clearInterval(typingTimer)
  typingTimer = null
  typing.value = false
}

function regenerate() {
  const lastUser = [...messages.value].reverse().find((message) => message.role === 'user')
  if (lastUser) startTyping('重新整理后，建议先固定实验条件，再逐项验证关键参数。')
}

function startNewSession() {
  messages.value = []
  activeSession.value = 0
  drawerOpen.value = false
}

function selectSession(id: number) {
  activeSession.value = id
  drawerOpen.value = false
}

onUnmounted(stopTyping)
</script>

<template>
  <div class="ai-page prototype-page">
    <div class="ai-console content-width">
      <div class="ai-console__bar">
        <div><p class="eyebrow">AI ASSISTANT</p><h1>把问题说清楚，下一步就更近。</h1></div>
        <div class="ai-console__actions">
          <button class="btn btn--quiet ai-drawer-toggle" type="button" aria-controls="ai-session-drawer" :aria-expanded="drawerOpen" @click="drawerOpen = !drawerOpen">{{ drawerOpen ? '收起会话' : '会话列表' }}</button>
          <RouterLink class="btn btn--quiet" to="/">返回首页</RouterLink>
        </div>
      </div>
      <div class="ai-console__stage">
        <aside id="ai-session-drawer" class="ai-drawer" :class="{ 'ai-drawer--open': drawerOpen }" aria-label="AI 会话列表" :aria-hidden="!drawerOpen" :inert="!drawerOpen">
          <div class="ai-drawer__head"><div><span class="eyebrow">CONVERSATIONS</span><h2>我的会话</h2></div><button class="btn btn--quiet" type="button" aria-label="关闭会话列表" @click="drawerOpen = false">×</button></div>
          <button class="btn btn--primary" type="button" @click="startNewSession">新会话</button>
          <button v-for="session in sessions" :key="session.id" class="ai-session" :class="{ 'ai-session--active': activeSession === session.id }" type="button" @click="selectSession(session.id)"><strong>{{ session.title }}</strong><span>{{ session.meta }}</span></button>
          <div class="ai-drawer__note"><IconSlot name="shield" :size="15" /> 会话内容只对本人可见</div>
        </aside>
        <section class="ai-conversation panel" aria-label="AI 对话窗口">
          <header class="ai-conversation__head"><div><span class="eyebrow">SESSION {{ activeSession || 'NEW' }}</span><h2>{{ activeSession ? sessions.find((session) => session.id === activeSession)?.title : '新的工程对话' }}</h2></div><div class="ai-tools"><button class="btn btn--quiet" type="button" :disabled="!typing" @click="stopTyping">停止生成</button><button class="btn btn--quiet" type="button" :disabled="typing || !sent" @click="regenerate">重新生成</button><span class="ai-status"><i></i> 离线原型</span></div></header>
          <div class="ai-conversation__messages"><div v-for="(message, index) in messages" :key="`${message.role}-${index}`" class="ai-message" :class="`ai-message--${message.role}`"><span>{{ message.role === 'assistant' ? 'AI 助手' : '你' }}</span><p>{{ message.text }}<i v-if="typing && index === messages.length - 1" class="typing-cursor" aria-hidden="true"></i></p></div><div v-if="!messages.length" class="ai-empty"><IconSlot name="robot" :size="34" /><strong>从一个问题开始</strong><p>例如：我正在做桌面抓取，应该先看哪些参数？</p></div><div v-if="hasReply" class="ai-inline-reference"><div class="section-title"><div><span class="eyebrow">REFERENCE</span><h2>资料引用</h2></div><span class="tag">随回答给出</span></div><div class="ai-inline-reference__grid"><MediaSlot slot="ai-demo-video" ratio="16:9" label="AI 演示视频参考" /><div><div class="ai-reference__item"><span class="tag">技术文章</span><strong>从参数到场景：一次完整的调试记录</strong><small>来源卡片占位 · 可跳转到文章详情</small></div><div class="notice"><IconSlot name="shield" :size="15" /> 当前页面只展示交互骨架，不发送外部请求。</div></div></div></div></div>
          <div class="ai-examples"><span>可以这样问</span><button type="button" @click="chooseExample('如何为小型工作站选择协作机械臂？')">如何为小型工作站选择协作机械臂？</button><button type="button" @click="chooseExample('控制回路调试时，应该先检查什么？')">控制回路调试时，应该先检查什么？</button></div>
          <form class="ai-composer" @submit.prevent="send"><textarea v-model="draft" rows="2" placeholder="输入你的问题…" aria-label="输入你的问题"></textarea><div><small>{{ sent }} 条提问 · 本原型不消耗真实额度</small><button class="btn btn--primary" type="submit" :disabled="!draft.trim()">发送问题 <IconSlot name="arrow" :size="15" /></button></div></form>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 2-2d 批次 4：AI 页改成沉浸式全屏对话——会话列表收进左侧抽屉（默认收起），资料引用改为对话内联卡片，
   对话区占满首屏、输入框 sticky 在对话区底部。 */
/* 高度用确定值而非 min-height：内容再长也只在对话区内部滚动，不会把版心撑高、变成整页滚动。 */
.ai-console { display: flex; flex-direction: column; height: calc(100vh - var(--header-height)); min-height: 520px; padding-top: 12px; padding-bottom: 16px; }
.ai-console__bar { display: flex; flex: 0 0 auto; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 10px 16px; margin-bottom: 12px; }
.ai-console__bar h1 { margin: 4px 0 0; color: var(--color-brand-dark); font-size: clamp(18px, 2.2vw, 28px); line-height: 1.2; letter-spacing: -.03em; }
.ai-console__actions { display: flex; align-items: center; gap: 9px; }
.ai-console__stage { position: relative; display: flex; flex: 1 1 auto; min-height: 0; }
.ai-drawer { position: absolute; top: 0; bottom: 0; left: 0; z-index: 4; display: flex; flex-direction: column; gap: 8px; width: 268px; padding: 16px; overflow-y: auto; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-card); box-shadow: var(--shadow-md); transform: translateX(calc(-100% - 16px)); transition: transform var(--motion-duration-ease) var(--motion-ease-out); }
.ai-drawer--open { transform: translateX(0); }
.ai-drawer__head { display: flex; align-items: start; justify-content: space-between; gap: 8px; padding-bottom: 10px; border-bottom: 1px solid var(--color-border); }
.ai-drawer__head h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: 17px; }
.ai-drawer__head .btn { min-height: 30px; padding: 0 9px; font-size: 11px; }
.ai-drawer > .btn { min-height: 34px; font-size: 12px; }
.ai-drawer__note { display: flex; align-items: center; gap: 6px; margin-top: auto; padding-top: 13px; color: var(--color-muted); border-top: 1px solid var(--color-border); font-size: 10px; }
.ai-session { display: grid; gap: 5px; padding: 12px 10px; border: 1px solid transparent; border-radius: var(--radius-input); color: var(--color-brand-dark); background: transparent; cursor: pointer; text-align: left; }
.ai-session span { color: var(--color-muted); font-size: 11px; }
.ai-session--active { border-color: var(--color-border); background: var(--color-brand-soft); }
.ai-conversation { display: flex; flex: 1 1 auto; flex-direction: column; min-width: 0; min-height: 0; overflow-y: auto; padding: 0; }
.ai-conversation__head { position: sticky; top: 0; z-index: 3; display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 16px 20px 13px; background: var(--color-surface); border-bottom: 1px solid var(--color-border); }
.ai-conversation__head h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: 17px; }
.ai-tools { display: flex; align-items: center; gap: 8px; }
.ai-status { color: var(--color-muted); font-size: 11px; }
.ai-status i { display: inline-block; width: 6px; height: 6px; margin-right: 4px; border-radius: 50%; background: var(--color-muted); }
.ai-conversation__messages { flex: 1 0 auto; display: grid; align-content: start; gap: 13px; padding: 20px; }
.ai-message { max-width: 78%; padding: 12px 14px; border-radius: 10px; }
.ai-message span { color: var(--color-brand); font-size: 10px; font-weight: 800; }
.ai-message p { margin: 6px 0 0; color: var(--color-ink); font-size: 13px; line-height: 1.7; }
.ai-message--assistant { border: 1px solid var(--color-border); background: var(--color-surface-alt); }
.ai-message--user { justify-self: end; background: var(--color-brand-soft); }
.ai-empty { display: grid; justify-items: center; align-content: center; min-height: 250px; color: var(--color-brand); text-align: center; }
.ai-empty strong { margin-top: 10px; color: var(--color-brand-dark); }
.ai-empty p { color: var(--color-muted); font-size: 12px; }
.ai-inline-reference { padding: 0 20px 4px; }
.ai-inline-reference__grid { display: grid; grid-template-columns: minmax(0, 240px) minmax(0, 1fr); gap: 16px; align-items: start; margin-top: 10px; }
.ai-inline-reference__grid :deep(.media-slot) { min-height: 120px; }
.ai-inline-reference .notice { margin-top: 12px; font-size: 10px; }
.ai-reference__item { display: grid; gap: 7px; padding: 13px 0; border-bottom: 1px solid var(--color-border); }
.ai-reference__item strong { color: var(--color-brand-dark); font-size: 13px; line-height: 1.5; }
.ai-reference__item small { color: var(--color-muted); font-size: 10px; }
.ai-examples { display: flex; flex-wrap: wrap; align-items: center; gap: 7px; padding: 12px 20px; border-top: 1px solid var(--color-border); }
.ai-examples span { color: var(--color-muted); font-size: 11px; }
.ai-examples button { padding: 7px 9px; border: 1px solid var(--color-border); border-radius: 999px; color: var(--color-brand-dark); background: var(--color-surface); cursor: pointer; font-size: 11px; }
.ai-composer { position: sticky; bottom: 0; z-index: 3; padding: 13px 20px 16px; background: var(--color-surface); border-top: 1px solid var(--color-border); }
.ai-composer textarea { display: block; width: 100%; resize: none; }
.ai-composer > div { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 9px; }
.ai-composer small { color: var(--color-muted); font-size: 10px; }
.ai-composer .btn { min-height: 34px; }
@media (max-width: 900px) { .ai-inline-reference__grid { grid-template-columns: 1fr; } }
@media (max-width: 640px) { .ai-drawer { width: min(280px, 86vw); } }
@media (prefers-reduced-motion: reduce) { .ai-drawer { transition: none; } }
</style>
