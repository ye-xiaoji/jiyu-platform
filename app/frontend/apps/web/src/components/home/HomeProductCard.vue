<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { formatPriceCents, STOCK_LEVEL_TEXT, type ProductListView } from "@jiyu/shared";
import { safeMediaUrl } from "../../utils/media";
import MediaPlaceholder from "../MediaPlaceholder.vue";

const props = defineProps<{ product: ProductListView }>();
const coverSrc = computed(() => safeMediaUrl(props.product.coverUrl));
const imageFailed = ref(false);
watch(coverSrc, () => {
  imageFailed.value = false;
});

function priceLabel(product: ProductListView) {
  const min = formatPriceCents(product.priceMinCents);
  const max = formatPriceCents(product.priceMaxCents);
  return min === max ? min : `${min} – ${max}`;
}
</script>

<template>
  <RouterLink class="home-product-card" :to="`/products/${product.id}`">
    <div class="home-product-card__media">
      <MediaPlaceholder :label="product.categoryName" />
      <img
        v-if="coverSrc && !imageFailed"
        :src="coverSrc"
        :alt="product.title"
        loading="lazy"
        @error="imageFailed = true"
      />
    </div>
    <div class="home-product-card__copy">
      <div class="tag-row">
        <span>{{ product.categoryName }}</span
        ><span v-if="product.recommended" class="recommended">推荐</span>
      </div>
      <h3>{{ product.title }}</h3>
      <p v-if="product.subtitle">{{ product.subtitle }}</p>
      <div class="meta">
        <strong>{{ priceLabel(product) }}</strong
        ><span>{{ STOCK_LEVEL_TEXT[product.stockLevel] }}</span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.home-product-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: inherit;
  background: var(--jiyu-color-surface);
  text-decoration: none;
  transition:
    border-color var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.home-product-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-2px);
}
.home-product-card__media {
  position: relative;
  display: grid;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.home-product-card__media img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.home-product-card:hover img {
  transform: scale(1.035);
}
.home-product-card__copy {
  flex: 1;
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: 1.5rem;
}
.tag-row,
.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
}
.tag-row {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.recommended {
  padding: 2px var(--jiyu-space-xs);
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-mint);
  color: var(--jiyu-color-primary-deep);
}
h3 {
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  text-overflow: ellipsis;
  white-space: nowrap;
}
p {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.meta {
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
</style>
