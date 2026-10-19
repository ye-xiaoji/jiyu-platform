<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { formatPriceCents, STOCK_LEVEL_TEXT, type ProductListView } from "@jiyu/shared";
import { safeMediaUrl } from "../utils/media";
import ToggleActions from "./ToggleActions.vue";
import MediaPlaceholder from "./MediaPlaceholder.vue";

const props = defineProps<{ product: ProductListView }>();
const imageFailed = ref(false);
const coverSrc = computed(() => safeMediaUrl(props.product.coverUrl));

watch(
  () => props.product.coverUrl,
  () => {
    imageFailed.value = false;
  },
);

function priceLabel(product: ProductListView) {
  const min = formatPriceCents(product.priceMinCents);
  const max = formatPriceCents(product.priceMaxCents);
  return min === max ? min : `${min} – ${max}`;
}
</script>

<template>
  <RouterLink class="product-card" :to="`/products/${product.id}`">
    <div class="product-media">
      <MediaPlaceholder :label="product.categoryName" />
      <img
        v-if="coverSrc && !imageFailed"
        :src="coverSrc"
        :alt="product.title"
        loading="lazy"
        @error="imageFailed = true"
      />
      <span v-if="product.recommended" class="recommended-tag">推荐</span>
      <ToggleActions
        class="product-toggles"
        target-type="PRODUCT"
        :target-id="product.id"
        :favorite="product.isFavorited"
        :favorite-count="product.favoriteCount"
        :show-like="false"
        @click.stop.prevent
      />
    </div>
    <div class="product-content">
      <span class="category-tag">{{ product.categoryName }}</span>
      <h2 :title="product.title">{{ product.title }}</h2>
      <p v-if="product.subtitle" class="subtitle">{{ product.subtitle }}</p>
      <div class="product-meta">
        <strong>{{ priceLabel(product) }}</strong>
        <span class="stock" :class="`stock-${product.stockLevel.toLowerCase()}`">
          <i aria-hidden="true" />
          {{ STOCK_LEVEL_TEXT[product.stockLevel] }}
        </span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.product-card {
  position: relative;
  display: block;
  min-width: 0;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-border) 86%, var(--jiyu-color-cyan));
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  box-shadow: 0 1px 0 rgb(23 50 77 / 3%);
  text-decoration: none;
  transition:
    border-color var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    box-shadow var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.product-card:hover {
  border-color: color-mix(in srgb, var(--jiyu-color-primary) 64%, var(--jiyu-color-cyan));
  box-shadow: 0 6px 8px rgb(23 50 77 / 10%);
  transform: translateY(-2px);
}
.product-media {
  position: relative;
  display: grid;
  aspect-ratio: 5 / 4;
  place-items: center;
  overflow: hidden;
  background:
    radial-gradient(circle at 72% 22%, rgb(141 225 227 / 34%), transparent 40%),
    linear-gradient(145deg, var(--jiyu-color-surface-soft), #f5f7fb);
}
.product-media::after {
  position: absolute;
  inset: 12px;
  border: 1px solid rgb(42 111 151 / 11%);
  border-radius: var(--jiyu-radius-sm);
  content: "";
  pointer-events: none;
}
.product-media > img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.product-card:hover .product-media > img {
  transform: scale(1.035);
}
.product-toggles {
  position: absolute;
  top: var(--jiyu-space-sm);
  right: var(--jiyu-space-sm);
  z-index: 2;
  padding: 2px;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-border) 70%, transparent);
  border-radius: var(--jiyu-radius-pill);
  background: color-mix(in srgb, var(--jiyu-color-surface) 92%, transparent);
  backdrop-filter: blur(8px);
}
.recommended-tag {
  position: absolute;
  top: var(--jiyu-space-sm);
  left: var(--jiyu-space-sm);
  z-index: 1;
  padding: 3px var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.product-content {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: 20px;
}
.category-tag {
  display: inline-flex;
  width: max-content;
  padding: 3px 8px;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
h2 {
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-title);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.subtitle {
  display: -webkit-box;
  min-height: calc(2em * var(--jiyu-line-body));
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.product-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-xs);
  padding-top: var(--jiyu-space-sm);
  border-top: 1px solid var(--jiyu-color-border);
}
.product-meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.stock {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: var(--jiyu-font-label);
  white-space: nowrap;
}
.stock i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentcolor;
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
@media (prefers-reduced-motion: reduce) {
  .product-card {
    transition: none;
  }
}
</style>
