<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">{{ t("login.brand") }}</p>
      <h1>{{ t("login.title") }}</h1>

      <form class="login-form" @submit.prevent="handleLogin">
        <div class="field">
          <label for="email">{{ t("login.emailLabel") }}</label>
          <InputText id="email" v-model="credentials.email" type="email" :placeholder="t('login.emailPlaceholder')" autocomplete="username" required />
        </div>

        <div class="field">
          <label for="password">{{ t("login.passwordLabel") }}</label>
          <InputText id="password" v-model="credentials.password" type="password" :placeholder="t('login.passwordPlaceholder')" autocomplete="current-password" required />
        </div>

        <div class="form-meta">
          <RouterLink to="/code" class="meta-link">
            {{ t("login.verifyCodeLink", "Verification Code") }}
          </RouterLink>
          <!--
          <div class="form-meta">
            <button type="button" class="text-button">{{ t("login.forgotPassword") }}</button>
          </div> -->
        </div>



        <Button class="btn-primary" type="submit" :label="isLoading ? t('login.submitLoading') : t('login.submit')" :loading="isLoading" />
      </form>

      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

      <div class="footer-links">
        <span>{{ t("login.noAccount") }}</span>
        <RouterLink to="/register">{{ t("login.register") }}</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import InputText from "primevue/inputtext";
import { useAuthStore } from "@/stores/AuthStore";
import { useApi } from "@/composables/useApi";

const { t } = useI18n();
const router = useRouter();
const authStore = useAuthStore();
const { apiFetch } = useApi();

const isLoading = ref(false);
const errorMessage = ref("");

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
    const email = credentials.email.trim();

    const jwtToken = await apiFetch("/api/v1/authentication", {
      method: "POST",
      body: JSON.stringify({
        email,
        password: credentials.password,
      }),
    });

    if (!jwtToken) {
      throw new Error("No token received from backend.");
    }

    authStore.login({
      email,
      token: jwtToken,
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
  justify-content: space-between;
  display: flex;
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
