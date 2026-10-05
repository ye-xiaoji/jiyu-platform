<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, changePassword } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import { useAuthStore } from "../../stores/auth";
import AdminAuthShell from "../../components/admin/AdminAuthShell.vue";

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
  <AdminAuthShell
    eyebrow="SECURITY REQUIRED"
    title="首次登录，先更新密码。"
    description="管理端强制改密流程不会绕过正式路由守卫；完成后旧登录态由前端 store 清理并返回登录页。"
  >
    <div class="form-heading">
      <p>PASSWORD UPDATE</p>
      <h2>更新管理密码</h2>
      <span>修改完成后需要使用新密码重新登录。</span>
    </div>

    <p class="security-note">密码强度规则由后端最终确认，前端提示仅用于减少无效提交。</p>

    <el-form label-position="top" @submit.prevent="submit">
      <el-form-item label="当前密码">
        <el-input
          v-model="form.oldPassword"
          type="password"
          show-password
          autocomplete="current-password"
        />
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
        <el-input
          v-model="form.confirmPassword"
          type="password"
          show-password
          autocomplete="new-password"
        />
      </el-form-item>
      <el-button
        class="primary-action"
        native-type="submit"
        type="primary"
        :loading="loading"
        :disabled="loading"
      >
        修改密码并重新登录
      </el-button>
    </el-form>
  </AdminAuthShell>
</template>

<style scoped>
.form-heading {
  margin-bottom: var(--jiyu-space-lg);
}
.form-heading p {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
}
.form-heading h2 {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.form-heading span {
  color: var(--jiyu-color-muted);
}
.security-note {
  margin: 0 0 var(--jiyu-space-xl);
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border-left: 3px solid var(--jiyu-color-primary);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
  line-height: var(--jiyu-line-body);
}
.primary-action {
  width: 100%;
  height: var(--jiyu-control-height);
  margin-top: var(--jiyu-space-sm);
}
</style>