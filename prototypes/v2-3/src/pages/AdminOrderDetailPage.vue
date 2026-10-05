<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AdminShell from '../components/AdminShell.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { commerceSlotMedia } from '../data/commerceMedia'
</script>

<template><AdminShell eyebrow="ORDERS / DETAIL" title="订单详情"><template #actions><RouterLink class="btn" to="/admin/orders">← 返回列表</RouterLink></template><div class="admin-detail-grid"><section class="panel"><div class="section-title"><div><h2>JY20260916001</h2><p>演示用户一 · 2026-09-16 09:42</p></div><span class="tag">待付款</span></div><div class="timeline"><div class="timeline-item"><span class="timeline-dot"></span><div><h3>待付款</h3><p>等待用户完成模拟支付</p></div></div><div class="timeline-item"><span class="timeline-dot"></span><div><h3>订单已创建</h3><p>库存扣减与商品快照已完成</p></div></div><div class="timeline-item"><span class="timeline-dot"></span><div><h3>后续履约</h3><p>支付成功后可进入发货流程</p></div></div></div></section><aside class="panel"><p class="eyebrow">SNAPSHOT</p><div class="admin-snapshot"><MediaSlot slot="product-hero" :src="commerceSlotMedia['product-hero']" ratio="1:1" label="订单商品快照" /><div><h3>RoboArm M2 协作机械臂</h3><p>标准版 × 1</p><strong>¥ 8,680</strong></div></div><div class="button-row admin-actions"><button class="btn btn--primary" type="button" disabled>标记已发货（接口待接入）</button><button class="btn" type="button" disabled>取消订单（接口待接入）</button></div></aside></div></AdminShell></template>

<style scoped>.admin-detail-grid { display: grid; grid-template-columns: 1fr 360px; gap: 18px; }.admin-snapshot { display: grid; grid-template-columns: 80px 1fr; gap: 13px; align-items: center; }.admin-snapshot :deep(.media-slot) { min-height: 80px; border-radius: 8px; }.admin-snapshot :deep(.media-slot__badge) { display: none; }.admin-snapshot h3 { margin: 0 0 6px; font-size: 14px; }.admin-snapshot p { margin: 0 0 7px; color: var(--color-muted); font-size: 12px; }.admin-actions { margin-top: 28px; }
@media (max-width: 760px) { .admin-detail-grid { grid-template-columns: 1fr; } }</style>
