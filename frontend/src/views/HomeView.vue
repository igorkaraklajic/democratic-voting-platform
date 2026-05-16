<template>
  <div>
    <h1>Homepage</h1>

    <Button label="Logout" severity="secondary" @click="handleLogout" />

    <router-link to="/create">
      <Button label="Create Election" />
    </router-link>

    <router-link to="/inputs">
      <Button label="View Inputs" />
    </router-link>

    <router-link to="/electionList">
      <Button label="View Elections" />
    </router-link>
  </div>
</template>

<script setup>
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/AuthStore";

const router = useRouter();
const authStore = useAuthStore();

const handleLogout = () => {
  authStore.logout();
  router.push({ name: "login" });
};
</script>
