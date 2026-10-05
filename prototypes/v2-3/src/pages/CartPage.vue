<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { orderItemMedia } from '../data/commerceMedia'
import { orderItems } from '../data/fullContent'
const items = ref(orderItems.map((item) => ({ ...item, selected: true })))
const total = computed(() => items.value.filter((item) => item.selected).reduce((sum, item) => sum + (item.name.startsWith('Robo') ? 8680 : 680) * item.quantity, 0))
const allSelected = computed({ get: () => items.value.length > 0 && items.value.every((item) => item.selected), set: (value: boolean) => items.value.forEach((item) => { item.selected = value }) })

function changeQuantity(item: (typeof items.value)[number], delta: number) {
  item.quantity = Math.max(1, item.quantity + delta)
}

function removeItem(item: (typeof items.value)[number]) {
  items.value = items.value.filter((entry) => entry !== item)
}
</script>

<template><div class="prototype-page"><div class="page-intro content-width"><p class="eyebrow">YOUR CART</p><h1>购物车</h1><p>确认你要带入下一次实验的工具。</p></div><div class="content-width cart-layout"><section class="panel cart-panel"><div class="cart-heading"><label><input v-model="allSelected" type="checkbox" /> 全选</label><span class="meta">{{ items.length }} 件商品</span></div><div class="cart-item" v-for="item in items" :key="item.name"><input v-model="item.selected" type="checkbox" /><MediaSlot :slot="item.media" :src="orderItemMedia[item.name]" ratio="1:1" label="购物车商品" /><div class="cart-item__main"><h2>{{ item.name }}</h2><p>{{ item.spec }}</p><span class="meta">可随时调整数量</span></div><div class="quantity"><button type="button" aria-label="减少数量" @click="changeQuantity(item, -1)">−</button><strong>{{ item.quantity }}</strong><button type="button" aria-label="增加数量" @click="changeQuantity(item, 1)">＋</button></div><strong class="item-price">¥ {{ (item.name.startsWith('Robo') ? 8680 : 680) * item.quantity }}</strong><button class="remove-button" type="button" aria-label="移除商品" @click="removeItem(item)">×</button></div><div v-if="!items.length" class="empty-state"><strong>购物车还是空的</strong><p>去商城挑一件适合你项目的工具吧。</p><RouterLink class="btn btn--primary" to="/mall">去逛商城</RouterLink></div></section><aside class="panel cart-summary"><p class="eyebrow">SUMMARY</p><h2>订单预估</h2><div><span>已选商品</span><strong>{{ items.filter((item) => item.selected).length }} 件</strong></div><div><span>商品小计</span><strong>¥ {{ total.toLocaleString() }}</strong></div><div class="summary-total"><span>合计</span><strong>¥ {{ total.toLocaleString() }}</strong></div><RouterLink class="btn btn--primary" to="/checkout">去结算 <IconSlot name="arrow" :size="16" /></RouterLink></aside></div></div></template>

<style scoped>.cart-layout { display: grid; grid-template-columns: 1fr 320px; gap: 18px; }.cart-heading { display: flex; justify-content: space-between; padding-bottom: 14px; border-bottom: 1px solid var(--color-border); color: var(--color-muted); font-size: 12px; }.cart-item { display: grid; grid-template-columns: 18px 72px minmax(150px, 1fr) 100px 90px 18px; gap: 14px; align-items: center; padding: 17px 0; border-bottom: 1px solid var(--color-border); }.cart-item :deep(.media-slot) { min-height: 72px; border-radius: 8px; }.cart-item :deep(.media-slot__label) { transform: scale(.72); }.cart-item :deep(.media-slot__badge) { display: none; }.cart-item h2 { margin: 0 0 5px; font-size: 15px; }.cart-item p { margin: 0 0 5px; color: var(--color-muted); font-size: 12px; }.quantity { display: flex; justify-content: space-between; align-items: center; gap: 8px; padding: 8px; border: 1px solid var(--color-border-strong); border-radius: 7px; }.quantity button, .remove-button { border: 0; color: var(--color-muted); background: transparent; cursor: pointer; }.item-price { font-size: 13px; font-variant-numeric: tabular-nums; }.cart-summary { height: max-content; }.cart-summary h2 { margin: 5px 0 24px; font-size: 22px; }.cart-summary > div { display: flex; justify-content: space-between; padding: 12px 0; color: var(--color-muted); font-size: 13px; }.cart-summary > div strong { color: var(--color-brand-dark); }.summary-total { margin: 10px 0 18px; padding-top: 18px !important; border-top: 1px solid var(--color-border); font-size: 16px !important; }.summary-total strong { font-size: 22px; }.cart-summary .btn { width: 100%; }
@media (max-width: 800px) { .cart-layout { grid-template-columns: 1fr; }.cart-item { grid-template-columns: 18px 56px 1fr 72px 18px; }.cart-item .item-price { grid-column: 3; }.cart-item .remove-button { grid-column: 5; grid-row: 1; } }</style>
