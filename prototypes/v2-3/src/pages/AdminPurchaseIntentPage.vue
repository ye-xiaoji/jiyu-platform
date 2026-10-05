<script setup lang="ts">
import { computed, ref } from 'vue'
import AdminShell from '../components/AdminShell.vue'
import { intentRows } from '../data/fullContent'

const status = ref('全部状态')
const type = ref('全部类型')
const keyword = ref('')
const filteredRows = computed(() => intentRows.filter((row) => {
  const matchesStatus = status.value === '全部状态' || row.status === status.value
  const matchesType = type.value === '全部类型' || row.type === type.value
  const term = keyword.value.trim().toLowerCase()
  const matchesKeyword = !term || row.product.toLowerCase().includes(term)
  return matchesStatus && matchesType && matchesKeyword
}))
</script>

<template><AdminShell eyebrow="LEADS / PURCHASE INTENT" title="购买意愿"><template #actions><button class="btn" type="button" disabled>导出线索（接口待接入）</button></template><div class="toolbar"><div class="toolbar__tools"><select v-model="status" class="select status-select"><option>全部状态</option><option>待跟进</option><option>已联系</option><option>已关闭</option><option>已撤回</option></select><select v-model="type" class="select type-select"><option>全部类型</option><option>咨询</option><option>采购</option></select><input v-model="keyword" class="input search-input" placeholder="搜索商品" /></div><span class="meta">匹配 {{ filteredRows.length }} / 共 {{ intentRows.length }} 条演示线索</span></div><div class="table-wrap"><table class="data-table"><thead><tr><th>商品</th><th>类型</th><th>提交人</th><th>状态</th><th>提交时间</th><th>动作</th></tr></thead><tbody><tr v-for="row in filteredRows" :key="row.product"><td><strong>{{ row.product }}</strong></td><td>{{ row.type }}</td><td>{{ row.user }}</td><td><span class="status" :class="{ 'status--muted': row.status === '已关闭' }">{{ row.status }}</span></td><td>{{ row.time }}</td><td><select class="select action-select" disabled aria-label="更新状态（接口待接入）"><option>更新状态（接口待接入）</option><option>已联系</option><option>已关闭</option></select></td></tr><tr v-if="!filteredRows.length"><td colspan="6" class="table-empty">没有匹配的购买意愿。</td></tr></tbody></table></div><div class="pagination"><button class="page-dot page-dot--active" type="button" disabled>1</button><button class="page-dot" type="button" disabled>2</button></div></AdminShell></template>

<style scoped>.status-select { width: 130px; min-height: 36px; }.type-select { width: 110px; min-height: 36px; }.search-input { width: 190px; min-height: 36px; }.action-select { width: 100px; min-height: 32px; font-size: 11px; }.table-empty { padding: 34px 15px; color: var(--color-muted); text-align: center; }
</style>
