<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { ApiError } from "@jiyu/api-client";
import { useAuthStore } from "../../stores/auth";
import AdminAuthShell from "../../components/admin/AdminAuthShell.vue";

const router = useRouter();
const auth = useAuthStore();
const loading = ref(false);
const form = reactive({ identifier: "", password: "" });

async function submit() {
  if (!form.identifier.trim() || !form.password) {
    ElMessage.warning("请输入管理员账号和密码");
    return;
  }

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
  <AdminAuthShell
    eyebrow="JIYU / OPERATIONS"
    title="让每一次运营动作都清楚。"
    description="管理入口只负责交互与状态呈现，后端 ADMIN 权限校验始终是最终准入边界。"
  >
    <div class="form-heading">
      <p>ADMIN SIGN IN</p>
      <h2>登录管理后台</h2>
      <span>使用具备 ADMIN 角色的正式账号进入工作台。</span>
    </div>

    <p class="security-note">前端不会生成管理权限或假 token，退出与登录态失效继续由正式 store 处理。</p>

    <el-form label-position="top" @submit.prevent="submit">
      <el-form-item label="用户名或邮箱">
        <el-input v-model="form.identifier" autocomplete="username" placeholder="输入管理员账号" />
      </el-form-item>
      <el-form-item label="密码">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          autocomplete="current-password"
          placeholder="输入密码"
        />
      </el-form-item>
      <el-button
        class="primary-action"
        native-type="submit"
        type="primary"
        :loading="loading"
        :disabled="loading"
      >
        进入工作台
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