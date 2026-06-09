import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "@/stores/AuthStore";
import HomeView from "@/views/HomeView.vue";
import CreateEditElectionView from "@/views/CreateEditElectionView.vue";
import ReviewView from "@/views/ReviewView.vue";
import LoginView from "@/views/LoginView.vue";
import RegisterView from "@/views/RegisterView.vue";
import InputsView from "@/views/InputsView.vue";
import ElectionListView from "@/views/ElectionListView.vue";
import SettingsView from "@/views/SettingsView.vue";
import VoterView from "@/views/VoterView.vue";
import ThankYouView from "@/views/ThankYouView.vue";
import KeyDisplayView from "@/views/KeyDisplayView.vue";
import ChangePasswordView from "@/views/ChangePasswordView.vue";
import VerificationCodeView from "@/views/VerificationCodeView.vue";
import ResultView from "@/views/ResultView.vue";

const routes = [
  {
    path: "/",
    name: "login",
    component: LoginView,
    meta: { requiresAuth: false },
  },
  {
    path: "/register",
    name: "register",
    component: RegisterView,
    meta: { requiresAuth: false },
  },
  {
    path: "/code",
    name: "verification-code",
    component: VerificationCodeView,
    meta: { requiresAuth: false },
  },
  {
    path: "/home",
    name: "home",
    component: HomeView,
    meta: { requiresAuth: true },
  },
  {
    path: "/createEdit/:id?",
    name: "createEdit",
    component: CreateEditElectionView,
    meta: { requiresAuth: true },
  },
  {
    path: "/code",
    name: "verification-code",
    component: VerificationCodeView,
    meta: { requiresAuth: false },
  },
  {
    path: "/review/:id",
    name: "review",
    component: ReviewView,
    meta: { requiresAuth: true },
  },
  {
    path: "/results/:id",
    name: "results",
    component: ResultView,
    meta: { requiresAuth: true },
  },
  {
    path: "/inputs",
    name: "inputs",
    component: InputsView,
    meta: { requiresAuth: true },
  },
  {
    path: "/electionList",
    name: "electionList",
    component: ElectionListView,
    meta: { requiresAuth: true },
  },
  {
    path: "/settings",
    name: "settings",
    component: SettingsView,
    meta: { requiresAuth: true },
  },
  {
    path: "/settings/change-password",
    name: "change-password",
    component: ChangePasswordView,
    meta: { requiresAuth: true },
  },
  {
    path: "/verify",
    name: "voter",
    component: VoterView,
    meta: { requiresAuth: false },
  },
  {
    path: "/thank-you",
    name: "thank-you",
    component: ThankYouView,
    meta: { requiresAuth: false },
  },
  {
    path: "/key-display",
    name: "key-display",
    component: KeyDisplayView,
    meta: { requiresAuth: true },
  },
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

router.beforeEach((to) => {
  const authStore = useAuthStore();
  authStore.restoreSession();

  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return { name: "login" };
  }

  if (to.name === "login" && authStore.isLoggedIn) {
    return { name: "home" };
  }

  if (to.name === "register" && authStore.isLoggedIn) {
    return { name: "home" };
  }

  return true;
});

export default router;
