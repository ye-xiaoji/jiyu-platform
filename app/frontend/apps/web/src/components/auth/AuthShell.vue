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
  background: var(--jiyu-background-page);
}
.auth-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(420px, 0.92fr);
  gap: 28px;
  width: min(100% - 2 * var(--jiyu-space-lg), var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.auth-shell__visual {
  position: relative;
  overflow: hidden;
  isolation: isolate;
  display: flex;
  min-width: 0;
  min-height: 520px;
  flex-direction: column;
  justify-content: space-between;
  padding: clamp(32px, 4vw, 52px);
  gap: 36px;
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-on-dark);
  background:
    radial-gradient(circle at 86% 16%, rgb(141 225 227 / 18%), transparent 16rem),
    radial-gradient(circle at 12% 88%, rgb(128 89 168 / 20%), transparent 18rem),
    var(--jiyu-background-dark-panel);
}
.auth-shell__visual::before {
  content: "";
  position: absolute;
  z-index: -1;
  top: -8rem;
  right: -7rem;
  width: 24rem;
  height: 24rem;
  border: 1px solid rgb(141 225 227 / 20%);
  border-radius: 50%;
  box-shadow:
    0 0 0 1.4rem rgb(141 225 227 / 3%),
    0 0 0 3rem rgb(128 89 168 / 4%);
  pointer-events: none;
}
.auth-shell__visual::after {
  content: "";
  position: absolute;
  z-index: -1;
  right: 18%;
  bottom: 8%;
  width: 9rem;
  height: 9rem;
  border: 1px solid rgb(141 225 227 / 13%);
  border-radius: 50%;
  background: radial-gradient(circle, rgb(141 225 227 / 12%), transparent 68%);
  pointer-events: none;
}
.auth-shell__brand {
  position: relative;
  z-index: 1;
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
  background: rgb(141 225 227 / 8%);
  box-shadow: 0 0 0 5px rgb(141 225 227 / 5%);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-shell__brand strong {
  font-size: var(--jiyu-font-title);
  letter-spacing: 0.06em;
}
.auth-shell__copy {
  position: relative;
  z-index: 1;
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
  font-size: 3rem;
  line-height: 1.3;
  letter-spacing: -0.025em;
  text-wrap: balance;
  white-space: pre-line;
}
.auth-shell__copy > p:last-child {
  max-width: 460px;
  margin: var(--jiyu-space-lg) 0 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-body);
  line-height: var(--jiyu-line-body);
}
.auth-shell__stamp {
  position: relative;
  z-index: 1;
  width: max-content;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 24%, transparent);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-shell__panel {
  position: relative;
  min-width: 0;
  padding: clamp(28px, 3vw, 40px);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(145deg, #ffffff, #f8fbfd);
  box-shadow: var(--jiyu-shadow-panel);
}
.auth-shell__panel::before {
  content: "";
  position: absolute;
  top: 0;
  right: 12%;
  left: 12%;
  height: 2px;
  border-radius: 0 0 var(--jiyu-radius-pill) var(--jiyu-radius-pill);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-cyan),
    var(--jiyu-color-primary),
    var(--jiyu-color-ai)
  );
  opacity: 0.72;
  pointer-events: none;
}
.auth-shell__panel :deep(.el-form-item) {
  margin-bottom: var(--jiyu-space-lg);
}
.auth-shell__panel :deep(.el-form-item__label) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-shell__panel :deep(.el-input__wrapper) {
  min-height: 48px;
  border-radius: var(--jiyu-radius-sm);
  background: #f8fbfd;
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
  transition:
    background var(--jiyu-motion-duration-fast) ease,
    box-shadow var(--jiyu-motion-duration-fast) ease;
}
.auth-shell__panel :deep(.el-input__wrapper.is-focus) {
  background: var(--jiyu-color-surface);
  box-shadow:
    0 0 0 2px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
.auth-shell__panel :deep(.is-error .el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--jiyu-color-danger) inset;
  background: var(--jiyu-color-danger-soft);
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
    min-height: 0;
    gap: 24px;
  }
  .auth-shell__copy h1 {
    font-size: 2.25rem;
  }
  .auth-shell__stamp {
    display: none;
  }
}
@media (max-width: 480px) {
  .auth-shell {
    gap: var(--jiyu-space-lg);
    padding-top: var(--jiyu-space-lg);
  }
  .auth-shell__visual {
    padding: var(--jiyu-space-lg);
    gap: 16px;
  }
  .auth-shell__brand {
    display: none;
  }
  .auth-shell__panel {
    padding: var(--jiyu-space-lg);
  }
  .auth-shell__copy h1 {
    font-size: 1.75rem;
  }
  .auth-shell__eyebrow {
    margin-bottom: 12px;
  }
  .auth-shell__copy > p:last-child {
    margin-top: 12px;
    font-size: var(--jiyu-font-label);
  }
  .auth-shell__panel :deep(.el-form-item) {
    display: block;
  }
  .auth-shell__panel :deep(.el-form-item__label) {
    justify-content: flex-start;
    height: auto;
    padding: 0 0 0.5rem;
    line-height: 1.5;
  }
}
</style>
