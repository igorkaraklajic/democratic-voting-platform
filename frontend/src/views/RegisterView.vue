<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">{{ t("register.brand") }}</p>
      <h1 id="register-heading">{{ t("register.title") }}</h1>

      <form class="register-form" @submit.prevent="handleRegister">
        <div class="field">
          <label for="email">{{ t("register.emailLabel") }}</label>
          <InputText id="email" v-model="form.email" type="email" :placeholder="t('register.emailPlaceholder')" autocomplete="email" required />
        </div>

        <div class="field">
          <label for="username">{{ t("register.usernameLabel") }}</label>
          <InputText id="username" v-model="form.userName" type="text" :placeholder="t('register.usernamePlaceholder')" autocomplete="username" required />
        </div>

        <div class="field">
          <label for="password">{{ t("register.passwordLabel") }}</label>
          <InputText id="password" v-model="form.password" type="password" :placeholder="t('register.passwordPlaceholder')" autocomplete="new-password" required />
          <p v-if="passwordStrength" class="password-strength" :class="passwordStrength.className">
            {{ t("changePassword.passwordStrength") }}: {{ passwordStrength.label }} ({{ passwordStrength.entropy.toFixed(1) }} bits)
          </p>
        </div>

        <div class="field">
          <label for="confirmPassword">{{ t("register.confirmPasswordLabel") }}</label>
          <InputText id="confirmPassword" v-model="form.confirmPassword" type="password" :placeholder="t('register.confirmPasswordPlaceholder')" autocomplete="new-password" required />
        </div>

        <Button id="register-submit" class="btn-primary" type="submit" :label="isLoading ? t('register.submitLoading') : t('register.submit')" :loading="isLoading" :disabled="isLoading" />
      </form>

      <div v-if="globalErrorMessage" id="register-error" class="error-panel error-panel--spaced form-section field-full" role="alert">
        <h5>{{ globalErrorMessage }}</h5>
        <ul v-if="backendErrors.length > 0" class="error-list">
          <li v-for="(err, index) in backendErrors" :key="index">
            {{ formatErrorMessage(err) }}
          </li>
        </ul>
      </div>

      <div class="footer-links">
        <span>{{ t("register.alreadyRegistered") }}</span>
        <RouterLink id="register-login-link" to="/">{{ t("register.loginLink") }}</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import InputText from "primevue/inputtext";
import zxcvbn from "zxcvbn";
import { useApi } from "@/composables/useApi";

//=================
// Variables
//=================
const { t } = useI18n();
const router = useRouter();
const { apiFetch } = useApi();

const isLoading = ref(false);
const errorMessages = ref([]);
const globalErrorMessage = ref("");
const backendErrors = ref([]);

const form = reactive({
  email: "",
  userName: "",
  password: "",
  confirmPassword: "",
});

const passwordStrength = computed(() => {
  const password = form.password;

  if (!password) {
    return null;
  }

  const result = zxcvbn(password);
  const entropy = Math.log2(Math.max(Number(result.guesses) || 1, 1));

  if (entropy >= 60) {
    return {
      className: "strength-good",
      label: t("changePassword.strength.good"),
      entropy,
    };
  }

  if (entropy >= 40) {
    return {
      className: "strength-okay",
      label: t("changePassword.strength.okay"),
      entropy,
    };
  }

  return {
    className: "strength-bad",
    label: t("changePassword.strength.bad"),
    entropy,
  };
});

//=================
// Functions
//=================
function handleRegister() {
  return (async () => {
    if (isLoading.value) {
      return;
    }

    isLoading.value = true;
    errorMessages.value = [];

    const registrationData = validateRegistrationForm();
    if (!registrationData) {
      isLoading.value = false;
      return;
    }

    try {
      await apiFetch("/api/v1/authentication/register", {
        method: "POST",
        body: JSON.stringify(registrationData),
      });

      form.password = "";
      form.confirmPassword = "";
      await router.push({ name: "verification-code" });

    } catch (error) {
      const fullMessage = error.message || t("register.errors.failed");
      
      if (fullMessage.includes("\n")) {
        const lines = fullMessage.split("\n");
        globalErrorMessage.value = lines[0];
        backendErrors.value = lines.slice(1).filter(line => line.trim() !== "");
      } else {
        globalErrorMessage.value = fullMessage;
        backendErrors.value = [];
      }
    } finally {
      isLoading.value = false;
    }


  })();
}

function validateRegistrationForm() {
  const errors = [];

  if (form.password !== form.confirmPassword) {
    errors.push(t("register.errors.passwordsMismatch"));
  }

  if (!form.userName) {
    errors.push(t("register.errors.usernameEmpty"));
  } else if (form.userName.length < 4 || form.userName.length > 20) {
    errors.push(t("register.errors.usernameLength"));
  }

  if (errors.length > 0) {
    globalErrorMessage.value = t("register.errors.failed");
    backendErrors.value = errors;
    return null;
  }

  return {
    email: form.email.trim(),
    userName: form.userName,
    password: form.password,
  };
}

function extractErrorMessages(error) {
  const backendErrors = Array.isArray(error?.backendErrors) ? error.backendErrors : [];
  const messages = backendErrors.map(formatBackendError).filter(Boolean);

  if (messages.length === 0 && error instanceof Error && error.message) {
    messages.push(error.message);
  }

  if (messages.length === 0) {
    messages.push(t("register.errors.failed"));
  }

  return [...new Set(messages)];
}

function formatBackendError(backendError) {
  if (typeof backendError === "string") {
    return backendError;
  }

  if (backendError && typeof backendError === "object") {
    if (typeof backendError.message === "string") {
      return backendError.message;
    }

    if (typeof backendError.defaultMessage === "string") {
      return backendError.defaultMessage;
    }

    return Object.values(backendError)
      .filter((value) => typeof value === "string")
      .join(" ");
  }

  return String(backendError);
}

function formatErrorMessage(backendError) {
  if (typeof backendError === "string") {
    return backendError;
  }
  if (backendError && typeof backendError === "object") {
    return backendError.message || backendError.defaultMessage || Object.values(backendError).join(" ");
  }
  return String(backendError);
}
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

.password-strength {
  font-size: 0.84rem;
  font-weight: 600;
  margin-top: -2px;
}

.strength-good {
  color: #137333;
}

.strength-okay {
  color: #b26a00;
}

.strength-bad {
  color: #d32f2f;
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

.error-list {
  margin: 0;
  padding-left: 18px;
}

.error-list li + li {
  margin-top: 6px;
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

.error-panel {
  background: #fff4f4;
  border: 1px solid #f2b8b8;
  border-left: 4px solid #e32733;
  border-radius: 6px;
  color: #7f1d1d;
  margin-bottom: 20px;
  padding: 1rem;
}

.error-panel--spaced {
  margin-top: 24px !important; 
}

.error-panel h5 {
  font-size: 1rem;
  margin: 0 0 0.5rem;
}

.error-panel ul {
  margin: 0.5rem 0 0;
  padding-left: 1.25rem;
}

.field-full {
  grid-column: 1 / -1;
}
.form-section {
  width: min(100%, 960px);
  margin: 0 auto;
  padding: 0.25rem 0.25rem 1rem;
}
</style>
