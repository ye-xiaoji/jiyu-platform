<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, adminListUsers, adminUpdateUserStatus } from "@jiyu/api-client";
import type { AdminUserView, PageResult, UserStatus } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const users = ref<PageResult<AdminUserView>>({ items: [], page: 1, size: 20, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
const actionId = ref<number | null>(null);
const requestSeq = ref(0);
const filters = reactive<{
  status: UserStatus | "";
  keyword: string;
  sort: "created_desc" | "created_asc" | "username_asc" | "email_asc" | "status";
}>({
  status: "",
  keyword: "",
  sort: "created_desc",
});

const statusOptions: Array<{ value: UserStatus | ""; label: string }> = [
  { value: "", label: "全部状态" },
  { value: "NORMAL", label: "正常" },
  { value: "DISABLED", label: "已禁用" },
  { value: "UNVERIFIED", label: "未验证" },
  { value: "DELETED", label: "已删除" },
];
const sortOptions = [
  { value: "created_desc", label: "最近创建" },
  { value: "created_asc", label: "最早创建" },
  { value: "username_asc", label: "用户名 A-Z" },
  { value: "email_asc", label: "邮箱 A-Z" },
  { value: "status", label: "按状态" },
] as const;

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function statusText(status: UserStatus) {
  return {
    NORMAL: "正常",
    DISABLED: "已禁用",
    UNVERIFIED: "未验证",
    DELETED: "已删除",
  }[status];
}

function roleText(role: AdminUserView["role"]) {
  return role === "ADMIN" ? "管理员" : "用户";
}

function nextStatus(row: AdminUserView): "NORMAL" | "DISABLED" | null {
  if (row.role === "ADMIN") return null;
  if (row.status === "NORMAL") return "DISABLED";
  if (row.status === "DISABLED") return "NORMAL";
  return null;
}

async function load(page = 1) {
  const sequence = ++requestSeq.value;
  if (initialLoading.value) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await adminListUsers({
      page,
      size: users.value.size,
      status: filters.status || undefined,
      keyword: filters.keyword.trim() || undefined,
      sort: filters.sort,
    });
    if (sequence === requestSeq.value) users.value = response.data;
  } catch (cause) {
    if (sequence === requestSeq.value) {
      error.value = cause instanceof ApiError ? cause.message : "用户加载失败，请重试";
    }
  } finally {
    if (sequence === requestSeq.value) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}

async function changeStatus(row: AdminUserView) {
  const status = nextStatus(row);
  if (!status || actionId.value !== null) return;
  const disabling = status === "DISABLED";
  try {
    await ElMessageBox.confirm(
      disabling
        ? "禁用后该账号无法再登录或刷新令牌；读取用户行的接口会立即返回 ACCOUNT_DISABLED，但仅依赖 JWT claims 的接口在当前 access token 剩余 TTL（最长 30 分钟）内仍可能访问。确认继续吗？"
        : "解禁后该账号可以重新登录并刷新令牌，确认继续吗？",
      disabling ? "确认禁用用户" : "确认解禁用户",
      {
        confirmButtonText: disabling ? "确认禁用" : "确认解禁",
        cancelButtonText: "取消",
        type: disabling ? "warning" : "info",
      },
    );
  } catch {
    return;
  }

  actionId.value = row.id;
  try {
    const response = await adminUpdateUserStatus(row.id, status);
    Object.assign(row, response.data);
    ElMessage.success(disabling ? "用户已禁用" : "用户已解禁");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
  } finally {
    actionId.value = null;
  }
}

onMounted(() => load());
</script>

<template>
  <AdminShell title="用户管理" eyebrow="USERS">
    <div class="page-heading">
      <div>
        <p class="eyebrow">账号与状态</p>
        <h1>用户管理</h1>
        <p>仅展示账号状态，不提供删除；禁用/解禁按正式状态接口执行。</p>
      </div>
      <div class="heading-meta"><strong>{{ users.total }}</strong><span>个用户</span></div>
    </div>

    <section class="toolbar" aria-label="用户筛选">
      <el-input
        v-model="filters.keyword"
        class="keyword-input"
        clearable
        placeholder="用户名 / 邮箱 / 昵称"
        aria-label="关键词"
        @keyup.enter="load(1)"
      />
      <el-select
        v-model="filters.status"
        aria-label="用户状态"
        placeholder="全部状态"
        @change="load(1)"
      >
        <el-option
          v-for="item in statusOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-select
        v-model="filters.sort"
        aria-label="用户排序"
        placeholder="排序方式"
        @change="load(1)"
      >
        <el-option v-for="item in sortOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="load(1)">搜索</el-button>
      <el-button :loading="refreshing" @click="load(users.page)">刷新</el-button>
      <p class="filter-note">关键词、状态和排序均由正式接口处理；管理员账号不提供禁用入口。</p>
    </section>

    <section v-if="initialLoading" class="state-panel" aria-live="polite">正在加载用户…</section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load(users.page)">重新加载</el-button>
    </section>
    <section v-else-if="users.items.length === 0" class="state-panel">
      <el-empty description="暂无符合条件的用户" />
    </section>
    <section v-else class="table-panel" :class="{ 'is-refreshing': refreshing }">
      <el-table :data="users.items" row-key="id">
        <el-table-column label="用户" min-width="240">
          <template #default="{ row }">
            <div class="user-cell">
              <strong>{{ row.nickname || row.username }}</strong>
              <span>@{{ row.username }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="邮箱" min-width="230" prop="email" />
        <el-table-column label="角色" width="100">
          <template #default="{ row }">{{ roleText(row.role) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <span class="status-badge" :class="row.status.toLowerCase()">{{ statusText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="邮箱验证" width="110">
          <template #default="{ row }">{{ row.emailVerified ? "已验证" : "未验证" }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="175">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="right">
          <template #default="{ row }">
            <el-button
              v-if="nextStatus(row)"
              link
              type="primary"
              :loading="actionId === row.id"
              @click="changeStatus(row)"
            >
              {{ nextStatus(row) === "DISABLED" ? "禁用" : "解禁" }}
            </el-button>
            <span v-else class="muted-action">{{ row.role === "ADMIN" ? "管理员" : "—" }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ users.total }} 个用户</span>
        <el-pagination
          v-model:current-page="users.page"
          background
          layout="prev, pager, next"
          :total="users.total"
          :page-size="users.size"
          @current-change="load"
        />
      </div>
    </section>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.eyebrow {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.page-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.heading-meta {
  display: flex;
  align-items: baseline;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.heading-meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-md);
}
.keyword-input {
  width: min(320px, 100%);
}
.toolbar .el-select {
  width: 160px;
}
.filter-note {
  width: 100%;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.table-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.table-panel {
  position: relative;
  overflow: hidden;
}
.table-panel.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  background: color-mix(in srgb, var(--jiyu-color-surface) 60%, transparent);
  content: "";
}
.state-panel {
  display: grid;
  min-height: 280px;
  place-items: center;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.user-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.user-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.user-cell span,
.muted-action {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-badge {
  display: inline-flex;
  width: max-content;
  padding: 2px 8px;
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface-soft);
  font-weight: var(--jiyu-font-weight-title);
}
.status-badge.normal {
  color: var(--jiyu-color-success);
  background: var(--jiyu-color-success-soft);
}
.status-badge.disabled {
  color: var(--jiyu-color-warning);
  background: var(--jiyu-color-warning-soft);
}
.status-badge.unverified,
.status-badge.deleted {
  color: var(--jiyu-color-muted);
}
.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
:deep(.el-table th.el-table__cell) {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-title);
  background: var(--jiyu-color-surface-soft);
}
:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell) {
  border-bottom-color: var(--jiyu-color-border);
}
@media (max-width: 760px) {
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .keyword-input,
  .toolbar .el-select {
    width: calc(50% - var(--jiyu-space-xs));
  }
  .table-panel {
    overflow-x: auto;
  }
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>