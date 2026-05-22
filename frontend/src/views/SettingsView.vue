<template>
  <div class="settings-page">
    <!-- Header -->
    <div class="page-header">
      <h1>Settings</h1>
      <p>Manage your account preferences, appearance, and language settings.</p>
    </div>

    <!-- Section 1: Profile Details -->
    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <h2>Profile</h2>
          <h3> {{ profileName }}</h3>
        </div>

        <div class="field">
          <button class="btn-primary" @click="handleChangeUsername">
            Change Username
          </button>
        </div>
        <div class="field">
          <button class="btn-primary" @click="handleChangePassword">
            Change Password
          </button>
        </div>
      </div>
    </div>

    <!-- Section 2: App Preferences (Theme & Language) -->
    <div class="form-section">
      <div class="form-grid">
        
        <div class="field">
          <h2><strong>Appearance</strong></h2>
          <SelectButton 
            v-model="isDarkMode" 
            :options="themeOptions" 
            optionLabel="label" 
            optionValue="value" 
            @change="toggleTheme"
          >
            <template #option="slotProps">
              <i :class="slotProps.option.icon" style="margin-right: 0.5rem;"></i>
              <span>{{ slotProps.option.label }}</span>
            </template>
          </SelectButton>
        </div>

        <div class="field">
          <h2><strong>Language</strong></h2>
          <SelectButton 
            v-model="currentLanguage" 
            :options="languageOptions" 
            optionLabel="label" 
            optionValue="value" 
            @change="changeLanguage"
          />
        </div>

      </div>
    </div>

    <!-- Section 3: Navigation / Actions -->
    <div class="form-section">
      <div class="form-grid">
        <div class="field">
          <router-link to="/Home" class="btn-primary" style="text-align: center; text-decoration: none;">
            Back to Home
          </router-link>
        </div>
        <div class="field">
          <button class="btn-primary" @click="saveSettings">
            Save Changes
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import SelectButton from 'primevue/selectbutton';


const profileName = ref('Max Mustermann');
const isDarkMode = ref('light');
const currentLanguage = ref('en');

const themeOptions = ref([
  { label: 'Light', value: 'light', icon: 'pi pi-sun' },
  { label: 'Dark', value: 'dark', icon: 'pi pi-moon' }
]);

const languageOptions = ref([
  { label: 'English', value: 'en' },
  { label: 'Deutsch', value: 'de' }
]);


const toggleTheme = () => {
  console.log('Theme changed to:', isDarkMode.value);
};

const changeLanguage = () => {
  console.log('Language changed to:', currentLanguage.value);
};

const handleChangePassword = () => {
  console.log('Password change triggered');
};
const handleChangeUsername = () => {
  console.log('Username change triggered');
};

const saveSettings = () => {
  console.log('Settings saved');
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
  background: #1C8BB0;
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