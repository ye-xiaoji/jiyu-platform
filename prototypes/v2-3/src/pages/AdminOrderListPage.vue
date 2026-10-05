<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AdminShell from '../components/AdminShell.vue'

const status = ref('全部状态')
const keyword = ref('')
const rows = [{ no: 'JY20260916001', buyer: '演示用户一', item: 'RoboArm M2 协作机械臂', amount: '¥ 8,680', state: '待付款', time: '09:42' }, { no: 'JY20260915007', buyer: '演示用户二', item: 'Vision Core 视觉套件', amount: '¥ 1,299', state: '待发货', time: '昨天' }, { no: 'JY20260914012', buyer: '演示用户一', item: 'Drive X2 运动控制器', amount: '¥ 2,480', state: '已完成', time: '09-14' }]
const filteredRows = computed(() => rows.filter((row) => {
  const matchesStatus = status.value === '全部状态' || row.state === status.value
  const term = keyword.value.trim().toLowerCase()
  const matchesKeyword = !term || `${row.no} ${row.buyer}`.toLowerCase().includes(term)
  return matchesStatus && matchesKeyword
}))
</script>

<template><AdminShell eyebrow="ORDERS / FULFILLMENT" title="订单管理"><template #actions><button class="btn" type="button" disabled>导出列表（接口待接入）</button></template><div class="toolbar"><div class="toolbar__tools"><select v-model="status" class="select status-select"><option>全部状态</option><option>待付款</option><option>待发货</option><option>已完成</option></select><input v-model="keyword" class="input search-input" placeholder="订单号 / 用户" /></div><span class="meta">匹配 {{ filteredRows.length }} / 共 {{ rows.length }} 条演示订单</span></div><div class="table-wrap"><table class="data-table"><thead><tr><th>订单号</th><th>买家</th><th>商品</th><th>金额</th><th>状态</th><th>下单时间</th><th>操作</th></tr></thead><tbody><tr v-for="row in filteredRows" :key="row.no"><td><strong>{{ row.no }}</strong></td><td>{{ row.buyer }}</td><td>{{ row.item }}</td><td>{{ row.amount }}</td><td><span class="status" :class="{ 'status--muted': row.state === '已完成' }">{{ row.state }}</span></td><td>{{ row.time }}</td><td><RouterLink class="card-link" to="/admin/orders/1">查看</RouterLink></td></tr><tr v-if="!filteredRows.length"><td colspan="7" class="table-empty">没有匹配订单，请调整状态或关键词。</td></tr></tbody></table></div><div class="pagination"><button class="page-dot page-dot--active" type="button" disabled>1</button><button class="page-dot" type="button" disabled>2</button><button class="page-dot" type="button" disabled>3</button></div></AdminShell></template>

<style scoped>.status-select { width: 130px; min-height: 36px; }.search-input { width: 230px; min-height: 36px; }.table-empty { padding: 34px 15px; color: var(--color-muted); text-align: center; }
</style>
