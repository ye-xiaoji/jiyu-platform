<script setup lang="ts">
import SiteHeader from "../SiteHeader.vue";

defineProps<{
  eyebrow: string;
  title: string;
  description: string;
}>();
</script>

<template>
  <main class="auth-shell-page">
    <SiteHeader />
    <div class="auth-shell">
      <section class="auth-shell__visual">
        <div class="auth-shell__brand"><span class="brand-mark">R</span><strong>机域</strong></div>
        <div class="auth-shell__copy">
          <p class="auth-shell__eyebrow">{{ eyebrow }}</p>
          <h1>{{ title }}</h1>
          <p>{{ description }}</p>
        </div>
        <span class="auth-shell__stamp">BUILD · TEST · SHARE</span>
      </section>
      <section class="auth-shell__panel">
        <slot name="top" />
        <slot />
      </section>
    </div>
  </main>
</template>

<style scoped>
.auth-shell-page {
  min-height: calc(100vh - var(--jiyu-header-height));
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
}
.auth-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(420px, 0.92fr);
  gap: var(--jiyu-space-xl);
  width: min(100% - 2 * var(--jiyu-space-lg), var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.auth-shell__visual {
  display: flex;
  min-width: 0;
  min-height: 520px;
  flex-direction: column;
  justify-content: space-between;
  padding: clamp(30px, 5vw, 58px);
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-on-dark);
  background: linear-gradient(145deg, var(--jiyu-color-primary-deep), var(--jiyu-color-primary));
}
.auth-shell__brand {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
}
.auth-shell__brand .brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--jiyu-color-on-dark-accent);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-shell__brand strong {
  font-size: var(--jiyu-font-title);
  letter-spacing: 0.06em;
}
.auth-shell__copy {
  max-width: 620px;
}
.auth-shell__eyebrow {
  margin: 0 0 var(--jiyu-space-md);
  color: var(--jiyu-color-on-dark-accent);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-shell__copy h1 {
  margin: 0;
  font-size: clamp(2rem, 5vw, 3.8rem);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
  text-wrap: balance;
}
.auth-shell__copy > p:last-child {
  max-width: 460px;
  margin: var(--jiyu-space-lg) 0 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-title);
  line-height: var(--jiyu-line-body);
}
.auth-shell__stamp {
  width: max-content;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 24%, transparent);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-shell__panel {
  min-width: 0;
  padding: clamp(24px, 4vw, 42px);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: var(--jiyu-shadow-panel);
}
.auth-shell__panel :deep(.el-form-item) {
  margin-bottom: var(--jiyu-space-lg);
}
.auth-shell__panel :deep(.el-form-item__label) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-shell__panel :deep(.el-input__wrapper) {
  min-height: var(--jiyu-input-height);
  border-radius: var(--jiyu-radius-sm);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
}
.auth-shell__panel :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 2px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
.auth-shell__panel :deep(.el-input__inner) {
  color: var(--jiyu-color-ink);
}
.auth-shell__panel :deep(.el-form-item__error) {
  color: var(--jiyu-color-danger);
  font-weight: var(--jiyu-font-weight-title);
}
@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }
  .auth-shell__visual {
    min-height: 320px;
  }
}
@media (max-width: 480px) {
  .auth-shell {
    gap: var(--jiyu-space-lg);
    padding-top: var(--jiyu-space-lg);
  }
  .auth-shell__visual {
    min-height: 270px;
    padding: var(--jiyu-space-lg);
  }
  .auth-shell__panel {
    padding: var(--jiyu-space-lg);
  }
  .auth-shell__copy h1 {
    font-size: 2rem;
  }
}
</style>
