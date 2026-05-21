<template>
  <div class="auth-page">
    <div v-if="election" class="auth-card">
      <p class="eyebrow">VoteFlow</p>
      <h1>{{ election.title }}</h1>
      <p class="subtitle">{{ election.description }}</p>

      <form class="login-form" @submit.prevent="submitVote">
        <div v-if="election.questions?.length" class="question-list">
          <div v-for="(question, qIndex) in election.questions" :key="qIndex" class="question-block">
            <label class="question-label">{{ question.text }}</label>
            <p class="question-hint">({{ formatQuestionType(question.type) }})</p>

            <div v-if="hasOptions(question)" class="options-list">
              <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-row">
                <RadioButton v-if="question.type === 'SINGLE_CHOICE'" :inputId="`q-${qIndex}-${oIndex}`" :name="`question-${qIndex}`" :value="option.text" v-model="answers[qIndex]" />
                <Checkbox v-else :inputId="`q-${qIndex}-${oIndex}`" :value="option.text" v-model="answers[qIndex]" @change="handleSelection(question, qIndex)" />
                <label :for="`q-${qIndex}-${oIndex}`">{{ option.text }}</label>
              </div>
            </div>

            <div v-else class="field">
              <InputText :id="`question-${qIndex}`" v-model="answers[qIndex]" type="text" placeholder="Your answer" />
            </div>

            <p v-if="question.type === 'MULTIPLE_CHOICE' && question.maxChoices" class="question-note">Choose up to {{ question.maxChoices }} options.</p>
          </div>
        </div>

        <p v-else class="empty-text">No questions available for this election.</p>

        <div class="form-actions">
          <Button label="Submit" type="submit" class="btn-primary" />
          <Button label="Cast empty vote" type="button" class="btn-secondary" @click="castEmptyVote" />
        </div>
      </form>
    </div>

    <div v-else class="auth-card">
      <p>Loading Data...</p>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import Button from "primevue/button";
import Checkbox from "primevue/checkbox";
import InputText from "primevue/inputtext";
import RadioButton from "primevue/radiobutton";

const router = useRouter();
const election = ref(null);
const answers = ref({});

const mockElection = {
  id: 1,
  title: "Sample Election",
  description: "Please answer the questions below.",
  questions: [
    {
      text: "Which candidate do you prefer?",
      type: "SINGLE_CHOICE",
      minChoices: 1,
      maxChoices: 1,
      options: [
        {
          text: "Amir",
        },
        {
          text: "Schmamir",
        },
      ],
    },
    {
      text: "Which topics should be prioritized next semester?",
      type: "MULTIPLE_CHOICE",
      minChoices: 1,
      maxChoices: 2,
      options: [
        {
          text: "Library hours",
        },
        {
          text: "Cafeteria options",
        },
        {
          text: "Campus safety",
        },
        {
          text: "Sports facilities",
        },
      ],
    },
    {
      text: "Preferred meeting cadence for the committee?",
      type: "SINGLE_CHOICE",
      minChoices: 1,
      maxChoices: 1,
      options: [
        {
          text: "Weekly",
        },
        {
          text: "Bi-weekly",
        },
        {
          text: "Monthly",
        },
      ],
    },
    {
      text: "Select the communication channels you want updates on.",
      type: "MULTIPLE_CHOICE",
      minChoices: 2,
      maxChoices: 3,
      options: [
        {
          text: "Email",
        },
        {
          text: "SMS",
        },
        {
          text: "Discord",
        },
        {
          text: "In-app notifications",
        },
      ],
    },
  ],
};

const formatQuestionType = (type) => {
  if (!type) return "Unknown";
  return type
    .split("_")
    .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
    .join(" ");
};

const hasOptions = (question) => Array.isArray(question.options) && question.options.length > 0;

const initializeAnswers = (data) => {
  data.questions?.forEach((question, index) => {
    if (hasOptions(question)) {
      answers.value[index] = question.type === "MULTIPLE_CHOICE" ? [] : "";
      return;
    }

    answers.value[index] = "";
  });
};

const handleSelection = (question, qIndex) => {
  if (question.type !== "MULTIPLE_CHOICE" || !question.maxChoices) {
    return;
  }

  const selected = answers.value[qIndex] || [];
  if (selected.length > question.maxChoices) {
    selected.pop();
    answers.value[qIndex] = [...selected];
  }
};

const submitVote = () => {
  console.log("Vote submitted:", {
    electionId: election.value?.id,
    answers: answers.value,
  });
  router.push("/thank-you");
};

const castEmptyVote = () => {
  console.log("Empty vote submitted:", {
    electionId: election.value?.id,
  });
  router.push("/thank-you");
};

onMounted(() => {
  election.value = mockElection;
  initializeAnswers(mockElection);
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px;
  background: #f3f6f9;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
  color: #0d2d3a;
}

.auth-card {
  width: min(720px, 100%);
  background: #ffffff;
  border: 1px solid #e2e9ee;
  border-radius: 20px;
  padding: 32px;
  box-shadow: 0 18px 36px rgba(15, 32, 44, 0.12);
}

h1 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 2rem;
  margin-bottom: 6px;
  font-weight: 700;
  color: #0d2d3a;
}

.eyebrow {
  font-size: 0.72rem;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: #0f5e79;
  margin-bottom: 10px;
  font-weight: 600;
}

.subtitle {
  color: #4f6671;
  margin-bottom: 16px;
}

.login-form {
  display: grid;
  gap: 18px;
}

.question-list {
  display: grid;
  gap: 18px;
}

.question-block {
  display: grid;
  gap: 8px;
}

.question-label {
  font-size: 0.95rem;
  font-weight: 600;
  color: #0d2d3a;
}

.question-hint,
.question-note {
  font-size: 0.82rem;
  color: #4f6671;
}

.options-list {
  display: grid;
  gap: 10px;
}

.option-row {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #0d2d3a;
}

.option-row label {
  cursor: pointer;
}

.field {
  display: grid;
  gap: 6px;
}

.field :deep(.p-inputtext) {
  width: 100%;
  padding: 12px 14px;
  border: 1px solid #d4dde3;
  border-radius: 12px;
  font-size: 0.95rem;
  outline: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.field :deep(.p-inputtext:enabled:focus) {
  border-color: #0f5e79;
  box-shadow: 0 0 0 3px rgba(15, 94, 121, 0.15);
}

.option-row :deep(.p-checkbox),
.option-row :deep(.p-radiobutton) {
  flex: 0 0 auto;
}

.form-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.btn-primary {
  padding: 12px 16px;
  background: #0f5e79;
  color: #ffffff;
  border: none;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 500;
  cursor: pointer;
  transition:
    background-color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.btn-primary:hover,
:deep(.btn-primary.p-button:hover) {
  background: #0c4b60;
  box-shadow: 0 8px 16px rgba(15, 94, 121, 0.22);
  transform: translateY(-1px);
}

.btn-secondary {
  padding: 12px 16px;
  background: #ffffff;
  color: #0d2d3a;
  border: 1px solid #d5dde3;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 500;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    color 0.2s ease,
    background-color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.btn-secondary:hover,
:deep(.btn-secondary.p-button:hover) {
  border-color: #0f5e79;
  color: #0f5e79;
  background: #f1f6f8;
  box-shadow: 0 6px 12px rgba(15, 32, 44, 0.12);
  transform: translateY(-1px);
}

.empty-text {
  color: #4f6671;
}

@media (max-width: 720px) {
  .auth-card {
    padding: 24px;
  }

  .form-actions {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
