<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, changePassword } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import { useAuthStore } from "../../stores/auth";

const router = useRouter();
const auth = useAuthStore();
const loading = ref(false);
const form = reactive({ oldPassword: "", newPassword: "", confirmPassword: "" });

function showError(error: unknown) {
  ElMessage.error(error instanceof ApiError ? error.message : "密码修改失败，请重试");
}

async function submit() {
  if (!form.oldPassword) {
    ElMessage.warning("请输入当前密码");
    return;
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(form.newPassword)) {
    ElMessage.warning("新密码需为 8–64 位且同时包含字母和数字");
    return;
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning("两次输入的新密码不一致");
    return;
  }
  loading.value = true;
  try {
    await changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword });
    auth.clear();
    ElMessage.success("密码已修改，请重新登录");
    await router.push("/login");
  } catch (error) {
    showError(error);
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <main class="password-change-page">
    <section class="password-change-card">
      <div class="admin-mark">R</div>
      <p class="kicker">SECURITY REQUIRED</p>
      <h1>首次登录，请修改密码</h1>
      <p class="hint">为了保护管理端账号，修改密码前不能进入工作台。完成后请使用新密码重新登录。</p>
      <el-form @submit.prevent="submit">
        <el-form-item label="当前密码">
          <el-input v-model="form.oldPassword" type="password" show-password autocomplete="current-password" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input
            v-model="form.newPassword"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="8–64 位，含字母和数字"
          />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="form.confirmPassword" type="password" show-password autocomplete="new-password" />
        </el-form-item>
        <el-button class="primary-action" native-type="submit" :loading="loading">修改密码并重新登录</el-button>
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.password-change-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: var(--jiyu-space-xl) var(--jiyu-space-lg);
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.password-change-card {
  width: min(100% - var(--jiyu-space-xl), 460px);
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
