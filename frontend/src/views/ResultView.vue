<template>
  <div class="results-page">
    <div class="results-shell">
      <header class="results-header">
        <div class="header-copy">
          <p class="eyebrow">{{ t("common.brand") }}</p>
          <h1>{{ t("results.title") }}</h1>
          <p class="subtitle">{{ t("results.subtitle") }}</p>
        </div>
        <router-link to="/home" class="btn-ghost">{{ t("common.actions.backHome") }}</router-link>
      </header>

      <section v-if="loading" class="state-card">
        <p>{{ t("results.loading") }}</p>
      </section>

      <section v-else-if="loadError" class="state-card">
        <p>{{ loadError }}</p>
      </section>

      <section v-else-if="!resultData" class="results-card">
        <div>
          <h2 class="election-title">{{ election.title }}</h2>
          <p class="election-description">{{ election.description || t("home.noDescription") }}</p>
          <div class="meta-row">
            <span class="status-pill">{{ election.status }}</span>
            <span v-if="election.endAt" class="meta-text">{{ formatDateTime(election.endAt) }}</span>
          </div>
        </div>

        <form class="results-form" @submit.prevent="fetchResults">
          <label for="secret-key">{{ t("results.secretKeyLabel") }}</label>
          <textarea id="secret-key" v-model="secretKeyText" :placeholder="t('results.secretKeyPlaceholder')" rows="6"></textarea>

          <div class="form-actions">
            <button class="btn-primary" type="submit" :disabled="isSubmitting">
              {{ isSubmitting ? t("results.fetching") : t("results.loadButton") }}
            </button>
          </div>

          <p v-if="resultError" class="error-text">{{ resultError }}</p>
        </form>
      </section>

      <section v-if="resultData" class="results-output">
        <h2>{{ t("results.resultHeading") }}</h2>

        <div class="results-container">
          <div v-for="question in resultData.questions" :key="question.questionId" class="question-card">
            <div class="question-header">
              <h3>{{ question.text }}</h3>
              <span class="question-type">{{ question.type }}</span>
            </div>

            <div class="options-list">
              <div v-for="option in question.options" :key="option.optionId" class="option-item">
                <div class="option-header">
                  <span class="option-text">{{ option.text }}</span>
                  <span class="vote-count">{{ option.numOfVotes }} {{ option.numOfVotes === 1 ? "vote" : "votes" }}</span>
                </div>

                <div class="progress-bar-container">
                  <div class="progress-bar" :style="{ width: getPercentage(option.numOfVotes, question.options) + '%' }"></div>
                </div>

                <span class="percentage">{{ getPercentage(option.numOfVotes, question.options) }}%</span>
              </div>
            </div>

            <div class="question-footer">
              <span class="total-votes">Total votes: {{ getTotalVotes(question.options) }}</span>
            </div>
          </div>
        </div>

        <div class="results-actions">
          <button class="btn-secondary" @click="toggleRawView">
            {{ showRawData ? "Hide Raw Data" : "Show Raw Data" }}
          </button>
        </div>

        <div v-if="showRawData" class="raw-data-section">
          <h3>Raw JSON Data</h3>
          <pre>{{ resultText }}</pre>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
//=================
// Imports
//=================
import { onMounted, ref } from "vue";
import { useRoute } from "vue-router";
import { useI18n } from "vue-i18n";
import { useApi } from "@/composables/useApi";

//=================
// Variables
//=================
const { t } = useI18n();
const { apiFetch } = useApi();
const route = useRoute();

const election = ref(null);
const loading = ref(true);
const loadError = ref("");
const secretKeyText = ref("");
const resultText = ref("");
const resultData = ref(null);
const resultError = ref("");
const isSubmitting = ref(false);
const showRawData = ref(false);

//=================
// Functions
//=================
function formatDateTime(value) {
  if (!value) return "";
  const date = new Date(value);
  return new Intl.DateTimeFormat("en-GB", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(date);
}

async function loadElection() {
  const electionId = Number(route.params.id);

  if (!Number.isFinite(electionId)) {
    loadError.value = t("results.noElection");
    loading.value = false;
    return;
  }

  try {
    const data = await apiFetch(`/api/elections/${electionId}`);
    if (!data) {
      loadError.value = t("results.noElection");
      return;
    }
    election.value = data;
  } catch (error) {
    console.error("Error while loading election:", error);
    loadError.value = t("results.loadError");
  } finally {
    loading.value = false;
  }
}

async function fetchResults() {
  resultError.value = "";
  resultText.value = "";
  resultData.value = null;

  if (!secretKeyText.value.trim()) {
    resultError.value = t("results.missingKey");
    return;
  }

  if (!election.value) {
    resultError.value = t("results.noElection");
    return;
  }

  isSubmitting.value = true;

  try {
    const payload = {
      creatorId: election.value.creatorId,
      electionId: election.value.id,
      secretKey: secretKeyText.value.trim(),
    };

    const data = await apiFetch("/api/elections/results", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
    });

    resultText.value = typeof data === "string" ? data : JSON.stringify(data, null, 2);
    resultData.value = typeof data === "string" ? JSON.parse(data) : data;
  } catch (error) {
    console.error("Error while fetching results:", error);
    resultError.value = t("results.fetchError");
  } finally {
    isSubmitting.value = false;
  }
}

function getTotalVotes(options) {
  return options.reduce((sum, opt) => sum + opt.numOfVotes, 0);
}

function getPercentage(votes, options) {
  const total = getTotalVotes(options);
  if (total === 0) return 0;
  return Math.round((votes / total) * 100);
}

function toggleRawView() {
  showRawData.value = !showRawData.value;
}

//=================
// Vue
//=================
onMounted(loadElection);
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.results-page {
  max-height: 100vh;
  display: flex;
  justify-content: center;
  padding: 32px 20px 48px;
  color: #0d2d3a;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
}

.results-shell {
  width: min(960px, 100%);
  display: grid;
  gap: 22px;
}

.results-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
}

.header-copy {
  max-width: 560px;
}

.eyebrow {
  font-size: 0.72rem;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: #0f5e79;
  margin-bottom: 10px;
  font-weight: 600;
}

h1 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 2.2rem;
  margin-bottom: 8px;
  color: #0d2d3a;
  font-weight: 700;
}

.subtitle {
  color: #4f6671;
}

.btn-ghost {
  padding: 10px 16px;
  border-radius: 12px;
  border: 1px solid #d4dde3;
  background: rgba(255, 255, 255, 0.85);
  color: #0d2d3a;
  font-weight: 600;
  text-decoration: none;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.btn-ghost:hover {
  border-color: #0f5e79;
  box-shadow: 0 12px 20px rgba(15, 32, 44, 0.1);
  transform: translateY(-1px);
}

.state-card,
.results-card,
.results-output {
  background: #ffffff;
  border: 1px solid #e2e9ee;
  border-radius: 18px;
  padding: 20px 22px;
  box-shadow: 0 14px 26px rgba(15, 32, 44, 0.06);
}

.results-card {
  display: grid;
  gap: 18px;
}

.election-title {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.3rem;
  margin-bottom: 6px;
}

.election-description {
  color: #5c737f;
  margin-bottom: 10px;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 0.72rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  background: #f1f1f1;
  color: #5a6b74;
}

.meta-text {
  color: #5c737f;
  font-size: 0.9rem;
}

.results-form {
  display: grid;
  gap: 10px;
}

label {
  font-weight: 600;
}

textarea {
  width: 100%;
  border-radius: 12px;
  border: 1px solid #d4dde3;
  padding: 12px 14px;
  background: #f7fafc;
  font-family: "JetBrains Mono", "Fira Code", "Consolas", monospace;
  color: #0d2d3a;
  resize: vertical;
  min-height: 160px;
}

textarea:focus {
  outline: none;
  border-color: #0f5e79;
  box-shadow: 0 0 0 3px rgba(15, 94, 121, 0.15);
  background: #ffffff;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
}

.btn-primary {
  padding: 12px 18px;
  background: #0f5e79;
  color: #ffffff;
  border: none;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
  box-shadow: 0 12px 22px rgba(15, 94, 121, 0.22);
}

.btn-primary:disabled {
  opacity: 0.7;
  cursor: not-allowed;
  box-shadow: none;
}

.btn-primary:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 16px 26px rgba(15, 94, 121, 0.26);
}

.error-text {
  color: #a61f1f;
  font-weight: 600;
}

.results-output h2 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.2rem;
  margin-bottom: 10px;
}

.results-container {
  display: grid;
  gap: 20px;
  margin: 20px 0;
}

.question-card {
  background: #f7fafc;
  border: 1px solid #e2e9ee;
  border-radius: 14px;
  padding: 20px;
  display: grid;
  gap: 14px;
}

.question-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.question-header h3 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.05rem;
  color: #0d2d3a;
  margin: 0;
  flex: 1;
}

.question-type {
  display: inline-flex;
  padding: 4px 10px;
  background: #0f5e79;
  color: white;
  border-radius: 6px;
  font-size: 0.75rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  white-space: nowrap;
}

.options-list {
  display: grid;
  gap: 14px;
}

.option-item {
  background: white;
  border: 1px solid #d4dde3;
  border-radius: 10px;
  padding: 14px;
  display: grid;
  gap: 8px;
}

.option-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.option-text {
  font-weight: 500;
  color: #0d2d3a;
  flex: 1;
}

.vote-count {
  font-weight: 600;
  color: #0f5e79;
  font-size: 0.95rem;
  white-space: nowrap;
}

.progress-bar-container {
  width: 100%;
  height: 24px;
  background: #e8eef2;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
}

.progress-bar {
  height: 100%;
  background: linear-gradient(90deg, #0f5e79 0%, #1a7a9d 100%);
  border-radius: 8px;
  transition: width 0.6s cubic-bezier(0.4, 0, 0.2, 1);
  min-width: 2px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding-right: 8px;
}

.percentage {
  font-size: 0.85rem;
  color: #5c737f;
  font-weight: 600;
  text-align: right;
}

.question-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px solid #e8eef2;
}

.total-votes {
  font-size: 0.9rem;
  color: #5c737f;
  font-weight: 500;
}

.results-actions {
  display: flex;
  gap: 10px;
  margin: 20px 0;
  justify-content: center;
}

.btn-secondary {
  padding: 10px 16px;
  background: #f7fafc;
  color: #0f5e79;
  border: 1px solid #0f5e79;
  border-radius: 12px;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    background 0.2s ease,
    color 0.2s ease;
}

.btn-secondary:hover {
  background: #0f5e79;
  color: white;
  transform: translateY(-1px);
}

.raw-data-section {
  margin-top: 20px;
}

.raw-data-section h3 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1rem;
  margin-bottom: 10px;
  color: #0d2d3a;
}

pre {
  background: #0d2d3a;
  color: #f1f5f7;
  border-radius: 12px;
  padding: 16px;
  overflow-x: auto;
  font-size: 0.9rem;
}

@media (max-width: 780px) {
  .results-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .form-actions {
    justify-content: flex-start;
  }

  .question-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .option-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .vote-count {
    align-self: flex-start;
  }

  .results-actions {
    flex-direction: column;
  }

  .btn-secondary {
    width: 100%;
  }
}
</style>
