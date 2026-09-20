<script setup lang="ts">
import { RouterLink } from 'vue-router'
import IconSlot from './IconSlot.vue'
defineProps<{ eyebrow: string; title: string }>()
</script>

<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <span class="admin-sidebar__label">OPERATIONS</span>
      <RouterLink to="/admin/"><IconSlot name="home" :size="17" /> 工作台</RouterLink>
      <RouterLink to="/admin/products"><IconSlot name="package" :size="17" /> 商品管理</RouterLink>
      <RouterLink to="/admin/orders"><IconSlot name="cart" :size="17" /> 订单管理</RouterLink>
      <RouterLink to="/admin/content"><IconSlot name="comment" :size="17" /> 内容管理</RouterLink>
      <RouterLink to="/admin/purchase-intents"><IconSlot name="shield" :size="17" /> 购买意愿</RouterLink>
      <RouterLink to="/admin/users"><IconSlot name="user" :size="17" /> 用户管理</RouterLink>
      <RouterLink to="/admin/ai"><IconSlot name="chart" :size="17" /> AI 助手</RouterLink>
      <RouterLink to="/admin/media"><IconSlot name="upload" :size="17" /> 文件管理</RouterLink>
      <RouterLink to="/admin/change-password"><IconSlot name="shield" :size="17" /> 安全设置</RouterLink>
      <span class="admin-sidebar__foot"><b>机域运营后台</b><br />ROBOTICS &amp; AI COMMUNITY</span>
    </aside>
    <main class="admin-main">
      <header class="admin-header"><div><p class="eyebrow">{{ eyebrow }}</p><h1>{{ title }}</h1></div><slot name="actions" /></header>
      <slot />
    </main>
  </div>
</template>
