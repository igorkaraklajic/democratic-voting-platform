<template>
  <div class="inputs-container">
    <h1>Input Components Showcase</h1>

    <div class="form-group">
      <label for="select">Select:</label>
      <Select id="select" v-model="selectedCity" :options="cities" optionLabel="name" optionValue="code" placeholder="Select a city" />
    </div>

    <div class="form-group">
      <label for="multiselect">MultiSelect:</label>
      <MultiSelect id="multiselect" filter v-model="selectedCountries" :options="countries" optionLabel="name" optionValue="code" placeholder="Select countries" />
    </div>

    <div class="form-group">
      <label for="checkbox">Checkbox:</label>
      <Checkbox id="checkbox" v-model="agreeTerms" :binary="true" label="I agree to the terms" />
    </div>

    <div class="form-group">
      <label for="datepicker">DatePicker:</label>
      <DatePicker id="datepicker" v-model="selectedDate" placeholder="Select a date" />
    </div>

    <div class="form-group">
      <label for="textarea">Textarea:</label>
      <Textarea id="textarea" v-model="notes" autoResize rows="5" cols="30" placeholder="Write some notes" />
    </div>

    <div class="form-group">
      <Button label="Submit" @click="handleSubmit" />
      <Button label="Back to Home" severity="secondary" @click="goHome" />
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";

const router = useRouter();

const selectedCity = ref(null);
const selectedCountries = ref([]);
const agreeTerms = ref(false);
const selectedDate = ref(null);
const notes = ref("");

const cities = [
  { name: "New York", code: "ny" },
  { name: "London", code: "lnd" },
  { name: "Paris", code: "par" },
  { name: "Tokyo", code: "tok" },
];

const countries = [
  { name: "United States", code: "us" },
  { name: "Germany", code: "de" },
  { name: "France", code: "fr" },
  { name: "Spain", code: "es" },
];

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
