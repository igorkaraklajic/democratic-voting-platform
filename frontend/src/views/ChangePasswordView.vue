<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">Change Password</p>
      <h1>Change your Password</h1>

      <form class="change-password-form" @submit.prevent="handleChangePassword">
        <div class="field">
          <label for="email">Email Adress</label>
          <InputText id="email" v-model="form.email" type="email" :placeholder="'max@muster.com'" required />
        </div>

        <div class="field">
          <label for="oldPassword">Current Password</label>
          <InputText id="oldPassword" v-model="form.oldPassword" type="password" placeholder="password" required />
        </div>

        <div class="field">
          <label for="newPassword">New Password</label>
          <InputText id="newPassword" v-model="form.newPassword" type="password" :placeholder="'new password'" required />
        </div>

        <Button class="btn-primary" type="submit" :label="'Submit'" :loading="isLoading" />
      </form>

      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>
      <p v-if="successMessage" class="success-message">{{ successMessage }}</p>

      <div class="footer-links">
        <RouterLink to="/settings">Back to Settings</RouterLink>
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
import { useApi } from "@/composables/useApi";

const { t } = useI18n();
const router = useRouter();
const { apiFetch } = useApi();

const isLoading = ref(false);
const errorMessage = ref("");
const successMessage =
  ref("");

const form = reactive({
  email: "",
  oldPassword: "",
  newPassword: "",
});

const handleChangePassword = async () => {
  isLoading.value = true;
  errorMessage.value = "";
  successMessage.value = "";

  try {
    await apiFetch("/api/v1/authentication", {
      method: "PUT",
      body: JSON.stringify({
        email: form.email.trim(),
        oldPassword: form.oldPassword,
        newPassword: form.newPassword,
      }),
    });

    successMessage.value = "Success";
    form.email = "";
    form.oldPassword = "";
    form.newPassword = "";

    window.setTimeout(() => {
      router.push({ name: "settings" });
    }, 1500);
  } catch (error) {
    errorMessage.value = error.backendErrors && error.backendErrors.length > 0
      ? error.backendErrors
      : (error instanceof Error ? error.backendErrors : "Failed to change password");
  } finally {
    isLoading.value = false;
  };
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

.change-password-form {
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
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.field :deep(.p-inputtext:enabled:focus) {
  border-color: #1c8bb0;
  box: 0 0 0 3px rgba(28, 139, 176, 0.12);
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
  color: #d32f2rad;
  margin-top: 18px;
}

.success-message {
  font-size: 0.9rem;
  color: #137333;
  margin-top: 18px;
}

.footer-links {
  display: flex;
  justify-content: center;
  padding-top: 18px;
  margin-top: 22px;
  border-top: 1px solid #eeeeee;
}

.footer-links a {
  color: #1c8bb0;
  text-decoration: none;
  font-weight: 500;
}

.footer-links a:hover {
  text-decoration: underline;
}
</style>