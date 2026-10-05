<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ApiError, adminGetOverview } from "@jiyu/api-client";
import type { AdminOverviewView } from "@jiyu/shared";
import { useAuthStore } from "../../stores/auth";
import AdminShell from "../../components/AdminShell.vue";

const auth = useAuthStore();
const overview = ref<AdminOverviewView | null>(null);
const loading = ref(true);
const error = ref("");

async function loadOverview() {
  loading.value = true;
  error.value = "";
  try {
    overview.value = (await adminGetOverview()).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "概览数据加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

onMounted(() => void auth.loadMe().catch(() => undefined));
onMounted(() => void loadOverview());
</script>

<template>
  <AdminShell title="工作台" eyebrow="OVERVIEW">
    <div class="dashboard">
      <div class="heading">
        <div>
          <p class="label">OVERVIEW</p>
          <h1>今天的机域工作台</h1>
          <p>
            欢迎回来，{{
              auth.user?.nickname || auth.user?.username
            }}。这里只展示正式接口返回的运营概览。
          </p>
        </div>
        <span class="source-chip">服务端概览</span>
      </div>

      <section v-if="loading" class="overview-state" aria-live="polite">正在加载概览数据…</section>
      <section v-else-if="error" class="overview-state overview-error">
        <p>{{ error }}</p>
        <el-button type="primary" @click="loadOverview">重新加载</el-button>
      </section>

      <template v-else-if="overview">
        <div class="metrics">
          <article>
            <span>用户总数</span>
            <strong>{{ overview.users.total }}</strong>
            <small>正常 {{ overview.users.normal }} · 禁用 {{ overview.users.disabled }}</small>
          </article>
          <article>
            <span>待处理订单</span>
            <strong>{{ overview.orders.pendingProcessing }}</strong>
            <small>待支付 / 已支付 / 已发货</small>
          </article>
          <article>
            <span>内容总数</span>
            <strong>{{ overview.content.postTotal + overview.content.articleTotal }}</strong>
            <small
              >动态 {{ overview.content.postTotal }} · 文章
              {{ overview.content.articleTotal }}</small
            >
          </article>
          <article>
            <span>购买意愿待跟进</span>
            <strong>{{ overview.purchaseIntents.pending }}</strong>
            <small
              >累计 {{ overview.purchaseIntents.total }} · 已联系
              {{ overview.purchaseIntents.contacted }}</small
            >
          </article>
        </div>

        <section class="attention-panel">
          <div class="section-heading">
            <div>
              <p class="label">ATTENTION</p>
              <h2>需要关注</h2>
              <p>卡片数值来自当前概览响应，不替代各业务页面的分页列表。</p>
            </div>
            <span class="ai-note"
              >AI 今日调用 {{ overview.ai.callToday }} · 累计 {{ overview.ai.callTotal }}</span
            >
          </div>
          <div class="attention-grid">
            <RouterLink class="attention-card" to="/orders">
              <span>订单履约</span>
              <strong>{{ overview.orders.pendingProcessing }}</strong>
              <small>待处理状态：{{ overview.orders.pendingStatuses.join(" / ") || "暂无" }}</small>
            </RouterLink>
            <RouterLink class="attention-card" to="/content">
              <span>内容治理</span>
              <strong>{{
                overview.content.postHidden +
                overview.content.articleHidden +
                overview.content.commentHidden
              }}</strong>
              <small>隐藏动态、文章和评论合计；可进入内容管理复核。</small>
            </RouterLink>
            <RouterLink class="attention-card" to="/products">
              <span>商品目录</span>
              <strong>{{ overview.products.onSale }}</strong>
              <small
                >上架 {{ overview.products.onSale }} · 已下架 {{ overview.products.offShelf }} ·
                推荐 {{ overview.products.recommended }}</small
              >
            </RouterLink>
            <RouterLink class="attention-card" to="/users">
              <span>用户关注</span>
              <strong>{{ overview.users.disabled + overview.users.unverified }}</strong>
              <small
                >禁用 {{ overview.users.disabled }} · 未验证 {{ overview.users.unverified }}</small
              >
            </RouterLink>
          </div>
        </section>

        <section class="quick-panel">
          <div class="section-heading">
            <div>
              <p class="label">QUICK ACCESS</p>
              <h2>快捷入口</h2>
              <p>进入需要关注的管理模块；访问权限仍由后端裁决。</p>
            </div>
          </div>
          <div class="quick-grid">
            <RouterLink to="/orders"
              ><strong>订单处理</strong><span>查看履约状态与详情 →</span></RouterLink
            >
            <RouterLink to="/products"
              ><strong>商品维护</strong><span>编辑商品、SKU 与推荐 →</span></RouterLink
            >
            <RouterLink to="/content"
              ><strong>内容治理</strong><span>处理动态、文章和评论状态 →</span></RouterLink
            >
            <RouterLink to="/purchase-intents"
              ><strong>购买意愿</strong><span>跟进待处理意愿 →</span></RouterLink
            >
          </div>
        </section>
      </template>
    </div>
  </AdminShell>
</template>

<style scoped>
.dashboard {
  width: min(100%, var(--jiyu-layout-wide-max));
  margin: 0 auto;
}
.heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
}
.heading > div > p:last-child {
  margin-bottom: 0;
  color: var(--jiyu-color-muted);
}
.source-chip {
  flex: 0 0 auto;
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-success) 28%, var(--jiyu-color-border));
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-success);
  background: var(--jiyu-color-success-soft);
  font-size: var(--jiyu-font-label);
}
.label {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
  line-height: var(--jiyu-line-headline);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-xl);
}
.metrics article {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
  box-shadow: var(--jiyu-shadow-panel);
}
.metrics span,
.metrics small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.metrics strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: 1.1;
}
.attention-panel,
.quick-panel {
  margin-top: var(--jiyu-space-lg);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.attention-panel {
  border-color: color-mix(in srgb, var(--jiyu-color-primary) 20%, var(--jiyu-color-border));
  background: linear-gradient(145deg, var(--jiyu-color-surface), var(--jiyu-color-surface-soft));
}
.quick-panel {
  background: var(--jiyu-color-bg);
}
.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
}
.section-heading h2 {
  margin: var(--jiyu-space-xs) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.section-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.ai-note {
  flex: 0 0 auto;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.attention-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
}
.attention-card {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: inherit;
  background: var(--jiyu-color-surface);
  text-decoration: none;
  transition:
    transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    box-shadow var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.attention-card:hover {
  transform: translateY(calc(-1 * var(--jiyu-reveal-distance) / 2));
  box-shadow: var(--jiyu-shadow-hover);
}
.attention-card span,
.attention-card small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.attention-card strong {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
}
.quick-grid a {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  color: inherit;
  background: var(--jiyu-color-surface);
  text-decoration: none;
}
.quick-grid strong {
  color: var(--jiyu-color-primary-deep);
}
.quick-grid span {
  overflow: hidden;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.overview-state {
  display: grid;
  min-height: 160px;
  place-items: center;
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.overview-error {
  gap: var(--jiyu-space-md);
}
.overview-error p {
  margin: 0;
}
@media (max-width: 1100px) {
  .metrics,
  .attention-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .quick-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 680px) {
  .heading,
  .section-heading {
    align-items: flex-start;
    flex-direction: column;
  }
  .metrics,
  .attention-grid,
  .quick-grid {
    grid-template-columns: 1fr;
  }
  .attention-panel,
  .quick-panel {
    padding: var(--jiyu-space-lg);
  }
}
@media (prefers-reduced-motion: reduce) {
  .attention-card {
    transition: none;
  }
}
</style>
