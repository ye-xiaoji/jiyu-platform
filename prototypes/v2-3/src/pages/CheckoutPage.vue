<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import MediaSlot from '../components/MediaSlot.vue'
import { commerceSlotMedia, orderItemMedia } from '../data/commerceMedia'
import { orderItems } from '../data/fullContent'

type CheckoutField = 'name' | 'phone' | 'address' | 'payment'
const name = ref('')
const phone = ref('')
const address = ref('')
const payment = ref('')
const submitted = ref(false)
const errors = ref<Partial<Record<CheckoutField, string>>>({})
const payments = [
  { value: 'project', title: '到店 / 项目对接确认', note: '适合需要先沟通部署条件的采购。' },
  { value: 'online', title: '模拟在线支付', note: '仅演示支付方式选择，不产生真实扣款。' },
]

function validate() {
  const nextErrors: Partial<Record<CheckoutField, string>> = {}
  if (!name.value.trim()) nextErrors.name = '请输入联系人'
  if (!phone.value.trim()) nextErrors.phone = '请输入联系电话'
  if (!address.value.trim()) nextErrors.address = '请输入收货地址'
  if (!payment.value) nextErrors.payment = '请选择支付方式'
  errors.value = nextErrors
  return Object.keys(nextErrors).length === 0
}

function submitOrder() {
  submitted.value = validate()
}
</script>

<template><div class="prototype-page"><div class="page-intro content-width"><p class="eyebrow">CHECKOUT</p><h1>把工具带回工作台。</h1><p>结算信息仅用于原型展示，提交不会产生真实订单。</p></div><div class="content-width checkout-layout"><section class="panel"><div class="section-title"><div><h2>配送与联系人</h2><p>填写一个方便联系你的方式</p></div><span class="tag">安全结算</span></div><div class="form-grid"><div class="field"><label for="checkout-name">联系人</label><input id="checkout-name" v-model="name" class="input" placeholder="项目联系人" required /><small v-if="errors.name" class="field-error" role="alert">{{ errors.name }}</small></div><div class="field"><label for="checkout-phone">联系电话</label><input id="checkout-phone" v-model="phone" class="input" placeholder="手机或座机" required /><small v-if="errors.phone" class="field-error" role="alert">{{ errors.phone }}</small></div><div class="field field--full"><label for="checkout-address">收货地址</label><input id="checkout-address" v-model="address" class="input" placeholder="省 / 市 / 区 / 详细地址" required /><small v-if="errors.address" class="field-error" role="alert">{{ errors.address }}</small></div></div><fieldset class="payment-fieldset"><legend>支付方式</legend><label v-for="option in payments" :key="option.value" class="payment-option"><input v-model="payment" type="radio" name="payment" :value="option.value" /><span><strong>{{ option.title }}</strong><small>{{ option.note }}</small></span></label><small v-if="errors.payment" class="field-error" role="alert">{{ errors.payment }}</small></fieldset><div class="checkout-map"><MediaSlot slot="checkout-map" :src="commerceSlotMedia['checkout-map']" ratio="16:9" label="结算配送示意" /></div><div class="notice">本页为可点击原型：不发起真实支付，仅记录前端提交示意。</div></section><aside class="panel checkout-summary"><p class="eyebrow">ORDER SUMMARY</p><div v-for="item in orderItems" :key="item.name" class="checkout-line"><MediaSlot :slot="item.media" :src="orderItemMedia[item.name]" ratio="1:1" label="结算商品" /><span>{{ item.name }} × {{ item.quantity }}</span><strong>{{ item.name.startsWith('Robo') ? '¥ 8,680' : '¥ 1,360' }}</strong></div><div class="summary-total"><span>应付合计</span><strong>¥ 10,040</strong></div><button class="btn btn--primary" :class="{ 'btn--submitted': submitted }" type="button" @click="submitOrder">{{ submitted ? '原型提交已完成' : '提交订单' }}</button><p v-if="submitted" class="submit-note">仅完成原型交互，不产生真实订单或支付。</p><RouterLink class="back-link" to="/cart">← 返回购物车</RouterLink></aside></div></div></template>

<style scoped>.checkout-layout { display: grid; grid-template-columns: 1fr 320px; gap: 18px; }.checkout-map { margin-top: 24px; }.checkout-map :deep(.media-slot) { min-height: 180px; }.checkout-line { display: grid; grid-template-columns: 42px minmax(0, 1fr) auto; align-items: center; gap: 10px; padding: 12px 0; border-bottom: 1px solid var(--color-border); color: var(--color-muted); font-size: 12px; }.checkout-line :deep(.media-slot) { width: 42px; min-height: 42px; border-radius: 8px; }.checkout-line :deep(.media-slot__badge) { display: none; }.checkout-line span { min-width: 0; }.checkout-line strong { color: var(--color-brand-dark); white-space: nowrap; }.checkout-summary .summary-total { display: flex; justify-content: space-between; margin: 20px 0; padding: 20px 0; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.checkout-summary .summary-total strong { color: var(--color-brand-dark); font-size: 22px; }.checkout-summary .btn { width: 100%; }.back-link { display: block; margin-top: 18px; color: var(--color-brand); font-size: 12px; text-align: center; }
@media (max-width: 800px) { .checkout-layout { grid-template-columns: 1fr; } }.field-error { display: block; margin-top: 6px; color: var(--color-danger); font-size: 11px; }.payment-fieldset { display: grid; gap: 10px; margin: 24px 0 0; padding: 0; border: 0; }.payment-fieldset legend { margin-bottom: 10px; color: var(--color-brand-dark); font-size: 12px; font-weight: 700; }.payment-option { display: grid; grid-template-columns: 18px 1fr; gap: 9px; align-items: start; padding: 13px; border: 1px solid var(--color-border); border-radius: var(--radius-input); background: var(--color-surface); cursor: pointer; }.payment-option:has(input:checked) { border-color: var(--color-brand); background: var(--color-brand-soft); }.payment-option strong, .payment-option small { display: block; }.payment-option strong { color: var(--color-brand-dark); font-size: 13px; }.payment-option small { margin-top: 4px; color: var(--color-muted); font-size: 11px; }.checkout-map { margin-top: 24px; }.submit-note { margin: 9px 0 0; color: var(--color-muted); font-size: 11px; text-align: center; }
</style>
