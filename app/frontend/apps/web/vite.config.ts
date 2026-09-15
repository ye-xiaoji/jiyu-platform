import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes("node_modules")) return;
          if (/[\\/]node_modules[\\/](vue|vue-router|pinia)([\\/]|$)/.test(id)) {
            return "vendor-vue";
          }
          const elementPlusComponent = id.match(
            /[\\/]node_modules[\\/]element-plus[\\/]es[\\/]components[\\/]([^\\/]+)/,
          )?.[1];
          if (elementPlusComponent) return `element-plus-${elementPlusComponent}`;
          if (
            id.includes("/node_modules/element-plus/") ||
            id.includes("\\node_modules\\element-plus\\")
          ) {
            return "vendor-element-plus";
          }
          if (id.includes("/node_modules/vditor/") || id.includes("\\node_modules\\vditor\\")) {
            return "vendor-vditor";
          }
        },
      },
    },
  },
  server: {
    proxy: {
      "/api": {
        target: process.env.VITE_API_PROXY_TARGET ?? "http://localhost:8084",
        changeOrigin: true,
      },
    },
  },
});
