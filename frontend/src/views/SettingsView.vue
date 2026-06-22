<template>
  <div class="auth-page">
    <div class="auth-card">
      <p class="eyebrow">{{ t("common.brand") }}</p>
      <h1>{{ t("settings.title") }}</h1>
      <p class="page-copy">{{ t("settings.subtitle") }}</p>

      <div class="register-form">
        <div class="field">
          <label>{{ t("settings.profile") }}</label>

          <div v-if="!isEditingUsername" class="profile-row">
            <div class="profile-name-wrap">
              <h1>{{ currentUsername }}</h1>
            </div>
            <Button icon="pi pi-pencil" class="p-button-rounded p-button-text" @click="startEditing" :disabled="isLoadingUsername" />
          </div>

          <div v-else class="profile-edit-container">
            <div class="profile-edit-row">
              <InputText v-model="editForm.username" type="text" class="profile-edit-input" required />
              <Button icon="pi pi-check" class="p-button-rounded p-button-success p-button-text" :loading="isUpdatingUsername" @click="handleSaveUsername" />
              <Button icon="pi pi-times" class="p-button-rounded p-button-danger p-button-text" :disabled="isUpdatingUsername" @click="cancelEditing" />
            </div>
            <p class="profile-note">{{ t("settings.profileNote") }}</p>
          </div>
        </div>

        <div class="field">
          <label for="language-select">{{ t("settings.language") }}</label>
          <Select id="language-select" v-model="currentLanguage" :options="languageOptions" option-label="label" option-value="value" class="w-full" />
        </div>

        <div v-if="globalErrorMessage" class="error-panel error-panel--spaced field-full form-section" role="alert">
          <h5>{{ globalErrorMessage }}</h5>
          <ul v-if="backendErrors.length > 0">
            <li v-for="(err, index) in backendErrors" :key="index">
              {{ formatErrorMessage(err) }}
            </li>
          </ul>
        </div>

        <div class="field">
          <router-link to="/settings/change-password" class="btn-primary settings-link-button">
            {{ t("settings.changePassword") }}
          </router-link>
        </div>

        <div class="field">
          <Button
            class="btn-danger"
            type="button"
            severity="danger"
            :disabled="isDeletingAccount"
            :label="isDeletingAccount ? t('settings.deleteAccountLoading') : t('settings.deleteAccount')"
            @click="handleDeleteAccount"
          />
        </div>
      </div>

      <p v-if="deleteAccountError" class="error-message">{{ deleteAccountError }}</p>

      <div class="footer-links">
        <span>{{ t("settings.footerBrand") }}</span>
        <router-link to="/Home">
          {{ t("common.actions.backHome") }}
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, reactive, watch } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter } from "vue-router";

import { useApi } from "@/composables/useApi";
import { useAuthStore } from "@/stores/AuthStore";
import { useSettingsStore } from "@/stores/SettingsStore";

const { t } = useI18n();
const router = useRouter();
const authStore = useAuthStore();
const settingsStore = useSettingsStore();
const { apiFetch } = useApi();
const isDarkMode = ref("light");
const currentLanguage = ref(settingsStore.locale);
const isDeletingAccount = ref(false);
const deleteAccountError = ref("");

const globalErrorMessage = ref("");
const backendErrors = ref([]);

const currentUsername = ref(t("settings.loading"));
const isEditingUsername = ref(false);
const isUpdatingUsername = ref(false);
const usernameError = ref("");
const editForm = reactive({ username: "" });

onMounted(async () => {
  try {
    const userDto = await apiFetch("/api/v1/authentication", {
      method: "GET",
    });

    if (userDto && userDto.userName) {
      currentUsername.value = userDto.userName;

      if (authStore.user) {
        authStore.user.username = userDto.userName;
      }
    }
  } catch (error) {
    console.error("Failed to load username from backend:", error);
    currentUsername.value = t("settings.errorLoadingUsername");
  }
});

watch(currentLanguage, (newLanguage) => {
  changeLanguage(newLanguage);
});

const startEditing = () => {
  globalErrorMessage.value = "";
  usernameError.value = "";
  editForm.username = currentUsername.value;
  isEditingUsername.value = true;
};

const cancelEditing = () => {
  isEditingUsername.value = false;
  usernameError.value = "";
};

const handleSaveUsername = async () => {
  if (isUpdatingUsername.value) return;

  const inputName = editForm.username;
  usernameError.value = "";

  if (!inputName) {
    globalErrorMessage.value = t("settings.changeUsernameFailed");
    backendErrors.value = [t("register.errors.usernameEmpty")];
    return;
  }
  if (inputName.length > 20) {
    globalErrorMessage.value = t("settings.changeUsernameFailed");
    backendErrors.value = [t("register.errors.usernameLength")];
    return;
  }

  isUpdatingUsername.value = true;

  try {
    const updatedUserDto = await apiFetch("/api/v1/authentication/changeUserName", {
      method: "PUT",
      body: JSON.stringify({
        userName: inputName,
      }),
    });

    if (updatedUserDto && updatedUserDto.userName) {
      currentUsername.value = updatedUserDto.userName;
      if (authStore.user) authStore.user.username = updatedUserDto.userName;
    }

    isEditingUsername.value = false;
  } catch (error) {
    globalErrorMessage.value = error.message || t("settings.changeUsernameFailed");
    if (Array.isArray(error?.backendErrors)) {
      backendErrors.value = error.backendErrors;
    }
  } finally {
    isUpdatingUsername.value = false;
  }
};

const themeOptions = computed(() => [
  { label: t("settings.theme.light"), value: "light", icon: "pi pi-sun" },
  { label: t("settings.theme.dark"), value: "dark", icon: "pi pi-moon" },
]);

const languageOptions = computed(() => [
  { label: t("settings.languageOptions.en"), value: "en" },
  { label: t("settings.languageOptions.de"), value: "de" },
  { label: t("settings.languageOptions.ch"), value: "ch" },
]);

const toggleTheme = () => {
  console.log("Theme changed to:", isDarkMode.value);
};

const changeLanguage = (locale) => {
  const validLocales = ["en", "de", "ch"];
  if (validLocales.includes(locale)) {
    settingsStore.setLocale(locale);
  } else {
    console.error("Invalid language attempted");
  }
};

function formatErrorMessage(backendError) {
  if (typeof backendError === "string") {
    return backendError;
  }
  if (backendError && typeof backendError === "object") {
    return backendError.message || backendError.defaultMessage || Object.values(backendError).join(" ");
  }
  return String(backendError);
}

const handleDeleteAccount = async () => {
  if (isDeletingAccount.value) {
    return;
  }

  const confirmed = window.confirm(t("settings.deleteAccountConfirm"));
  if (!confirmed) {
    return;
  }

  isDeletingAccount.value = true;
  deleteAccountError.value = "";

  try {
    await apiFetch("/api/v1/authentication", {
      method: "DELETE",
    });

    authStore.logout();
    await router.replace({ name: "login" });
  } catch (error) {
    deleteAccountError.value = error instanceof Error && error.message ? error.message : t("settings.deleteAccountError");
  } finally {
    isDeletingAccount.value = false;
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

.field-full {
  grid-column: 1 / -1;
}
.form-section {
  width: min(100%, 960px);
  margin: 0 auto;
  padding: 0.25rem 0.25rem 1rem;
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

.btn-danger {
  padding: 12px 16px;
  background: #d32f2f;
  color: #ffffff;
  border: none;
  border-radius: 10px;
  font-size: 0.95rem;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.btn-danger:hover:not(:disabled) {
  background: #a42121;
}

.btn-primary:disabled,
.btn-danger:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.error-message {
  color: #d32f2f;
  font-size: 0.9rem;
  margin-top: 14px;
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

/* Ergänzung für die statische Profil-Anzeige im selben Look wie die Input-Felder */
.profile-display-box {
  padding: 12px 14px;
  border: 1px solid #d9e1e6;
  border-radius: 10px;
  font-size: 0.95rem;
  background-color: #f8fafc;
  color: #0d3241;
  font-weight: 600;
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

.error-panel h5 {
  font-size: 1rem;
  margin: 0 0 0.5rem;
}

.error-panel ul {
  margin: 0.5rem 0 0;
  padding-left: 1.25rem;
}

.error-panel--spaced {
  margin-top: 12px;
}

.profile-row,
.profile-edit-row {
  display: flex;
  gap: 8px;
  align-items: center;
}

.profile-name-wrap {
  flex-grow: 1;
}

.profile-name-wrap h1 {
  font-size: 1.25rem;
}

.profile-edit-input {
  flex-grow: 1;
}

.profile-note {
  margin-top: 6px;
}

.settings-link-button {
  text-align: center;
  text-decoration: none;
}

/* Language Selector Styling */
:deep(.p-select) {
  width: 100%;
}

:deep(.p-select .p-select-label) {
  padding: 12px 14px;
}

:deep(.p-select.p-component) {
  background-color: #ffffff;
  border: 1px solid #d9e1e6;
  border-radius: 10px;
}

:deep(.p-select:not(.p-disabled).p-focus .p-select-label) {
  background-color: #ffffff;
}

:deep(.p-select:not(.p-disabled).p-component:hover) {
  border-color: #1c8bb0;
}

:deep(.p-select.p-component.p-focus) {
  border-color: #1c8bb0;
  box-shadow: 0 0 0 0.2rem rgba(28, 139, 176, 0.2);
}

:deep(.p-select .p-select-trigger) {
  color: #0d3241;
}

:deep(.p-select-dropdown-icon) {
  color: #5f7680;
}

:deep(.p-select-items-wrapper) {
  max-height: 200px;
}

:deep(.p-select-item) {
  padding: 10px 14px;
  font-size: 0.95rem;
  color: #0d3241;
}

:deep(.p-select-item:hover) {
  background-color: #e8f4f8;
}

:deep(.p-select-item.p-highlight) {
  background-color: #1c8bb0;
  color: #ffffff;
}

:deep(.p-select-empty-message) {
  padding: 10px 14px;
  color: #5f7680;
}
</style>
