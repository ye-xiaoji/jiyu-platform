<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { catalog } from '../data/fullContent'
import { catalogFilters, secondaryFilters } from '../data/catalogTaxonomy'
import { useListFade } from '../composables/motion'
const primary = ref('全部')
const secondary = ref('全部')
const sort = ref('推荐优先')
const page = ref(1)
const { phase, tick, switchList } = useListFade()
// 一级选中后才有二级；二级只在选中一级的前提下生效，避免出现"全部·工业生产"这种无意义组合。
const subFilters = computed(() => (primary.value === '全部' ? [] : secondaryFilters(primary.value)))
const visibleProducts = computed(() => {
  let filtered = catalog
  if (primary.value !== '全部') filtered = filtered.filter((item) => item.primary === primary.value)
  if (primary.value !== '全部' && secondary.value !== '全部') filtered = filtered.filter((item) => item.secondary === secondary.value)
  if (sort.value === '价格从低到高') return [...filtered].sort((a, b) => Number(a.price.replace(/\D/g, '')) - Number(b.price.replace(/\D/g, '')))
  if (sort.value === '最新上架') return [...filtered].reverse()
  return [...filtered].sort((a, b) => Number(b.recommended) - Number(a.recommended))
})
const scopeLabel = computed(() => (primary.value === '全部' ? '全部商品' : secondary.value === '全部' ? primary.value : `${primary.value} · ${secondary.value}`))

function changePrimary(value: string) {
  void switchList(() => {
    primary.value = value
    secondary.value = '全部'
    page.value = 1
  })
}

function changeSecondary(value: string) {
  void switchList(() => {
    secondary.value = value
    page.value = 1
  })
}

function resetFilters() {
  void switchList(() => {
    primary.value = '全部'
    secondary.value = '全部'
    page.value = 1
  })
}

function changePage(value: number) {
  void switchList(() => {
    page.value = value
  })
}
</script>

<template><div class="prototype-page"><div class="page-intro content-width"><p class="eyebrow">THE CATALOG</p><h1>为下一次实验，<br />准备合适的工具。</h1><p>先按整机、仿生、部件、单功能设备四类收窄范围，再进到具体部件，找到下一件可验证的工具。</p></div><div class="content-width"><div class="mall-toolbar panel"><div class="toolbar__tools"><button v-for="item in catalogFilters" :key="item" class="tab" :class="{ 'tab--active': primary === item, 'tab--all': item === '全部' }" type="button" @click="changePrimary(item)">{{ item }}</button></div><label class="sort-select">排序<select v-model="sort" class="select"><option>推荐优先</option><option>最新上架</option><option>价格从低到高</option></select></label></div><div v-if="primary !== '全部'" class="catalog-subfilter"><span class="catalog-subfilter__crumb">全部 / {{ primary }}</span><div class="subtab-row"><button v-for="item in subFilters" :key="item" class="subtab" :class="{ 'subtab--active': secondary === item, 'subtab--all': item === '全部' }" type="button" @click="changeSecondary(item)">{{ item }}</button></div></div><p class="catalog-scope">当前范围：<strong>{{ scopeLabel }}</strong> · {{ visibleProducts.length }} 件</p><div :class="{ 'motion-list--out': phase === 'out', 'motion-list--enter': phase === 'idle' }" :key="tick" class="catalog-grid"><article v-for="(product, index) in visibleProducts" :key="product.id" class="info-card catalog-card"><RouterLink :to="`/products/${product.id}`"><MediaSlot :slot="`mall-card-${(index % 6) + 1}`" ratio="4:3" label="商品卡" /></RouterLink><div class="catalog-card__body"><div class="card-topline"><span class="tag" :class="{ 'tag--dark': product.recommended }">{{ product.recommended ? '推荐' : product.primary }}</span><span v-if="product.demo" class="tag tag--demo">演示数据</span><span class="meta">{{ product.stock }}</span></div><h2>{{ product.name }}</h2><p>{{ product.primary }} · {{ product.secondary }}<template v-if="product.demo"> · 所有者批准的演示数据</template></p><strong>{{ product.price }}</strong><RouterLink class="card-link" :to="`/products/${product.id}`">查看详情 <IconSlot name="arrow" :size="15" /></RouterLink></div></article></div><div v-if="!visibleProducts.length" class="empty-state"><strong>这一类还在补货</strong><p>先看看别的？换个类目接着逛，或者把场景交给 AI，让它先推一件。</p><div class="button-row"><button class="btn btn--primary" type="button" @click="resetFilters">看看全部商品</button><RouterLink class="btn btn--quiet" to="/ai">问 AI 该配什么</RouterLink></div></div><div class="pagination"><button class="page-dot" :class="{ 'page-dot--active': page === 1 }" type="button" @click="changePage(1)">1</button><button class="page-dot" :class="{ 'page-dot--active': page === 2 }" type="button" @click="changePage(2)">2</button><button class="page-dot" type="button" disabled aria-label="下一页">→</button></div></div></div></template>

<style scoped>.mall-toolbar { display: flex; justify-content: space-between; align-items: center; gap: 18px; padding: 12px 16px; }.sort-select { display: flex; align-items: center; gap: 8px; color: var(--color-muted); font-size: 12px; }.sort-select .select { width: 150px; min-height: 34px; }.catalog-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-top: 18px; }.catalog-card { overflow: hidden; padding: 0; }.catalog-card :deep(.media-slot) { min-height: 0; border: 0; border-radius: 0; }.catalog-card__body { padding: 18px; }.card-topline { display: flex; justify-content: space-between; align-items: center; }.catalog-card h2 { margin: 13px 0 5px; color: var(--color-brand-dark); font-size: 17px; }.catalog-card p { margin: 0 0 15px; color: var(--color-muted); font-size: 12px; }.catalog-card strong { color: var(--color-brand-dark); font-size: 19px; }.card-link { display: flex; align-items: center; gap: 5px; margin-top: 17px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 760px) { .mall-toolbar { align-items: start; flex-direction: column; }.catalog-grid { grid-template-columns: 1fr 1fr; } }@media (max-width: 520px) { .catalog-grid { grid-template-columns: 1fr; } }</style>

<style scoped>
/* 2-2d 批次 3：一级选中后在其下方展开二级筛选条（面包屑式）。 */
.catalog-subfilter { display: flex; align-items: center; flex-wrap: wrap; gap: 14px; margin-top: 12px; padding: 12px 16px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface-alt); }
.catalog-subfilter__crumb { color: var(--color-muted); font-size: 11px; letter-spacing: .04em; white-space: nowrap; }
.subtab-row { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.subtab { padding: 7px 12px; border: 1px solid transparent; border-radius: var(--radius-input); color: var(--color-muted); background: transparent; cursor: pointer; font-size: 12px; white-space: nowrap; }
.subtab:hover { border-color: var(--color-border-strong); color: var(--color-brand-dark); }
.subtab--active { border-color: var(--color-brand); color: var(--color-brand-dark); background: var(--color-brand-soft); font-weight: 800; }
/* 二级“全部”刻意换一条通道：一级是实心深色胶囊（999px、白字），二级是浅牌面小方片（8px、描边、深字）。 */
.subtab--all { border-color: var(--color-border-strong); color: var(--color-brand-dark); background: var(--color-surface); font-weight: 800; }
.subtab--all.subtab--active { border-color: var(--color-brand-dark); color: var(--color-brand-dark); background: var(--color-surface); }
.catalog-scope { margin: 16px 0 0; color: var(--color-muted); font-size: 12px; }
.catalog-scope strong { color: var(--color-brand-dark); }
.tag--demo { color: var(--color-brand-dark); background: var(--color-brand-soft); }
</style>
