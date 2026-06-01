<template>
  <div class="settings-page">
    <!-- Header -->
    <div class="page-header">
      <h1>{{ t("settings.title") }}</h1>
      <p>{{ t("settings.subtitle") }}</p>
    </div>

    <!-- Section 1: Profile Details -->
    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <h2>{{ t("settings.profile") }}</h2>
          <h3>{{ profileName }}</h3>
        </div>

        <div class="field">
          <button class="btn-primary" @click="handleChangeUsername">
            {{ t("settings.changeUsername") }}
          </button>
        </div>
        <div class="field">
          <router-link
              to="/settings/change-password"
              class="btn-primary">
            {{ t("settings.changePassword") }}
          </router-link>
        </div>
      </div>
    </div>

    <!-- Section 2: App Preferences (Theme & Language) -->
    <div class="form-section">
      <div class="form-grid">
        <div class="field">
          <h2>
            <strong>{{ t("settings.appearance") }}</strong>
          </h2>
          <SelectButton v-model="isDarkMode" :options="themeOptions" optionLabel="label" optionValue="value" @change="toggleTheme">
            <template #option="slotProps">
              <i :class="slotProps.option.icon" style="margin-right: 0.5rem"></i>
              <span>{{ slotProps.option.label }}</span>
            </template>
          </SelectButton>
        </div>

        <div class="field">
          <h2>
            <strong>{{ t("settings.language") }}</strong>
          </h2>
          <Select v-model="currentLanguage" :options="languageOptions" optionLabel="label" optionValue="value" @change="changeLanguage" />
        </div>
      </div>
    </div>

    <!-- Section 3: Navigation / Actions -->
    <div class="form-section">
      <div class="form-grid">
        <div class="field">
          <router-link to="/Home" class="btn-primary" style="text-align: center; text-decoration: none">
            {{ t("common.actions.backHome") }}
          </router-link>
        </div>
        <div class="field">
          <button class="btn-primary" @click="saveSettings">
            {{ t("common.actions.saveChanges") }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from "vue";
import { useI18n } from "vue-i18n";
import SelectButton from "primevue/selectbutton";
import { useSettingsStore } from "@/stores/SettingsStore";

const { t } = useI18n();
const settingsStore = useSettingsStore();
const profileName = computed(() => t("settings.profileName"));
const isDarkMode = ref("light");
const currentLanguage = ref(settingsStore.locale);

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

const saveSettings = () => {
  console.log("Settings saved");
};
</script>

<style scoped>
.settings-page {
  display: flex;
  justify-content: center;
  padding: 2rem 1rem 3rem;
  flex-direction: column;
}

.page-header {
  width: min(100%, 960px);
  margin: 0 auto 1rem;
  padding: 0 0.25rem;
}

.page-header p {
  margin-top: 0.5rem;
  color: var(--p-text-secondary-color);
}

h3 {
  margin-bottom: 1rem;
}

.form-section {
  width: min(100%, 960px);
  margin: 0 auto;
  padding: 0.25rem 0.25rem 1rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.field-full {
  grid-column: 1 / -1;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1rem;
}

/* Button styles */
.btn-primary {
  background: #1c8bb0;
  color: white;
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.btn-secondary {
  background: #bcc8cc;
  color: black;
  padding: 10px;
  border: none;
  border-radius: 4px;
  width: 100%;
  cursor: pointer;
  margin-bottom: 20px;
}

.btn-danger {
  background-color: white;
  color: #e32733;
  padding: 5px 10px;
  border: 1px solid #e32733;
  border-radius: 4px;
  cursor: pointer;
}

.btn-remove {
  background: none;
  border: none;
  color: #e32733;
  font-size: 1.2em;
  cursor: pointer;
}

</style>
