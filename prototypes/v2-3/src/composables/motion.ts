import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

export const prefersReducedMotion = () =>
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches

/**
 * 区块进入视口上浮渐显（任务书 §五）：
 * 位移 14px / 450ms / ease-out / 只播一次 / 同屏 stagger 100ms。
 * reduce 场景由 motion.css 关闭位移，只保留透明度；此处直接置终态。
 * 在 App.vue 挂载一次，路由切换后对新增 .reveal 元素重扫。
 */
export function useReveal(routeKey: () => string) {
  let observer: IntersectionObserver | null = null
  let mutationObserver: MutationObserver | null = null
  let scanFrame: number | null = null

  function enhanceRoute() {
    const targets = document.querySelectorAll<HTMLElement>(
      '.page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) section, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) > .page-intro, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .panel, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .stat-grid, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .content-table, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .catalog-grid, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .article-list, .page-frame > :is(.home-page, .brand-page, .prototype-page, .product-page, .admin-layout, .admin-page, .auth-page) .community-list, .page-frame > .prototype-page > .article-detail-intro, .page-frame > .prototype-page > .article-body, .page-frame > .admin-layout > .admin-main > :is(.toolbar, .table-wrap, .media-admin-list, .content-table, .pagination)',
    )
    targets.forEach((el) => el.classList.add('reveal'))

    document
      .querySelectorAll<HTMLElement>('.info-card, .product-card, .community-card, .article-row, .list-row, .stat-card')
      .forEach((el) => el.classList.add('hover-lift'))
  }

  function scan() {
    enhanceRoute()
    const els = Array.from(document.querySelectorAll<HTMLElement>('.reveal:not(.reveal--in):not(.reveal--pending)'))
    if (prefersReducedMotion()) {
      els.forEach((el) => el.classList.add('reveal--in'))
      return
    }
    observer ??= new IntersectionObserver(
      (entries, obs) => {
        let index = 0
        for (const entry of entries) {
          if (!entry.isIntersecting) continue
          const el = entry.target as HTMLElement
          obs.unobserve(el)
          el.style.setProperty('--reveal-delay', `calc(${Math.min(index, 7)} * var(--reveal-stagger))`)
          el.classList.add('reveal--in')
          index += 1
        }
      },
      { threshold: 0.15 },
    )
    els.forEach((el) => {
      el.classList.add('reveal--pending')
      observer?.observe(el)
    })
  }

  function scheduleScan() {
    if (scanFrame !== null) return
    scanFrame = window.setTimeout(() => {
      scanFrame = null
      scan()
    }, 0)
  }

  onMounted(() => {
    scan()
    mutationObserver = new MutationObserver(scheduleScan)
    mutationObserver.observe(document.body, { childList: true, subtree: true })
  })
  watch(routeKey, () => nextTick(scheduleScan))
  onBeforeUnmount(() => {
    observer?.disconnect()
    mutationObserver?.disconnect()
    if (scanFrame !== null) window.clearTimeout(scanFrame)
  })
}

/**
 * 筛选/分页切换时的列表淡出淡入（180ms，不整页闪）。
 * 用法：容器绑定 :class="listPhase" 与 :key="listTick"，切换处调用 switchList(update)。
 */
export function useListFade() {
  const phase = ref<'idle' | 'out'>('idle')
  const tick = ref(0)

  async function switchList(update: () => void) {
    if (prefersReducedMotion()) {
      update()
      return
    }
    phase.value = 'out'
    const listDelay = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--motion-duration-list-half')) || 90
    await new Promise((resolve) => setTimeout(resolve, listDelay))
    update()
    tick.value += 1
    phase.value = 'idle'
  }

  return { phase, tick, switchList }
}

/** 管理端指标只在首次挂载时滚动一次；reduce 下直接显示目标值。 */
export function useCountUp(target: number, decimals = 0) {
  const value = ref(prefersReducedMotion() ? target : 0)
  let frame: number | null = null
  let started = false

  onMounted(() => {
    if (started || prefersReducedMotion()) {
      value.value = target
      return
    }
    started = true
    const start = performance.now()
    const duration = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--count-duration')) || 600
    const tick = (now: number) => {
      const progress = Math.min(1, (now - start) / duration)
      const eased = 1 - (1 - progress) ** 3
      value.value = Number((target * eased).toFixed(decimals))
      if (progress < 1) frame = requestAnimationFrame(tick)
    }
    frame = requestAnimationFrame(tick)
  })

  onBeforeUnmount(() => {
    if (frame !== null) cancelAnimationFrame(frame)
  })

  return value
}
