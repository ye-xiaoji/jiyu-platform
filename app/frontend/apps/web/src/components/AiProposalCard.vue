<script setup lang="ts">
import { computed, ref } from "vue";
import { RouterLink } from "vue-router";
import { ElMessage } from "element-plus";
import { ApiError, createPurchaseIntent } from "@jiyu/api-client";
import type { AiProposedAction } from "@jiyu/shared";

const props = defineProps<{ proposedAction: AiProposedAction }>();
const submitting = ref(false);
const submitted = ref(false);
const productId = computed(() => {
  const value = props.proposedAction.payload?.productId;
  return typeof value === "number" && Number.isSafeInteger(value) && value > 0 ? value : undefined;
});
const supported = computed(
  () =>
    props.proposedAction.status === "requires_confirmation" &&
    ["add_to_cart", "create_order", "create_purchase_intent"].includes(props.proposedAction.type),
);

async function submitIntent() {
  if (!productId.value || submitting.value || submitted.value) return;
  submitting.value = true;
  try {
    await createPurchaseIntent({
      productId: productId.value,
      type: "PURCHASE",
      message: props.proposedAction.payload.message ?? "来自 AI 助手的购买意向",
    });
    submitted.value = true;
    ElMessage.success("购买意向已提交");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "购买意向提交失败，请重试");
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <div v-if="supported" class="ai-proposal-card">
    <p v-if="!productId">请先在商品页选择具体商品</p>
    <el-button
      v-else-if="proposedAction.type === 'create_purchase_intent'"
      type="primary"
      :loading="submitting"
      :disabled="submitting || submitted"
      @click="submitIntent"
      >{{ submitted ? "已提交购买意向" : "提交购买意向" }}</el-button
    >
    <RouterLink v-else :to="`/products/${productId}`">去商品页确认加购/下单</RouterLink>
  </div>
</template>

<style scoped>
.ai-proposal-card {
  margin-top: 12px;
  padding: 12px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-muted);
  overflow-wrap: anywhere;
}
.ai-proposal-card p {
  margin: 0;
}
.ai-proposal-card a {
  color: var(--jiyu-color-primary-deep);
}
.ai-proposal-card :deep(.el-button) {
  max-width: 100%;
  white-space: normal;
  height: auto;
  min-height: 40px;
}
</style>
