<template>
  <div class="inputs-container">
    <h1>{{ t("inputs.title") }}</h1>

    <div class="form-group">
      <label for="select">{{ t("inputs.selectLabel") }}</label>
      <Select id="select" v-model="selectedCity" :options="cities" optionLabel="name" optionValue="code" :placeholder="t('inputs.selectPlaceholder')" />
    </div>

    <div class="form-group">
      <label for="multiselect">{{ t("inputs.multiselectLabel") }}</label>
      <MultiSelect id="multiselect" filter v-model="selectedCountries" :options="countries" optionLabel="name" optionValue="code" :placeholder="t('inputs.multiselectPlaceholder')" />
    </div>

    <div class="form-group">
      <label for="checkbox">{{ t("inputs.checkboxLabel") }}</label>
      <Checkbox id="checkbox" v-model="agreeTerms" :binary="true" :label="t('inputs.checkboxText')" />
    </div>

    <div class="form-group">
      <label for="datepicker">{{ t("inputs.datePickerLabel") }}</label>
      <DatePicker id="datepicker" v-model="selectedDate" :placeholder="t('inputs.datePickerPlaceholder')" />
    </div>

    <div class="form-group">
      <label for="textarea">{{ t("inputs.textareaLabel") }}</label>
      <Textarea id="textarea" v-model="notes" autoResize rows="5" cols="30" :placeholder="t('inputs.textareaPlaceholder')" />
    </div>

    <div class="form-group">
      <Button :label="t('inputs.submit')" @click="handleSubmit" />
      <Button :label="t('inputs.backHome')" severity="secondary" @click="goHome" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import { useRouter } from "vue-router";
import { useI18n } from "vue-i18n";

const { t } = useI18n();
const router = useRouter();

const selectedCity = ref(null);
const selectedCountries = ref([]);
const agreeTerms = ref(false);
const selectedDate = ref(null);
const notes = ref("");

const cities = computed(() => [
  { name: t("inputs.cities.newYork"), code: "ny" },
  { name: t("inputs.cities.london"), code: "lnd" },
  { name: t("inputs.cities.paris"), code: "par" },
  { name: t("inputs.cities.tokyo"), code: "tok" },
]);

const countries = computed(() => [
  { name: t("inputs.countries.us"), code: "us" },
  { name: t("inputs.countries.de"), code: "de" },
  { name: t("inputs.countries.fr"), code: "fr" },
  { name: t("inputs.countries.es"), code: "es" },
]);

const handleSubmit = () => {
  console.log("Form submitted:", {
    selectedCity: selectedCity.value,
    selectedCountries: selectedCountries.value,
    agreeTerms: agreeTerms.value,
    selectedDate: selectedDate.value,
    notes: notes.value,
  });
};

const goHome = () => {
  router.push("/");
};
</script>

<style scoped>
.inputs-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 2rem;
}

h1 {
  margin-bottom: 2rem;
}

.form-group {
  margin-bottom: 2rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

label {
  font-weight: 600;
  font-size: 0.95rem;
  display: block;
}

.form-group :deep(*) input,
.form-group :deep(.p-select),
.form-group :deep(.p-select-wrapper),
.form-group :deep(.p-multiselect),
.form-group :deep(.p-multiselect-wrapper),
.form-group :deep(.p-datepicker),
.form-group :deep(.p-datepicker-wrapper),
.form-group :deep(.p-checkbox),
.form-group :deep(.p-checkbox-wrapper) {
  width: 100% !important;
}

.form-group:last-of-type {
  display: flex;
  flex-direction: row;
  gap: 1rem;
  margin-top: 2rem;
}

.form-group:last-of-type button {
  flex: 1;
}
</style>
