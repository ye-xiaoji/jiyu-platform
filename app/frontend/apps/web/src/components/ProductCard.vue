<script setup lang="ts">
import { formatPriceCents, STOCK_LEVEL_TEXT, type ProductListView } from "@jiyu/shared";
import ToggleActions from "./ToggleActions.vue";

defineProps<{ product: ProductListView }>();

function priceLabel(product: ProductListView) {
  const min = formatPriceCents(product.priceMinCents);
  const max = formatPriceCents(product.priceMaxCents);
  return min === max ? min : `${min} – ${max}`;
}
</script>

<template>
  <RouterLink class="product-card" :to="`/products/${product.id}`">
    <div class="product-image">
      <img
        :src="product.coverUrl"
        :alt="product.title"
        @error="($event.target as HTMLImageElement).style.display = 'none'"
      />
      <span class="image-placeholder">机域 / ROBOTICS</span>
    </div>
    <div class="product-content">
      <div class="tag-row">
        <span class="category-tag">{{ product.categoryName }}</span>
        <span v-if="product.recommended" class="recommended-tag">推荐</span>
      </div>
      <h2 :title="product.title">{{ product.title }}</h2>
      <p v-if="product.subtitle" class="subtitle">{{ product.subtitle }}</p>
      <div class="product-meta">
        <strong>{{ priceLabel(product) }}</strong>
        <span class="stock" :class="`stock-${product.stockLevel.toLowerCase()}`">
          {{ STOCK_LEVEL_TEXT[product.stockLevel] }}
        </span>
      </div>
    </div>
    <ToggleActions
      class="product-toggles"
      target-type="PRODUCT"
      :target-id="product.id"
      :favorite="product.isFavorited"
      :favorite-count="product.favoriteCount"
      :show-like="false"
      @click.stop.prevent
    />
  </RouterLink>
</template>

<style scoped>
.product-card {
  position: relative;
  display: block;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  text-decoration: none;
  transition:
    border-color 180ms ease,
    transform 180ms ease;
}
.product-toggles {
  position: absolute;
  top: var(--jiyu-space-sm);
  right: var(--jiyu-space-sm);
}
.product-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-2px);
}
.product-image {
  position: relative;
  display: grid;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  background: var(--jiyu-color-surface-soft);
}
.product-image img {
  position: absolute;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.image-placeholder {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.product-content {
  padding: var(--jiyu-space-md);
}
.category-tag {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.tag-row {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
}
.recommended-tag {
  padding: 2px var(--jiyu-space-xs);
  border-radius: var(--jiyu-radius-xs);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
h2 {
  overflow: hidden;
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-title);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.subtitle {
  overflow: hidden;
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.product-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.product-meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.stock {
  font-size: var(--jiyu-font-label);
  white-space: nowrap;
}
.stock-sufficient {
  color: var(--jiyu-color-success);
}
.stock-low {
  color: var(--jiyu-color-warning);
}
.stock-out_of_stock {
  color: var(--jiyu-color-muted);
}
</style>
