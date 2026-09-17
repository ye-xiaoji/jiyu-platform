<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { catalog } from '../data/fullContent'
import { useListFade } from '../composables/motion'
const filter = ref('全部')
const sort = ref('推荐优先')
const page = ref(1)
const { phase, tick, switchList } = useListFade()
const categories = ['全部', '协作与工业机器人本体', '移动机器人与底盘', '末端执行器', '减速器与传动', '电机与驱动器', '运动控制与控制器', '传感器与视觉', '嵌入式计算与开发板', '教育与科研套件', '工具与耗材', '无人机与特种机器人']
const categoryMap: Record<string, string> = { 机械臂: '协作与工业机器人本体', 视觉: '传感器与视觉', 控制: '运动控制与控制器', 传感: '传感器与视觉', 软件: '嵌入式计算与开发板', '末端执行器': '末端执行器' }
const visibleProducts = computed(() => {
  const filtered = filter.value === '全部' ? catalog : catalog.filter((item) => categoryMap[item.category] === filter.value)
  if (sort.value === '价格从低到高') return [...filtered].sort((a, b) => Number(a.price.replace(/\D/g, '')) - Number(b.price.replace(/\D/g, '')))
  if (sort.value === '最新上架') return [...filtered].reverse()
  return [...filtered].sort((a, b) => Number(b.recommended) - Number(a.recommended))
})

function changeFilter(value: string) {
  void switchList(() => {
    filter.value = value
    page.value = 1
  })
}

function changePage(value: number) {
  void switchList(() => {
    page.value = value
  })
}
</script>

<template><div class="prototype-page"><div class="page-intro content-width"><p class="eyebrow">THE CATALOG</p><h1>为下一次实验，<br />准备合适的工具。</h1><p>从本体、控制器到传感器与耗材，按工程场景找到下一件可验证的工具，覆盖从基础部件到整机搭配的选型路径。</p></div><div class="content-width"><div class="mall-toolbar panel"><div class="toolbar__tools"><button v-for="item in categories" :key="item" class="tab" :class="{ 'tab--active': filter === item, 'tab--all': item === '全部' }" type="button" @click="changeFilter(item)">{{ item }}</button></div><label class="sort-select">排序<select v-model="sort" class="select"><option>推荐优先</option><option>最新上架</option><option>价格从低到高</option></select></label></div><div :class="{ 'motion-list--out': phase === 'out', 'motion-list--enter': phase === 'idle' }" :key="tick" class="catalog-grid"><article v-for="(product, index) in visibleProducts" :key="product.id" class="info-card catalog-card"><RouterLink :to="`/products/${product.id}`"><MediaSlot :slot="`mall-card-${(index % 6) + 1}`" ratio="4:3" label="商品卡" /></RouterLink><div class="catalog-card__body"><div class="card-topline"><span class="tag" :class="{ 'tag--dark': product.recommended }">{{ product.recommended ? '推荐' : categoryMap[product.category] }}</span><span class="meta">{{ product.stock }}</span></div><h2>{{ product.name }}</h2><p>{{ categoryMap[product.category] }} · 适合实验室与小型工作站</p><strong>{{ product.price }}</strong><RouterLink class="card-link" :to="`/products/${product.id}`">查看详情 <IconSlot name="arrow" :size="15" /></RouterLink></div></article></div><div v-if="!visibleProducts.length" class="empty-state"><strong>这个领域暂时没有匹配商品</strong><p>换一个机器人部件分类继续浏览。</p></div><div class="pagination"><button class="page-dot" :class="{ 'page-dot--active': page === 1 }" type="button" @click="changePage(1)">1</button><button class="page-dot" :class="{ 'page-dot--active': page === 2 }" type="button" @click="changePage(2)">2</button><button class="page-dot" type="button" disabled aria-label="下一页">→</button></div></div></div></template>

<style scoped>.mall-toolbar { display: flex; justify-content: space-between; align-items: center; gap: 18px; padding: 12px 16px; }.sort-select { display: flex; align-items: center; gap: 8px; color: var(--color-muted); font-size: 12px; }.sort-select .select { width: 150px; min-height: 34px; }.catalog-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-top: 18px; }.catalog-card { overflow: hidden; padding: 0; }.catalog-card :deep(.media-slot) { min-height: 0; border: 0; border-radius: 0; }.catalog-card__body { padding: 18px; }.card-topline { display: flex; justify-content: space-between; align-items: center; }.catalog-card h2 { margin: 13px 0 5px; color: var(--color-brand-dark); font-size: 17px; }.catalog-card p { margin: 0 0 15px; color: var(--color-muted); font-size: 12px; }.catalog-card strong { color: var(--color-brand-dark); font-size: 19px; }.card-link { display: flex; align-items: center; gap: 5px; margin-top: 17px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 760px) { .mall-toolbar { align-items: start; flex-direction: column; }.catalog-grid { grid-template-columns: 1fr 1fr; } }@media (max-width: 520px) { .catalog-grid { grid-template-columns: 1fr; } }</style>
