<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">{{ t("register.brand") }}</p>
      <h1>{{ t("register.title") }}</h1>

      <form class="register-form" @submit.prevent="handleRegister">
        <div class="field">
          <label for="email">{{ t("register.emailLabel") }}</label>
          <InputText id="email" v-model="form.email" type="email" :placeholder="t('register.emailPlaceholder')" autocomplete="email" required />
        </div>

        <div class="field">
          <label for="password">{{ t("register.passwordLabel") }}</label>
          <InputText id="password" v-model="form.password" type="password" :placeholder="t('register.passwordPlaceholder')" autocomplete="new-password" minlength="8" required />
        </div>

        <div class="field">
          <label for="confirmPassword">{{ t("register.confirmPasswordLabel") }}</label>
          <InputText id="confirmPassword" v-model="form.confirmPassword" type="password" :placeholder="t('register.confirmPasswordPlaceholder')" autocomplete="new-password" minlength="8" required />
        </div>

        <Button class="btn-primary" type="submit" :label="isLoading ? t('register.submitLoading') : t('register.submit')" :loading="isLoading" />
      </form>

      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>
      <p v-if="successMessage" class="success-message">{{ successMessage }}</p>

      <div class="footer-links">
        <span>{{ t("register.alreadyRegistered") }}</span>
        <RouterLink to="/">{{ t("register.loginLink") }}</RouterLink>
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

const { t } = useI18n();
const router = useRouter();
const isLoading = ref(false);
const errorMessage = ref("");
const successMessage = ref("");

const form = reactive({
  email: "",
  password: "",
  confirmPassword: "",
});

const loadRegisteredAccounts = () => {
  try {
    return JSON.parse(localStorage.getItem("voteflow_registered_users") ?? "[]");
  } catch {
    return [];
  }
};

const saveRegisteredAccount = async (account) => {
  // Replace the saveRegisteredAccount call with this:
  try {
    const response = await fetch('/api/v1/authentication/register', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        email: form.email,
        password: form.password,
      }),
    });

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}));
      throw new Error(errorData.message || 'Registration failed');
    }

    const data = await response.json();
    successMessage.value = t("register.messages.success");
  } catch (error) {
    errorMessage.value = error.message;
  }

};

const isDemoAccountEmail = (email) => email.toLowerCase() === "admin@voteflow.com";

const handleRegister = async () => {
  isLoading.value = true;
  errorMessage.value = "";
  successMessage.value = "";

  try {
    await new Promise((resolve) => window.setTimeout(resolve, 300));

    const email = form.email.trim();

    if (form.password !== form.confirmPassword) {
      throw new Error(t("register.errors.passwordsMismatch"));
    }

    if (form.password.length < 8) {
      throw new Error(t("register.errors.passwordTooShort"));
    }

    if (isDemoAccountEmail(email)) {
      throw new Error(t("register.errors.emailTaken"));
    }

    const existingAccounts = loadRegisteredAccounts();
    const alreadyRegistered = existingAccounts.some((storedAccount) => storedAccount.email.toLowerCase() === email.toLowerCase());

    if (alreadyRegistered) {
      throw new Error(t("register.errors.emailTaken"));
    }

    saveRegisteredAccount({
      email,
      password: form.password,
    });

    successMessage.value = t("register.messages.success");

    form.email = "";
    form.password = "";
    form.confirmPassword = "";

    window.setTimeout(() => {
      router.push({ name: "login" });
    }, 900);
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : t("register.errors.failed");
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

.page-copy {
  color: #5f7680;
  margin-bottom: 22px;
  line-height: 1.5;
}

.register-form {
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

.helper-text {
  font-size: 0.85rem;
  color: #5f7680;
  line-height: 1.45;
  margin-top: -2px;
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
  margin-top: 18px;
}

.success-message {
  font-size: 0.9rem;
  color: #137333;
  margin-top: 18px;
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
