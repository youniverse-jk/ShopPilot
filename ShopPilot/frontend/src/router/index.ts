import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

export default createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
    { path: '/orders', name: 'orders', component: () => import('../views/OrdersView.vue') },
    { path: '/after-sales', name: 'after-sales', component: () => import('../views/AfterSalesView.vue') },
    { path: '/tickets', name: 'tickets', component: () => import('../views/TicketsView.vue') },
    { path: '/policies', name: 'policies', component: () => import('../views/PoliciesView.vue') },
    { path: '/agent', name: 'agent', component: () => import('../views/AgentView.vue') },
    { path: '/admin', name: 'admin', component: () => import('../views/AdminView.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})
