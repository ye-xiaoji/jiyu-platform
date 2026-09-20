import { createRouter, createWebHistory } from 'vue-router'
import HomePage from './pages/HomePage.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: HomePage },
    { path: '/home-brand', component: () => import('./pages/HomeBrandPage.vue') },
    { path: '/login', component: () => import('./pages/LoginPage.vue') },
    { path: '/password-reset', component: () => import('./pages/PasswordResetPage.vue') },
    { path: '/mall', component: () => import('./pages/MallPage.vue') },
    { path: '/products/1', component: () => import('./pages/ProductDetailPage.vue') },
    { path: '/cart', component: () => import('./pages/CartPage.vue') },
    { path: '/checkout', component: () => import('./pages/CheckoutPage.vue') },
    { path: '/orders', component: () => import('./pages/OrdersPage.vue') },
    { path: '/orders/1', component: () => import('./pages/OrderDetailPage.vue') },
    { path: '/me', component: () => import('./pages/MePage.vue') },
    { path: '/community', component: () => import('./pages/CommunityPage.vue') },
    { path: '/community/publish', component: () => import('./pages/CommunityPublishPage.vue') },
    { path: '/posts/1', component: () => import('./pages/PostDetailPage.vue') },
    { path: '/posts/1/edit', component: () => import('./pages/CommunityPublishPage.vue') },
    { path: '/forum', component: () => import('./pages/ForumPage.vue') },
    { path: '/ai', component: () => import('./pages/AiPage.vue') },
    { path: '/forum/publish', component: () => import('./pages/ArticlePublishPage.vue') },
    { path: '/articles/1', component: () => import('./pages/ArticleDetailPage.vue') },
    { path: '/articles/1/edit', component: () => import('./pages/ArticlePublishPage.vue') },
    { path: '/admin/login', component: () => import('./pages/AdminLoginPage.vue') },
    { path: '/admin/change-password', component: () => import('./pages/AdminPasswordChangePage.vue') },
    { path: '/admin/', component: () => import('./pages/AdminHomePage.vue') },
    { path: '/admin/orders', component: () => import('./pages/AdminOrderListPage.vue') },
    { path: '/admin/orders/1', component: () => import('./pages/AdminOrderDetailPage.vue') },
    { path: '/admin/content', component: () => import('./pages/AdminContentPage.vue') },
    { path: '/admin/products', component: () => import('./pages/AdminProductListPage.vue') },
    { path: '/admin/products/1', component: () => import('./pages/AdminProductEditPage.vue') },
    { path: '/admin/purchase-intents', component: () => import('./pages/AdminPurchaseIntentPage.vue') },
    { path: '/admin/users', component: () => import('./pages/AdminUserListPage.vue') },
    { path: '/admin/ai', component: () => import('./pages/AdminAiPage.vue') },
    { path: '/admin/media', component: () => import('./pages/AdminMediaPage.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

export default router
