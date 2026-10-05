<script setup lang="ts">
defineProps<{
  eyebrow: string;
  title: string;
  description: string;
}>();
</script>

<template>
  <main class="admin-auth-page">
    <section class="admin-auth-visual">
      <RouterLink class="auth-brand" to="/login">
        <span class="brand-mark">R</span>
        <span><strong>机域后台</strong><small>ROBOTICS CONSOLE</small></span>
      </RouterLink>
      <div class="auth-copy">
        <p>{{ eyebrow }}</p>
        <h1>{{ title }}</h1>
        <span>{{ description }}</span>
      </div>
      <p class="auth-stamp">ADMIN · OPERATIONS · AUDIT</p>
    </section>
    <section class="admin-auth-panel">
      <slot name="top" />
      <slot />
      <slot name="footer" />
    </section>
  </main>
</template>

<style scoped>
.admin-auth-page {
  display: grid;
  min-height: 100vh;
  grid-template-columns: minmax(0, 1.08fr) minmax(420px, 0.92fr);
  gap: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
}
.admin-auth-visual {
  display: flex;
  min-width: 0;
  flex-direction: column;
  justify-content: space-between;
  padding: clamp(30px, 5vw, 58px);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-on-dark);
  background:
    radial-gradient(
      circle at 100% 0,
      color-mix(in srgb, var(--jiyu-color-cyan) 18%, transparent),
      transparent 22rem
    ),
    linear-gradient(145deg, var(--jiyu-color-primary-deep), var(--jiyu-color-primary));
}
.auth-brand {
  display: inline-flex;
  width: max-content;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-on-dark);
  text-decoration: none;
}
.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--jiyu-color-on-dark-accent);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark-accent);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  transform: rotate(-7deg);
}
.auth-brand strong,
.auth-brand small {
  display: block;
}
.auth-brand strong {
  font-size: var(--jiyu-font-title);
}
.auth-brand small {
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-copy {
  max-width: 620px;
}
.auth-copy p {
  margin: 0 0 var(--jiyu-space-md);
  color: var(--jiyu-color-on-dark-accent);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-copy h1 {
  margin: 0;
  font-size: clamp(2rem, 5vw, 3.8rem);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
  text-wrap: balance;
}
.auth-copy span {
  display: block;
  max-width: 480px;
  margin-top: var(--jiyu-space-lg);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-title);
}
.auth-stamp {
  width: max-content;
  margin: 0;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 24%, transparent);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.admin-auth-panel {
  min-width: 0;
  align-self: center;
  padding: clamp(24px, 4vw, 42px);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
  box-shadow: var(--jiyu-shadow-panel);
}
.admin-auth-panel :deep(.el-form-item) {
  margin-bottom: var(--jiyu-space-lg);
}
.admin-auth-panel :deep(.el-form-item__label) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
.admin-auth-panel :deep(.el-input__wrapper) {
  min-height: var(--jiyu-input-height);
  border-radius: var(--jiyu-radius-control);
}
.admin-auth-panel :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 2px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
@media (max-width: 900px) {
  .admin-auth-page {
    grid-template-columns: 1fr;
  }
  .admin-auth-visual {
    min-height: 300px;
    order: 2;
  }
  .admin-auth-panel {
    order: 1;
  }
}
@media (max-width: 560px) {
  .admin-auth-page {
    gap: var(--jiyu-space-lg);
    padding: var(--jiyu-space-md);
  }
  .admin-auth-visual,
  .admin-auth-panel {
    padding: var(--jiyu-space-lg);
  }
  .admin-auth-visual {
    min-height: 250px;
  }
  .auth-copy h1 {
    font-size: 2rem;
  }
}
</style>
