import { createApp } from "vue";
import { createPinia } from "pinia";
import ElementPlus from "element-plus";
import "element-plus/dist/index.css";
import "@jiyu/theme/tokens.css";
import { configureAuth } from "@jiyu/api-client";
import App from "./App.vue";
import { router } from "./router";
import { useAuthStore } from "./stores/auth";

const pinia = createPinia();
const auth = useAuthStore(pinia);
configureAuth({
  getAccessToken: () => auth.session?.accessToken ?? null,
  getRefreshToken: () => auth.session?.refreshToken ?? null,
  onTokensRefreshed: (tokens) => auth.save(tokens),
  onUnauthorized: () => {
    auth.clear();
    void router.push("/login");
  },
});

createApp(App).use(pinia).use(ElementPlus).use(router).mount("#app");
