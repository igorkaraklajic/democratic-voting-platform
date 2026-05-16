import { defineStore } from "pinia";

export const useAuthStore = defineStore("AuthStore", {
  state: () => ({
    isLoggedIn: false,
  }),
  actions: {
    restoreSession() {
      this.isLoggedIn = Boolean(localStorage.getItem("user_token"));
    },
    login(user) {
      localStorage.setItem("user_token", JSON.stringify(user));
      this.isLoggedIn = true;
    },
    logout() {
      localStorage.removeItem("user_token");
      this.isLoggedIn = false;
    },
  },
});
