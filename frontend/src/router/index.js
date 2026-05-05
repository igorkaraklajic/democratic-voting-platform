import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import CreateElectionView from '@/views/CreateElectionView.vue'
import ReviewView from '@/views/ReviewView.vue'

const routes = [
  { 
    path: '/', 
    name: 'home',
    component: HomeView 
  },
  { 
    path: '/create', 
    name: 'create',
    component: CreateElectionView 
  }, 
  { 
    path: '/review/:id', 
    name: 'review',
    component: ReviewView 
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

export default router