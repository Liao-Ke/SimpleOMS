import { createRouter, createWebHistory } from 'vue-router'
import { isAdmin, isLoggedIn } from '@/stores/auth'
import MainLayout from '@/layouts/MainLayout.vue'
import LoginView from '@/views/LoginView.vue'
import NotFoundView from '@/views/NotFoundView.vue'
import ForbiddenView from '@/views/ForbiddenView.vue'
import OrderListView from '@/views/OrderListView.vue'
import CustomerListView from '@/views/CustomerListView.vue'
import ProductListView from '@/views/admin/ProductListView.vue'
import UserListView from '@/views/admin/UserListView.vue'
import AdminOrderListView from '@/views/admin/AdminOrderListView.vue'
import InventoryListView from '@/views/admin/InventoryListView.vue'
import ReceivableListView from '@/views/admin/ReceivableListView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { guestOnly: true },
    },
    {
      path: '/',
      component: MainLayout,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          redirect: '/orders',
        },
        {
          path: 'orders',
          name: 'orders',
          component: OrderListView,
          meta: { title: '订单列表' },
        },
        {
          path: 'customers',
          name: 'customers',
          component: CustomerListView,
          meta: { title: '客户管理' },
        },
        {
          path: 'admin/products',
          name: 'admin-products',
          component: ProductListView,
          meta: { requiresAdmin: true, title: '产品管理' },
        },
        {
          path: 'admin/inventory',
          name: 'admin-inventory',
          component: InventoryListView,
          meta: { requiresAdmin: true, title: '库存管理' },
        },
        {
          path: 'admin/users',
          name: 'admin-users',
          component: UserListView,
          meta: { requiresAdmin: true, title: '用户管理' },
        },
        {
          path: 'admin/orders',
          name: 'admin-orders',
          component: AdminOrderListView,
          meta: { requiresAdmin: true, title: '全站订单' },
        },
        {
          path: 'admin/receivables',
          name: 'admin-receivables',
          component: ReceivableListView,
          meta: { requiresAdmin: true, title: '应收管理' },
        },
      ],
    },
    {
      path: '/forbidden',
      name: 'forbidden',
      component: ForbiddenView,
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: NotFoundView,
    },
  ],
})

router.beforeEach((to) => {
  const loggedIn = isLoggedIn()

  if (to.meta.requiresAuth && !loggedIn) {
    return { name: 'login' }
  }

  if (to.meta.guestOnly && loggedIn) {
    return { name: 'orders' }
  }

  if (to.meta.requiresAdmin && !isAdmin()) {
    return { name: 'forbidden' }
  }

  return true
})

export default router
