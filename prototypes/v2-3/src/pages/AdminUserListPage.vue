<script setup lang="ts">
import { computed, ref } from 'vue'
import AdminShell from '../components/AdminShell.vue'
import { adminUsers } from '../data/fullContent'

const status = ref('全部状态')
const keyword = ref('')
const filteredUsers = computed(() => adminUsers.filter((user) => {
  const matchesStatus = status.value === '全部状态' || user.status === status.value
  const term = keyword.value.trim().toLowerCase()
  const matchesKeyword = !term || `${user.name} ${user.username}`.toLowerCase().includes(term)
  return matchesStatus && matchesKeyword
}))
</script>

<template>
  <AdminShell eyebrow="PEOPLE / USERS" title="用户管理">
    <template #actions><span class="meta">仅展示账号状态，不提供删除</span></template>
    <div class="toolbar">
      <div class="toolbar__tools">
        <select v-model="status" class="select user-status-select" aria-label="按状态筛选">
          <option>全部状态</option><option>正常</option><option>已禁用</option>
        </select>
        <input v-model="keyword" class="input user-search" placeholder="搜索用户名 / 昵称" aria-label="搜索用户名或昵称" />
      </div>
      <span class="meta">匹配 {{ filteredUsers.length }} / 共 {{ adminUsers.length }} 位演示用户</span>
    </div>
    <div class="table-wrap">
      <table class="data-table">
        <thead><tr><th>用户</th><th>角色</th><th>状态</th><th>邮箱验证</th><th>注册时间</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="user in filteredUsers" :key="user.username">
            <td><strong>{{ user.name }}</strong><br /><span class="meta">{{ user.username }}</span></td>
            <td>{{ user.role }}</td>
            <td><span class="status">{{ user.status }}</span></td>
            <td><span class="tag">已验证</span></td>
            <td>{{ user.joined }}</td>
            <td><button class="btn" type="button" :disabled="user.role === 'ADMIN'">{{ user.role === 'ADMIN' ? '管理员不可禁用' : '禁用账号' }}</button></td>
          </tr>
          <tr v-if="!filteredUsers.length"><td colspan="6" class="table-empty">没有匹配的用户。</td></tr>
        </tbody>
      </table>
    </div>
    <div class="pagination"><button class="page-dot page-dot--active" type="button" disabled>1</button><button class="page-dot" type="button" disabled>2</button></div>
  </AdminShell>
</template>

<style scoped>
.user-status-select { width: 130px; min-height: 36px; }.user-search { width: 230px; min-height: 36px; }
.data-table .btn { min-height: 32px; padding: 0 10px; font-size: 11px; }.data-table .btn:disabled { cursor: not-allowed; opacity: .5; }
.table-empty { padding: 34px 15px; color: var(--color-muted); text-align: center; }
</style>
