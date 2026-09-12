<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { ApiError } from "@jiyu/api-client";
import { useAuthStore } from "../../stores/auth";

const router = useRouter();
const auth = useAuthStore();
const loading = ref(false);
const form = reactive({ identifier: "", password: "" });

async function submit() {
  loading.value = true;
  try {
    await auth.signIn(form.identifier, form.password);
    await router.push(auth.user?.mustChangePassword ? "/change-password" : "/");
  } catch (error) {
    ElMessage.error(error instanceof ApiError ? error.message : (error as Error).message);
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <main class="admin-login">
    <section class="login-card">
      <div class="admin-mark">R</div>
      <p class="kicker">JIYU / OPERATIONS</p>
      <h1>管理端登录</h1>
      <p class="hint">使用具备 ADMIN 角色的账号进入工作台。</p>
      <el-form @submit.prevent="submit">
        <el-form-item label="用户名或邮箱"
          ><el-input v-model="form.identifier" autocomplete="username"
        /></el-form-item>
        <el-form-item label="密码"
          ><el-input
            v-model="form.password"
            type="password"
            show-password
            autocomplete="current-password"
        /></el-form-item>
        <el-button class="primary-action" native-type="submit" :loading="loading"
          >进入工作台</el-button
        >
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.admin-login {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: var(--jiyu-space-xl) var(--jiyu-space-lg);
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.login-card {
  width: min(100% - var(--jiyu-space-xl), 420px);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.admin-mark {
  display: grid;
  width: 42px;
  height: 42px;
  margin-bottom: var(--jiyu-space-md);
  place-items: center;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary-deep);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-headline);
}
.kicker {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-lg) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
}
.hint {
  margin-bottom: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
:deep(.el-form-item__label) {
  color: var(--jiyu-color-muted);
}
:deep(.el-input__wrapper) {
  background: var(--jiyu-color-surface);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
}
.primary-action {
  width: 100%;
  height: var(--jiyu-control-height);
  margin-top: var(--jiyu-space-md);
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  font-weight: var(--jiyu-font-weight-title);
}
</style>
