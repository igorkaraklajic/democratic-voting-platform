import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import CreateElectionView from '@/views/CreateElectionView.vue'
import ReviewView from '@/views/ReviewView.vue'
import LoginView from '@/views/LoginView.vue'
import RegisterView from '@/views/RegisterView.vue'
import VoteView from '@/views/VoteView.vue'
import InputsView from "@/views/InputsView.vue";
import ElectionListView from "@/views/ElectionListView.vue";

const routes = [
  { 
    path: '/', 
    name: 'login',
    component: LoginView 
  },
  { 
    path: '/home', 
    name: 'home',
    component: HomeView 
  },
  { 
    path: '/register', 
    name: 'register',
    component: RegisterView 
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
  }, 
  { 
    path: '/vote/:id', 
    name: 'vote',
    component: VoteView 
  },
  {
    path: "/inputs",
    name: "inputs",
    component: InputsView,
  },
  {
    path: "/electionList",
    name: "electionList",
    component: ElectionListView,
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

export default router;
