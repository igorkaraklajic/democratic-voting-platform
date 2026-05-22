<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">VoteFlow</p>
      <h1>Anmelden</h1>

      <form class="login-form" @submit.prevent="handleLogin">
        <div class="field">
          <label for="email">Benutzername</label>
          <InputText id="email" v-model="credentials.email" type="email" placeholder="Benutzername" autocomplete="username" required />
        </div>

        <div class="field">
          <label for="password">Passwort</label>
          <InputText id="password" v-model="credentials.password" type="password" placeholder="Geben Sie Ihr Passwort ein" autocomplete="current-password" required />
        </div>

        <div class="form-meta">
          <button type="button" class="text-button">Passwort vergessen?</button>
        </div>

        <Button class="btn-primary" type="submit" :label="isLoading ? 'Anmelden...' : 'Anmelden'" :loading="isLoading" />
      </form>

      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

      <div class="footer-links">
        <span>Noch kein Konto?</span>
        <RouterLink to="/register">Registrieren</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import InputText from "primevue/inputtext";
import { useAuthStore } from "@/stores/AuthStore";

const router = useRouter();
const authStore = useAuthStore();
const isLoading = ref(false);
const errorMessage = ref("");
const demoAccounts = [
  {
    email: "admin@voteflow.com",
    password: "Admin123!",
    name: "System Admin",
  },
];

const loadRegisteredAccounts = () => {
  try {
    return JSON.parse(localStorage.getItem("voteflow_registered_users") ?? "[]");
  } catch {
    return [];
  }
};

const credentials = reactive({
  email: "",
  password: "",
});

authStore.restoreSession();
if (authStore.isLoggedIn) {
  router.replace({ name: "home" });
}

const handleLogin = async () => {
  isLoading.value = true;
  errorMessage.value = "";

  try {
    await new Promise((resolve) => window.setTimeout(resolve, 300));

    const registeredAccounts = loadRegisteredAccounts();
    const matchedAccount = [...demoAccounts, ...registeredAccounts].find((account) => account.email === credentials.email && account.password === credentials.password);

    if (!matchedAccount) {
      throw new Error("Invalid email or password. Try one of the demo accounts.");
    }

    authStore.login({
      email: matchedAccount.email,
      name: matchedAccount.name ?? matchedAccount.email,
      loginMode: "mock-json",
    });

    router.push({ name: "home" });
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : "Login failed";
  } finally {
    isLoading.value = false;
  }
};
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  position: relative;
}

.auth-card {
  width: 100%;
  max-width: 560px;
  background: #ffffff;
  border: 1px solid #eeeeee;
  border-radius: 18px;
  padding: 32px;
  position: relative;
  z-index: 1;
}

h1 {
  font-size: 2rem;
  margin-bottom: 6px;
  color: #0d3241;
  font-weight: 600;
}

.eyebrow {
  font-size: 0.75rem;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: #1c8bb0;
  margin-bottom: 12px;
}

.login-form {
  display: grid;
  gap: 18px;
}

.field {
  display: grid;
  gap: 6px;
}

.field label {
  font-size: 0.9rem;
  font-weight: 500;
  color: #0d3241;
}

.field :deep(.p-inputtext) {
  padding: 12px 14px;
  border: 1px solid #d9e1e6;
  border-radius: 10px;
  font-size: 0.95rem;
  outline: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.field :deep(.p-inputtext:enabled:focus) {
  border-color: #1c8bb0;
  box-shadow: 0 0 0 3px rgba(28, 139, 176, 0.12);
}

.form-meta {
  display: flex;
  justify-content: flex-end;
}

.text-button {
  appearance: none;
  border: 0;
  background: transparent;
  padding: 0;
  color: #0d3241;
  font-size: 0.9rem;
  font-weight: 600;
  box-shadow: none;
  cursor: pointer;
  line-height: 1;
}

.text-button:hover {
  color: #1c8bb0;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.text-button:focus-visible {
  outline: none;
  color: #1c8bb0;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.btn-primary {
  padding: 12px 16px;
  background: #1c8bb0;
  color: #ffffff;
  border: none;
  border-radius: 10px;
  font-size: 0.95rem;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.btn-primary:hover:not(:disabled) {
  background: #145d78;
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.error-message {
  font-size: 0.9rem;
  color: #d32f2f;
  margin-bottom: 18px;
}

.demo-section {
  margin-bottom: 22px;
}

.demo-label {
  font-size: 0.8rem;
  color: #5f7680;
  margin-bottom: 8px;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  font-weight: 600;
}

.account-list {
  display: grid;
  gap: 8px;
}

.account-btn {
  padding: 12px 14px;
  background: #ffffff;
  border: 1px solid #d9e1e6;
  border-radius: 10px;
  text-align: left;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.account-btn:hover {
  border-color: #1c8bb0;
  box-shadow: 0 0 0 3px rgba(28, 139, 176, 0.08);
}

.account-name {
  display: block;
  font-size: 0.9rem;
  font-weight: 500;
  color: #0d3241;
}

.account-email {
  display: block;
  font-size: 0.8rem;
  color: #5f7680;
  margin-top: 2px;
}

.footer-links {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  font-size: 0.9rem;
  padding-top: 18px;
  margin-top: 22px;
  border-top: 1px solid #eeeeee;
}

.footer-links a {
  color: #1c8bb0;
  text-decoration: none;
  font-weight: 500;
}

.footer-links span {
  color: #5f7680;
}

.footer-links a:hover {
  text-decoration: underline;
}
</style>
