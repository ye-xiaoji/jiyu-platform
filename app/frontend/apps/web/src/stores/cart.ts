import { computed, ref } from "vue";
import { defineStore } from "pinia";
import { getCart } from "@jiyu/api-client";
import { useAuthStore } from "./auth";

export const useCartStore = defineStore("web-cart", () => {
  const auth = useAuthStore();
  const count = ref(0);
  const loaded = ref(false);
  const loading = ref(false);

  const hasItems = computed(() => count.value > 0);

  async function ensureCount() {
    if (!auth.isAuthenticated) {
      count.value = 0;
      loaded.value = false;
      return;
    }
    if (loaded.value || loading.value) return;
    await refreshCount();
  }

  async function refreshCount() {
    if (!auth.isAuthenticated) {
      count.value = 0;
      loaded.value = false;
      return;
    }
    loading.value = true;
    try {
      const response = await getCart();
      count.value = response.data.items.reduce((sum, item) => sum + item.quantity, 0);
      loaded.value = true;
    } finally {
      loading.value = false;
    }
  }

  function setCount(next: number) {
    count.value = next;
    loaded.value = true;
  }

  function clear() {
    count.value = 0;
    loaded.value = false;
  }

  return { count, hasItems, ensureCount, refreshCount, setCount, clear };
});
