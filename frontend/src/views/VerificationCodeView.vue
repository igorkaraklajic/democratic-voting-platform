<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">Verify your Account</p>
      <h1>{{ t("verification.title", "Enter Verification Code") }}</h1>

      <form class="verification-form" @submit.prevent="handleVerify">
        <div class="field">
          <label for="code">{{ t("verification.codeLabel", "Verification Code") }}</label>
          <InputText
              id="code"
              v-model="verificationCode"
              type="text"
              :placeholder="t('verification.codePlaceholder', 'Enter your code')"
              required
              autofocus
          />
        </div>

        <Button
            class="btn-primary"
            type="submit"
            :label="isLoading ? t('verification.submitLoading', 'Verifying...') : t('verification.submit', 'Verify')"
            :loading="isLoading"
        />
      </form>

      <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

      <div class="resend-section">
        <button
            v-if="!showResendForm"
            type="button"
            class="link-btn"
            @click="showResendForm = true"
        >
          {{ t("verification.noEmail", "Didn't receive an email?") }}
        </button>

        <form v-else class="resend-form" @submit.prevent="handleResendEmail">
          <div class="field">
            <label for="resend-email">{{ t("verification.emailLabel", "Email Address") }}</label>
            <InputText
                id="resend-email"
                v-model="resendEmail"
                type="email"
                :placeholder="t('verification.emailPlaceholder', 'Enter your email')"
                required
            />
          </div>

          <Button
              class="btn-primary"
              type="submit"
              :label="isResending ? t('verification.resendLoading', 'Sending...') : t('verification.resendSubmit', 'Resend Code')"
              :loading="isResending"
          />

          <p v-if="resendSuccessMessage" class="success-message">{{ resendSuccessMessage }}</p>
        </form>
      </div>

      <div class="footer-links">
        <RouterLink to="/">{{ t("verification.back", "Back") }}</RouterLink>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import InputText from "primevue/inputtext";
import { useApi } from "@/composables/useApi";

const { t } = useI18n();
const router = useRouter();
const { apiFetch } = useApi();

// States für Code-Verifizierung
const isLoading = ref(false);
const errorMessage = ref("");
const verificationCode = ref("");

// NEU: States für E-Mail-erneut-senden Formular
const showResendForm = ref(false);
const resendEmail = ref("");
const isResending = ref(false);
const resendSuccessMessage = ref("");

const handleVerify = async () => {
  isLoading.value = true;
  errorMessage.value = "";

  try {
    const code = verificationCode.value.trim();

    await apiFetch("/api/v1/authentication/verify", {
      method: "POST",
      body: JSON.stringify({ code }),
    });

    router.push({ name: "home" });
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : "Verification failed";
  } finally {
    isLoading.value = false;
  }
};

// NEU: Funktion zum erneuten Senden der E-Mail
const handleResendEmail = async () => {
  isResending.value = true;
  errorMessage.value = "";
  resendSuccessMessage.value = "";

  try {
    const email = resendEmail.value.trim();

    // Endpunkt hier ggf. an eure API anpassen
    await apiFetch("/api/v1/authentication/resend-code", {
      method: "POST",
      body: JSON.stringify({ email }),
    });

    resendSuccessMessage.value = t("verification.resendSuccess", "Code sent successfully!");
    resendEmail.value = "";
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : "Failed to resend code";
  } finally {
    isResending.value = false;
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

.verification-form {
  display: grid;
  gap: 18px;
  margin-bottom: 18px;
  margin-top: 24px;
}

/* NEU: Styling für das neue Resend-Formular (analog zur Hauptform) */
.resend-section {
  margin-top: 12px;
  margin-bottom: 18px;
}

.resend-form {
  display: grid;
  gap: 18px;
  margin-top: 12px;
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

/* NEU: Button, der wie der Footer-Link aussieht */
.link-btn {
  background: none;
  border: none;
  padding: 0;
  color: #1c8bb0;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  text-decoration: none;
}

.link-btn:hover {
  text-decoration: underline;
}

.error-message {
  font-size: 0.9rem;
  color: #d32f2f;
  margin-bottom: 18px;
}

/* NEU: Bestätigung für den User */
.success-message {
  font-size: 0.9rem;
  color: #2e7d32;
  margin-top: 4px;
}

.footer-links {
  display: flex;
  justify-content: center;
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

.footer-links a:hover {
  text-decoration: underline;
}
</style>