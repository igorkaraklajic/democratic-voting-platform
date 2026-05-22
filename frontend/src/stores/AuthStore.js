import { defineStore } from "pinia";

export const useAuthStore = defineStore("AuthStore", {
  state: () => ({
    isLoggedIn: false,
    token: null,  
    email: null,  
  }),
  actions: {
    restoreSession() {
      const savedToken = localStorage.getItem("user_token");
      if (savedToken) {
        this.token = savedToken;
        this.isLoggedIn = true;
      }
    },
    login(user) {
      this.token = user.token;
      this.email = user.email;
      this.isLoggedIn = true;
      localStorage.setItem("user_token", user.token);
    },
    logout() {
      this.token = null;
      this.email = null;
      this.isLoggedIn = false;
      localStorage.removeItem("user_token");
    },
  },
});
