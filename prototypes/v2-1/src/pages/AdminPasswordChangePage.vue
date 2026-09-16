<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
const saved = ref(false)
</script>

<template><div class="prototype-page"><div class="content-width"><div class="page-intro"><p class="eyebrow">SECURITY FLOW</p><h1>首次登录，先更新密码。</h1><p>安全流程骨架：修改成功后返回管理端登录，旧会话按正式策略处理。</p></div><section class="panel security-panel"><div class="notice">管理员账号需要先完成密码更新，才能继续访问工作台。</div><div class="form-grid"><div class="field field--full"><label for="admin-old-password">当前密码</label><input id="admin-old-password" class="input" type="password" /></div><div class="field"><label for="admin-new-password">新密码</label><input id="admin-new-password" class="input" type="password" placeholder="至少 8 位，含字母与数字" /></div><div class="field"><label for="admin-confirm-password">确认新密码</label><input id="admin-confirm-password" class="input" type="password" /></div></div><div class="button-row security-actions"><RouterLink class="btn" to="/admin/login">返回登录</RouterLink><button class="btn btn--primary" @click="saved = true">{{ saved ? '已更新示意' : '更新密码' }}</button></div></section></div></div></template>

<style scoped>.security-panel { max-width: 700px; margin: 15px auto; }.security-actions { justify-content: end; margin-top: 28px; }</style>
