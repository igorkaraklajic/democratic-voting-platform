<template>
  <div class="create-election-page">
    <div class="page-header">
      <h1>Create Election</h1>
      <p>Enter the election details and configure the first question below.</p>
    </div>

    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <label for="title">Title</label>
          <InputText id="title" v-model="title" placeholder="Election title" />
        </div>

        <div class="field field-full">
          <label for="description">Description</label>
          <Textarea id="description" v-model="description" autoResize rows="5" placeholder="Election description" />
        </div>

        <div class="field">
          <label for="startAt">Start At</label>
          <DatePicker id="startAt" v-model="startAt" showTime hourFormat="24" placeholder="Select start date and time" />
        </div>

        <div class="field">
          <label for="endAt">End At</label>
          <DatePicker id="endAt" v-model="endAt" showTime hourFormat="24" placeholder="Select end date and time" />
        </div>
      </div>

      <hr />

      <h3>Question</h3>

      <div class="form-grid question-grid">
        <div class="field field-full">
          <label for="questionText">Question text</label>
          <InputText id="questionText" v-model="questionText" placeholder="Question text" />
        </div>

        <div class="field">
          <label for="questionType">Question type</label>
          <Select id="questionType" v-model="questionType" :options="questionTypeOptions" optionLabel="label" optionValue="value" placeholder="Select type" />
        </div>

        <div class="field">
          <label for="minChoices">Min choices</label>
          <InputNumber id="minChoices" v-model="minChoices" :min="1" :useGrouping="false" />
        </div>

        <div class="field">
          <label for="maxChoices">Max choices</label>
          <InputNumber id="maxChoices" v-model="maxChoices" :min="1" :useGrouping="false" />
        </div>
      </div>

      <div class="options-header">
        <h4>Options</h4>
        <Button label="+ Add Option" type="button" severity="secondary" @click="addOption" />
      </div>

      <div class="options-list">
        <div v-for="(option, index) in options" :key="index" class="option-row">
          <InputText v-model="option.text" :placeholder="'Option ' + (index + 1)" />

          <Button v-if="options.length > 1" label="Delete" type="button" severity="danger" outlined @click="removeOption(index)" />
        </div>
      </div>

      <div class="actions">
        <Button label="Review" @click="createElection" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";

const router = useRouter();
const title = ref("");
const description = ref("");
const status = ref("ACTIVE");
const startAt = ref(null);
const endAt = ref(null);
const questionText = ref("");
const questionType = ref("SINGLE_CHOICE");
const minChoices = ref(1);
const maxChoices = ref(1);
const questionTypeOptions = [
  { label: "Single choice", value: "SINGLE_CHOICE" },
  { label: "Multiple choice", value: "MULTIPLE_CHOICE" },
];
const options = ref([{ text: "" }, { text: "" }]);

const addOption = () => {
  options.value.push({ text: "" });
};

const removeOption = (index) => {
  if (options.value.length > 1) {
    options.value.splice(index, 1);
  }
};

const createElection = async () => {
  const payload = {
    creatorId: 1,
    title: title.value,
    description: description.value,
    status: status.value,
    startAt: startAt.value ? startAt.value.toISOString() : null,
    endAt: endAt.value ? endAt.value.toISOString() : null,
    questions: [
      {
        text: questionText.value,
        type: questionType.value,
        minChoices: Number(minChoices.value),
        maxChoices: Number(maxChoices.value),
        options: options.value,
      },
    ],
  };

  try {
    const response = await fetch("/api/elections", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });

    if (response.ok) {
      const savedElection = await response.json();
      router.push(`/review/${savedElection.id}`);
    } else if (response.status === 400) {
      const errorData = await response.json().catch(() => null);

      if (errorData && errorData.message) {
        alert(`Validation error: ${errorData.message}`);
      } else {
        alert("Error: Please fill out all required fields correctly.");
      }
    } else {
      console.error("Server error:", response.status);
      alert("An unexpected server error occurred.");
    }
  } catch (error) {
    console.error("Network error:", error);
    alert("Network error: The backend could not be reached.");
  }
};
</script>

<style scoped>
.create-election-page {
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

.page-header h1,
h3,
h4 {
  margin: 0;
}

.page-header p {
  margin-top: 0.5rem;
  color: var(--p-text-secondary-color);
}

.form-section {
  width: min(100%, 960px);
  margin: 0 auto;
  padding: 0.25rem 0.25rem 1rem;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.field-full {
  grid-column: 1 / -1;
}

.field :deep(.p-inputtext),
.field :deep(.p-textarea),
.field :deep(.p-select),
.field :deep(.p-inputnumber),
.field :deep(.p-datepicker) {
  width: 100%;
}

hr {
  margin: 1.75rem 0;
  border: none;
  border-top: 1px solid var(--p-surface-200);
}

h3 {
  margin-bottom: 1rem;
}

.question-grid {
  margin-bottom: 1.5rem;
}

.options-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin: 1.5rem 0 1rem;
}

.options-list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.option-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 0.75rem;
  align-items: center;
}

.actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 2rem;
}

.actions :deep(button) {
  min-width: 11rem;
}

@media (max-width: 720px) {
  .page-header,
  .form-section {
    padding-left: 0;
    padding-right: 0;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .option-row {
    display: flex;
    flex-direction: column;
    align-items: stretch;
  }

  .actions {
    justify-content: stretch;
  }

  .actions :deep(button) {
    width: 100%;
  }
}
</style>
