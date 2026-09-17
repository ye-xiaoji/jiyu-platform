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
const draft = ref('')
const messages = ref<{ role: 'assistant' | 'user'; text: string }[]>([])
const sent = computed(() => messages.value.filter((message) => message.role === 'user').length)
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

onUnmounted(stopTyping)
</script>

<template>
  <div class="ai-page prototype-page">
    <header class="page-intro content-width ai-page__intro"><div><p class="eyebrow">AI ASSISTANT · STATIC PROTOTYPE</p><h1>把问题说清楚，下一步就更近。</h1><p>对话、资料与建议集中在同一个工作台。当前为离线原型，不连接真实模型。</p></div><RouterLink class="btn btn--quiet" to="/">返回首页</RouterLink></header>
    <main class="ai-workspace content-width">
      <aside class="ai-sessions panel" aria-label="AI 会话列表"><div class="ai-sessions__head"><div><span class="eyebrow">CONVERSATIONS</span><h2>我的会话</h2></div><button class="btn btn--primary" type="button" @click="messages = []; activeSession = 0">新会话</button></div><button v-for="session in sessions" :key="session.id" class="ai-session" :class="{ 'ai-session--active': activeSession === session.id }" type="button" @click="activeSession = session.id"><strong>{{ session.title }}</strong><span>{{ session.meta }}</span></button><div class="ai-sessions__note"><IconSlot name="shield" :size="15" /> 会话内容只对本人可见</div></aside>
      <section class="ai-conversation panel" aria-label="AI 对话窗口"><div class="ai-conversation__head"><div><span class="eyebrow">SESSION {{ activeSession || 'NEW' }}</span><h2>{{ activeSession ? sessions.find((session) => session.id === activeSession)?.title : '新的工程对话' }}</h2></div><div class="ai-tools"><button class="btn btn--quiet" type="button" :disabled="!typing" @click="stopTyping">停止生成</button><button class="btn btn--quiet" type="button" :disabled="typing || !sent" @click="regenerate">重新生成</button><span class="ai-status"><i></i> 离线原型</span></div></div><div class="ai-conversation__messages"><div v-for="(message, index) in messages" :key="`${message.role}-${index}`" class="ai-message" :class="`ai-message--${message.role}`"><span>{{ message.role === 'assistant' ? 'AI 助手' : '你' }}</span><p>{{ message.text }}<i v-if="typing && index === messages.length - 1" class="typing-cursor" aria-hidden="true"></i></p></div><div v-if="!messages.length" class="ai-empty"><IconSlot name="robot" :size="34" /><strong>从一个问题开始</strong><p>例如：我正在做桌面抓取，应该先看哪些参数？</p></div></div><div class="ai-examples"><span>可以这样问</span><button type="button" @click="chooseExample('如何为小型工作站选择协作机械臂？')">如何为小型工作站选择协作机械臂？</button><button type="button" @click="chooseExample('控制回路调试时，应该先检查什么？')">控制回路调试时，应该先检查什么？</button></div><form class="ai-composer" @submit.prevent="send"><textarea v-model="draft" rows="2" placeholder="输入你的问题…" aria-label="输入你的问题"></textarea><div><small>{{ sent }} 条提问 · 本原型不消耗真实额度</small><button class="btn btn--primary" type="submit" :disabled="!draft.trim()">发送问题 <IconSlot name="arrow" :size="15" /></button></div></form></section>
      <aside class="ai-reference panel"><div class="section-title"><div><span class="eyebrow">REFERENCE</span><h2>资料示意</h2></div></div><p>回答会标注实际使用的站内资料。这里预置一个视频素材槽位，便于后续替换真实演示内容。</p><MediaSlot slot="ai-demo-video" ratio="16:9" label="AI 演示视频参考" /><div class="ai-reference__item"><span class="tag">技术文章</span><strong>从参数到场景：一次完整的调试记录</strong><small>来源卡片占位 · 可跳转到文章详情</small></div><div class="notice"><IconSlot name="shield" :size="15" /> 当前页面只展示交互骨架，不发送外部请求。</div></aside>
    </main>
  </div>
</template>

<style scoped>
.ai-page__intro { display: flex; align-items: end; justify-content: space-between; gap: 24px; }.ai-page__intro h1 { max-width: 720px; }.ai-workspace { display: grid; grid-template-columns: 220px minmax(0, 1fr) 230px; gap: 14px; padding-bottom: 80px; }.ai-sessions, .ai-reference, .ai-conversation { min-height: 620px; }.ai-sessions { display: flex; flex-direction: column; gap: 8px; padding: 16px; }.ai-sessions__head { display: flex; align-items: start; justify-content: space-between; gap: 8px; padding-bottom: 9px; border-bottom: 1px solid var(--color-border); }.ai-sessions__head h2, .ai-conversation__head h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: 17px; }.ai-sessions__head .btn { min-height: 30px; padding: 0 9px; font-size: 11px; }.ai-session { display: grid; gap: 5px; padding: 12px 10px; border: 1px solid transparent; border-radius: var(--radius-input); color: var(--color-brand-dark); background: transparent; cursor: pointer; text-align: left; }.ai-session span { color: var(--color-muted); font-size: 11px; }.ai-session--active { border-color: var(--color-border); background: var(--color-brand-soft); }.ai-sessions__note { display: flex; align-items: center; gap: 6px; margin-top: auto; padding-top: 13px; color: var(--color-muted); border-top: 1px solid var(--color-border); font-size: 10px; }.ai-conversation { display: grid; grid-template-rows: auto 1fr auto auto; overflow: hidden; padding: 20px; }.ai-conversation__head { display: flex; align-items: center; justify-content: space-between; padding-bottom: 15px; border-bottom: 1px solid var(--color-border); }.ai-status { color: var(--color-muted); font-size: 11px; }.ai-status i { display: inline-block; width: 6px; height: 6px; margin-right: 4px; border-radius: 50%; background: var(--color-muted); }.ai-conversation__messages { display: grid; align-content: start; gap: 13px; overflow: auto; padding: 20px 4px; }.ai-message { max-width: 78%; padding: 12px 14px; border-radius: 10px; }.ai-message span { color: var(--color-brand); font-size: 10px; font-weight: 800; }.ai-message p { margin: 6px 0 0; color: var(--color-ink); font-size: 13px; line-height: 1.7; }.ai-message--assistant { border: 1px solid var(--color-border); background: var(--color-surface-alt); }.ai-message--user { justify-self: end; background: var(--color-brand-soft); }.ai-empty { display: grid; justify-items: center; align-content: center; min-height: 250px; color: var(--color-brand); text-align: center; }.ai-empty strong { margin-top: 10px; color: var(--color-brand-dark); }.ai-empty p { color: var(--color-muted); font-size: 12px; }.ai-examples { display: flex; flex-wrap: wrap; align-items: center; gap: 7px; padding: 12px 0; border-top: 1px solid var(--color-border); }.ai-examples span { color: var(--color-muted); font-size: 11px; }.ai-examples button { padding: 7px 9px; border: 1px solid var(--color-border); border-radius: 999px; color: var(--color-brand-dark); background: var(--color-surface); cursor: pointer; font-size: 11px; }.ai-composer { padding-top: 13px; border-top: 1px solid var(--color-border); }.ai-composer textarea { display: block; width: 100%; resize: none; }.ai-composer > div { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 9px; }.ai-composer small { color: var(--color-muted); font-size: 10px; }.ai-composer .btn { min-height: 34px; }.ai-reference { padding: 16px; }.ai-reference > p { margin: -7px 0 15px; color: var(--color-muted); font-size: 12px; line-height: 1.65; }.ai-reference :deep(.media-slot) { min-height: 120px; }.ai-reference__item { display: grid; gap: 7px; padding: 13px 0; border-bottom: 1px solid var(--color-border); }.ai-reference__item strong { color: var(--color-brand-dark); font-size: 13px; line-height: 1.5; }.ai-reference__item small { color: var(--color-muted); font-size: 10px; }.ai-reference .notice { margin-top: 15px; font-size: 10px; }
@media (max-width: 1050px) { .ai-workspace { grid-template-columns: 200px minmax(0, 1fr); }.ai-reference { grid-column: 1 / -1; min-height: auto; }.ai-reference :deep(.media-slot) { max-width: 300px; } }
@media (max-width: 700px) { .ai-page__intro { align-items: start; flex-direction: column; }.ai-workspace { grid-template-columns: 1fr; }.ai-sessions, .ai-conversation { min-height: auto; }.ai-sessions { max-height: 290px; }.ai-reference { grid-column: auto; } }
</style>
