<template>
  <div class="auth-page">
    <div class="auth-card">
      <!-- Eyebrow & Header exakt wie auf der Register-Page -->
      <p class="eyebrow">VoteFlow</p>
      <h1>{{ t("settings.title") }}</h1>
      <p class="page-copy">{{ t("settings.subtitle") }}</p>

      <!-- Section 1: Profile Details & Actions im Grid der Register-Form -->
      <div class="register-form">
        
        <!-- Das Profil-Feld nutzt das Design eines typischen Formular-Feldes -->
        <div class="field">
          <label>{{ t("settings.profile") }}</label>
          <!-- Wir nutzen ein InputText-ähnliches Read-Only-Styling für den Namen, damit es perfekt ins Raster passt -->
          <div class="profile-display-box">
            {{ profileName }}
          </div>
        </div>

        <!-- Buttons exakt untereinander gereiht im Grid -->
        <div class="field" style="margin-top: 6px;">
          <button class="btn-primary" @click="handleChangeUsername">
            {{ t("settings.changeUsername") }}
          </button>
        </div>

        <div class="field">
          <router-link
            to="/settings/change-password"
            class="btn-primary"
            style="text-align: center; text-decoration: none;"
          >
            {{ t("settings.changePassword") }}
          </router-link>
        </div>

        <div class="field">
          <button class="btn-danger" type="button" :disabled="isDeletingAccount" @click="handleDeleteAccount">
            {{ isDeletingAccount ? t("settings.deleteAccountLoading") : t("settings.deleteAccount") }}
          </button>
        </div>
      </div>

      <p v-if="deleteAccountError" class="error-message">{{ deleteAccountError }}</p>

      <!-- Section 2: App Preferences (Theme & Language) - AUSKOMMENTIERT BEIBEHALTEN -->
      <!-- 
      <div class="register-form" style="margin-top: 18px;">
        <div class="field">
          <label><strong>{{ t("settings.appearance") }}</strong></label>
          <SelectButton v-model="isDarkMode" :options="themeOptions" optionLabel="label" optionValue="value" @change="toggleTheme">
            <template #option="slotProps">
              <i :class="slotProps.option.icon" style="margin-right: 0.5rem"></i>
              <span>{{ slotProps.option.label }}</span>
            </template>
          </SelectButton>
        </div>

        <div class="field">
          <label><strong>{{ t("settings.language") }}</strong></label>
          <Select v-model="currentLanguage" :options="languageOptions" optionLabel="label" optionValue="value" @change="changeLanguage" />
        </div>
      </div>
      -->

      <!-- Section 3: Navigation / Actions im originalen Footer-Links-Style -->
      <div class="footer-links">
        <span>VoteFlow Settings</span>
        <router-link to="/Home">
          {{ t("common.actions.backHome") }}
        </router-link>
      </div>
      
      <!-- AUSKOMMENTIERTER ALTER BUTTON BEIBEHALTEN -->
      <!--
      <div class="register-form" style="margin-top: 18px;">
        <div class="field">
          <button class="btn-primary" @click="saveSettings">
            {{ t("common.actions.saveChanges") }}
          </button>
        </div>
      </div>
      -->
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter } from "vue-router";
import SelectButton from "primevue/selectbutton";
import { useApi } from "@/composables/useApi";
import { useAuthStore } from "@/stores/AuthStore";
import { useSettingsStore } from "@/stores/SettingsStore";

const { t } = useI18n();
const router = useRouter();
const authStore = useAuthStore();
const settingsStore = useSettingsStore();
const { apiFetch } = useApi();
const profileName = computed(() => t("settings.profileName"));
const isDarkMode = ref("light");
const currentLanguage = ref(settingsStore.locale);
const isDeletingAccount = ref(false);
const deleteAccountError = ref("");

const themeOptions = computed(() => [
  { label: t("settings.theme.light"), value: "light", icon: "pi pi-sun" },
  { label: t("settings.theme.dark"), value: "dark", icon: "pi pi-moon" },
]);

const languageOptions = computed(() => [
  { label: "English", value: "en" },
  { label: "Deutsch", value: "de" },
  { label: "中文", value: "ch" },
]);

const toggleTheme = () => {
  console.log("Theme changed to:", isDarkMode.value);
};

const changeLanguage = () => {
  const validLocales = ['en', 'de', 'ch'];
  if (validLocales.includes(currentLanguage.value)) {
    settingsStore.setLocale(currentLanguage.value);
  } else {
    console.error("Invalid language attempted");
  }
};

const handleChangePassword = () => {
  console.log("Password change triggered");
};
const handleChangeUsername = () => {
  console.log("Username change triggered");
};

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
    deleteAccountError.value = error instanceof Error && error.message
        ? error.message
        : t("settings.deleteAccountError");
  } finally {
    isDeletingAccount.value = false;
  }
};


const saveSettings = () => {
  console.log("Settings saved");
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
</style>