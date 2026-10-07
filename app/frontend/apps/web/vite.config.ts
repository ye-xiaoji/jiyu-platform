import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        // 手动分包：Element Plus 全量 CSS/组件体积大，按"组件名"拆 chunk 让首屏只加载用到的部分；
        // Vditor（Markdown 编辑器）只有文章编辑页使用，单独拆出避免进入公共 vendor。
        manualChunks(id) {
          if (!id.includes("node_modules")) return;
          if (/[\/]node_modules[\/](vue|vue-router|pinia)([\/]|$)/.test(id)) {
            return "vendor-vue";
          }
          const elementPlusComponent = id.match(
            /[\/]node_modules[\/]element-plus[\/]es[\/]components[\/]([^\/]+)/,
          )?.[1];
          if (elementPlusComponent) return `element-plus-${elementPlusComponent}`;
          if (
            id.includes("/node_modules/element-plus/") ||
            id.includes("\node_modules\element-plus\\")
          ) {
            return "vendor-element-plus";
          }
          if (id.includes("/node_modules/vditor/") || id.includes("\node_modules\vditor\\")) {
            return "vendor-vditor";
          }
        },
      },
    },
  },
  server: {
    proxy: {
      // /api 代理目标从环境变量读取：本地联调默认 8084，隔离复核实例用 VITE_API_PROXY_TARGET 覆盖，不改配置文件
      "/api": {
        target: process.env.VITE_API_PROXY_TARGET ?? "http://localhost:8084",
        changeOrigin: true,
      },
    },
  },
});
