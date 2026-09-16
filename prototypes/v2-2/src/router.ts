import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: () => import('./pages/HomePage.vue') },
    { path: '/home-brand', component: () => import('./pages/HomeBrandPage.vue') },
    { path: '/products/1', component: () => import('./pages/ProductDetailPage.vue') },
    { path: '/admin/products', component: () => import('./pages/AdminProductListPage.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

export default router
