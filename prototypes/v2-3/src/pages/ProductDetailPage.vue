<script setup lang="ts">
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { commerceSlotMedia } from '../data/commerceMedia'
import { products } from '../data/content'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'

const product = products[0]
const activeTab = ref('detail')
const selected = ref<Record<string, string>>({ 行程: '500 mm', 负载: '5 kg', 接口: 'EtherCAT' })
const skuOptions = [
  { group: '行程', options: [{ label: '300 mm', available: true }, { label: '500 mm', available: true }, { label: '700 mm', available: false }] },
  { group: '负载', options: [{ label: '3 kg', available: true }, { label: '5 kg', available: true }, { label: '10 kg', available: false }] },
  { group: '接口', options: [{ label: 'EtherCAT', available: true }, { label: 'CANopen', available: true }] },
]
const selectedSku = computed(() => `${selected.value.行程} · ${selected.value.负载} · ${selected.value.接口}`)
const displayPrice = computed(() => selected.value.负载 === '3 kg' ? '¥ 7,980' : '¥ 8,680')
const quantity = ref(1)
const favorite = ref(false)
const cartAdded = ref(false)

function isSelected(group: string, option: string) {
  return selected.value[group] === option
}

function chooseSku(group: string, option: string) {
  selected.value[group] = option
}

function openAi() {
  window.dispatchEvent(new CustomEvent('ai-open'))
}

function changeQuantity(delta: number) {
  quantity.value = Math.max(1, quantity.value + delta)
}

function addToCart() {
  cartAdded.value = true
}
</script>

<template>
  <div class="product-page">
    <div class="breadcrumbs">商城 <span>/</span> 机械臂 <span>/</span> {{ product.name }}</div>
    <section class="product-layout section-pad">
      <div class="product-gallery"><MediaSlot slot="product-hero" :src="commerceSlotMedia['product-hero']" ratio="4:3" label="商品主图" /><div class="thumb-row"><MediaSlot slot="product-detail-1" :src="commerceSlotMedia['product-detail-1']" ratio="1:1" label="细节图 1" /><MediaSlot slot="product-detail-2" :src="commerceSlotMedia['product-detail-2']" ratio="1:1" label="细节图 2" /></div></div>
      <div class="product-info"><div class="tag-row"><span class="tag tag--recommended">推荐</span><span class="tag">{{ product.category }}</span></div><h1>{{ product.name }}</h1><p class="subtitle">{{ product.subtitle }}</p><div class="price">{{ displayPrice }}</div><div class="buy-panel"><div class="stock"><span class="stock-dot"></span>{{ product.stock }} <span>· 支持 7 天无理由退换</span></div><div class="buy-row"><div class="quantity"><button type="button" aria-label="减少数量" @click="changeQuantity(-1)">−</button><strong>{{ quantity }}</strong><button type="button" aria-label="增加数量" @click="changeQuantity(1)">＋</button></div><button class="button button--primary" type="button" @click="addToCart">{{ cartAdded ? '已加入购物车' : '加入购物车' }} <IconSlot name="package" :size="17" /></button><button class="icon-button" type="button" :class="{ 'icon-button--active': favorite }" aria-label="收藏商品" @click="favorite = !favorite">{{ favorite ? '♥' : '♡' }}</button><RouterLink v-if="cartAdded" class="card-link" to="/cart">去购物车</RouterLink></div></div><div class="consult-card"><div><span class="ai-label"><IconSlot name="robot" :size="16" /> 技术咨询</span><h3>不确定它是否适合你的项目？</h3><p>把你的场景交给 AI 助手，先聊聊接口、尺寸和使用方式。</p></div><button class="consult-button" type="button" @click="openAi">开始咨询 <IconSlot name="arrow" :size="16" /></button></div></div>
    </section>
    <section class="detail-tabs section-pad"><div class="detail-tabbar"><button class="tab" :class="{ 'tab--active': activeTab === 'detail' }" type="button" @click="activeTab = 'detail'">商品详情</button><button class="tab" :class="{ 'tab--active': activeTab === 'spec' }" type="button" @click="activeTab = 'spec'">规格参数</button><button class="tab" :class="{ 'tab--active': activeTab === 'after' }" type="button" @click="activeTab = 'after'">售后说明</button></div><div v-if="activeTab === 'detail'" class="detail-body"><h2>把重复的机械动作交给可靠的伙伴。</h2><p>RoboArm M2 面向实验室和小型工作站设计，保留足够的调试空间，同时把常见的安全边界和状态反馈做成可观察的接口。</p><div class="feature-grid"><div><span>01</span><strong>六轴协作</strong><small>覆盖常见桌面操作空间</small></div><div><span>02</span><strong>快速接入</strong><small>提供清晰的控制与状态接口</small></div><div><span>03</span><strong>可追踪</strong><small>便于记录每一次实验变化</small></div></div></div><div v-else-if="activeTab === 'spec'" class="detail-body"><MediaSlot slot="product-demo-video" :poster-src="commerceSlotMedia['product-hero']" ratio="16:9" label="商品演示视频" /><h2>规格参数</h2><p>在参数区上方预留装配与操作演示视频位，当前使用离线占位。</p><div class="sku-panel"><div v-for="group in skuOptions" :key="group.group" class="sku-group"><strong>{{ group.group }}</strong><div><button v-for="option in group.options" :key="option.label" class="sku-option" :class="{ 'sku-option--selected': isSelected(group.group, option.label) }" :disabled="!option.available" type="button" @click="chooseSku(group.group, option.label)">{{ option.label }}<small v-if="!option.available">缺货</small></button></div></div><div class="sku-summary"><span>已选规格：{{ selectedSku }}</span><strong>{{ displayPrice }}</strong><small>库存档位：充足（不展示具体数字）</small></div></div></div><div v-else class="detail-body"><h2>售后说明</h2><p>提供 7 天无理由退换与一年有限保修。安装、调试和接口接入问题可在技术社区继续讨论。</p></div></section>
  </div>
</template>

<style scoped>
.product-page { padding-bottom: 100px; }.section-pad { padding-right: clamp(20px, 7vw, 96px); padding-left: clamp(20px, 7vw, 96px); }.breadcrumbs { padding: 30px clamp(20px, 7vw, 96px) 14px; color: var(--color-muted); font-size: 12px; }.breadcrumbs span { margin: 0 8px; color: var(--color-border-strong); }.product-layout { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(340px, .95fr); gap: clamp(34px, 7vw, 94px); padding-top: 18px; }.thumb-row { display: grid; grid-template-columns: repeat(2, 100px); gap: 10px; width: 220px; margin-top: 12px; }.thumb-row :deep(.media-slot) { min-height: 0; border-radius: 8px; }.product-info { padding-top: 9px; }.tag-row { display: flex; gap: 8px; }.tag { display: inline-flex; align-items: center; padding: 6px 9px; border-radius: 999px; color: var(--color-brand); background: var(--color-brand-soft); font-size: 11px; font-weight: 800; }.tag--recommended { color: #fff; background: var(--color-brand); }.product-info h1 { margin: 22px 0 8px; color: var(--color-brand-dark); font-size: clamp(30px, 4vw, 48px); line-height: 1.08; letter-spacing: -.05em; }.subtitle { margin: 0; color: var(--color-muted); }.price { margin: 28px 0; color: var(--color-brand-dark); font-size: 30px; font-weight: 800; }.buy-panel { padding: 18px 0; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.stock { color: var(--color-success); font-size: 13px; }.stock span:last-child { color: var(--color-muted); }.stock-dot { display: inline-block; width: 7px; height: 7px; margin-right: 5px; border-radius: 50%; background: var(--color-success); }.buy-row { display: flex; gap: 9px; align-items: center; margin-top: 18px; }.quantity { display: flex; align-items: center; gap: 15px; min-height: 42px; padding: 0 9px; border: 1px solid var(--color-border-strong); border-radius: var(--radius-input); }.quantity button, .icon-button { border: 0; background: transparent; cursor: pointer; }.button { display: inline-flex; align-items: center; gap: 8px; min-height: 42px; padding: 0 16px; border: 0; border-radius: var(--radius-input); cursor: pointer; }.button--primary { color: #fff; background: var(--color-brand); }.icon-button { width: 42px; height: 42px; border: 1px solid var(--color-border-strong); border-radius: var(--radius-input); color: var(--color-brand); font-size: 22px; }.consult-card { display: flex; justify-content: space-between; gap: 18px; margin-top: 30px; padding: 18px; background: var(--color-ai-soft); border: 1px solid color-mix(in srgb, var(--color-ai) 22%, transparent); border-radius: var(--radius-card); }.ai-label { display: inline-flex; align-items: center; gap: 5px; color: var(--color-ai); font-size: 11px; font-weight: 800; }.consult-card h3 { margin: 10px 0 5px; font-size: 15px; }.consult-card p { margin: 0; color: var(--color-muted); font-size: 12px; line-height: 1.6; }.consult-button { align-self: center; display: inline-flex; align-items: center; gap: 5px; flex: 0 0 auto; color: var(--color-ai); border: 0; background: transparent; font-size: 12px; cursor: pointer; }.detail-tabs { margin-top: 86px; }.tab { padding: 0 0 14px; margin-right: 28px; border: 0; border-bottom: 2px solid transparent; color: var(--color-muted); background: transparent; cursor: pointer; }.tab--active { color: var(--color-brand-dark); border-color: var(--color-brand); font-weight: 800; }.detail-body { max-width: 760px; padding-top: 38px; border-top: 1px solid var(--color-border); }.detail-body h2 { margin: 0 0 12px; color: var(--color-brand-dark); font-size: 27px; }.detail-body p { color: var(--color-muted); line-height: 1.8; }.feature-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 1px; margin-top: 34px; background: var(--color-border); }.feature-grid div { display: grid; gap: 8px; min-height: 110px; padding: 16px; background: var(--color-surface); }.feature-grid span { color: var(--color-brand); font-size: 11px; font-weight: 800; }.feature-grid strong { font-size: 15px; }.feature-grid small { color: var(--color-muted); }
.detail-tabbar { display: flex; gap: 24px; border-bottom: 1px solid var(--color-border); }.sku-panel { display: grid; gap: 18px; margin-top: 24px; padding: 18px; background: var(--color-surface-alt); border: 1px solid var(--color-border); border-radius: var(--radius-card); }.sku-group { display: grid; grid-template-columns: 56px 1fr; gap: 12px; align-items: center; }.sku-group > strong { color: var(--color-brand-dark); font-size: 12px; }.sku-group > div { display: flex; flex-wrap: wrap; gap: 8px; }.sku-option { display: inline-flex; gap: 6px; padding: 8px 10px; border: 1px solid var(--color-border-strong); border-radius: var(--radius-input); color: var(--color-brand-dark); background: var(--color-surface); cursor: pointer; font-size: 12px; }.sku-option--selected { border-color: var(--color-brand); color: var(--color-brand-dark); background: var(--color-brand-soft); }.sku-option:disabled { cursor: not-allowed; color: var(--color-muted); background: var(--color-surface-alt); opacity: .6; }.sku-option small { color: var(--color-danger); }.sku-summary { display: grid; gap: 6px; padding-top: 15px; border-top: 1px solid var(--color-border); color: var(--color-muted); font-size: 12px; }.sku-summary strong { color: var(--color-brand-dark); font-size: 20px; }.sku-summary small { color: var(--color-success); }.detail-body > :deep(.media-slot) { max-width: 640px; margin-bottom: 24px; }.thumb-row :deep(.media-slot__label b) { font-size: 12px; }.thumb-row :deep(.media-slot__label small) { font-size: 8px; }.thumb-row :deep(.media-slot__badge) { display: none; }
@media (max-width: 760px) { .product-layout { grid-template-columns: 1fr; }.consult-card { align-items: start; flex-direction: column; }.feature-grid { grid-template-columns: 1fr; } }
</style>
