<template>
  <div class="review-page app-page-layout" v-if="election">
    <div class="page-header">
      <h1>{{ t("review.title") }}</h1>
      <p>{{ t("review.subtitle") }}</p>
      <p>{{ t("review.previewNotice") }}</p>
    </div>

    <div class="form-section">

      <div class="container field-full form-grid grid-4-cols">
        <div class="field">
          <p>{{ t("review.startAt") }}:</p>
          <p>{{ formatDateTime(election.startAt) }}</p>
        </div>

        <div class="field">
          <p>{{ t("review.endAt") }}:</p>
          <p>{{ formatDateTime(election.endAt) }}</p>
        </div>

        <div class="field">
        </div>

        <div style="display: flex; align-items: center;">
          <span class="status-pill" :class="statusClass(election.status)">
            {{ election.status ?? t("home.unknownStatus") }}
          </span>
        </div>
      </div>


      <div class="turnout-card container">
        <div class="turnout-header">
          <h3>Voter turnout</h3>
          <div class="turnout-actions">
            <span class="turnout-value">{{ formatVoterTurnout(election.voterTurnout) }}</span>
            <Button v-if="election.status === 'ACTIVE'" class="turnout-update-button" type="button" :disabled="isUpdatingTurnout" :label="isUpdatingTurnout ? 'Updating...' : 'Update voter turnout'" @click="refreshVoterTurnout" />
          </div>
        </div>

        <p class="turnout-count">{{ getCastBallotCount(election) }} of {{ getEligibleVoterCount(election) }} voters have voted.</p>

        <div
          class="turnout-progress"
          role="progressbar"
          :aria-label="`Live voter turnout ${formatVoterTurnout(election.voterTurnout)}`"
          :aria-valuenow="getVoterTurnoutPercentage(election.voterTurnout)"
          aria-valuemin="0"
          aria-valuemax="100"
        >
          <progress class="turnout-progress-fill" :value="getVoterTurnoutPercentage(election.voterTurnout)" max="100"></progress>
        </div>

        <div class="turnout-scale">
          <span>0%</span>
          <span>100%</span>
        </div>
      </div>


      <div class="divider"></div>

      <div class="form-grid">
        <div class ="field field-full">
          <h1>{{ election.title }}</h1>
        </div>

        <div class ="field field-full">
          <h3>{{ election.description }}</h3>
        </div>
      </div>


    </div>




    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full container" v-for="(question, qIndex) in election.questions" :key="qIndex">
          <p>
            <strong>{{ question.text }}</strong> <small>({{ formatQuestionType(question.type) }})</small>
          </p>

          <div class="options-container">
            <div v-for="(option, oIndex) in selectableOptions(question)" :key="oIndex" class="option-row">
              <input
                :type="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                :id="'opt-' + qIndex + '-' + oIndex"
                :name="'question-' + qIndex"
                :value="option.text"
                v-model="previewData[qIndex]"
                @change="handleSelection(question, qIndex)"
              />
              <label :for="'opt-' + qIndex + '-' + oIndex">
                {{ option.text }}
              </label>
            </div>

            <button
              v-if="getAbstainOption(question)"
              type="button"
              class="abstain-toggle"
              :class="{ 'abstain-toggle--active': isAbstainSelected(question, qIndex) }"
              :aria-pressed="isAbstainSelected(question, qIndex)"
              @click="toggleAbstain(question, qIndex)"
            >
              <i :class="isAbstainSelected(question, qIndex) ? 'pi pi-check-circle' : 'pi pi-circle'"></i>
              <span>{{ isAbstainSelected(question, qIndex) ? t("voter.abstainActive") : t("voter.abstain") }}</span>
            </button>
          </div>

          <div class="preview-info" v-if="question.type === 'MULTIPLE_CHOICE'">
            <small>{{ t("review.selected") }}: {{ previewData[qIndex]?.length || 0 }} / {{ t("review.max") }}: {{ question.maxChoices || "∞" }}</small>
          </div>
        </div>
      </div>

      <div class="form-section">
        <div class="form-grid">
          <div class="field field-full">
            <MailPreview :custom-mail="election.customMail || ''" :title="t('review.mailPreviewTitle')" :loading-label="t('review.mailPreviewLoading')" :error-label="t('review.mailPreviewError')" />
          </div>
        </div>
      </div>
      <div class="form-section">
        <div class="form-grid">
          <div class="field">
            <h3>Voters ({{ election.voters?.length || 0 }})</h3>

            <div class="container review-list-container scrollable-list">
              <ul v-if="election.voters && election.voters.length > 0" class="review-list">
                <li v-for="voter in election.voters" :key="voter.email" class="review-list-item">
                  <span class="list-icon" aria-hidden="true">✉️</span>
                  <span>{{ voter.email }}</span>
                </li>
              </ul>
              <p v-else>{{ t("createElection.noVoters") }}</p>
            </div>
          </div>

          <div class="field">
            <h3>{{ t("createElection.transfersLabel") }} ({{ election.transfers?.length || 0 }})</h3>

            <div class="container review-list-container scrollable-list">
              <ul v-if="election.transfers && election.transfers.length > 0" class="review-list">
                <li
                    v-for="transfer in election.transfers"
                    :key="`${transfer.from}-${transfer.to}`"
                    class="review-list-item transfer-list-item"
                >
                  <span>{{ transfer.from }}</span>
                  <span aria-hidden="true">➔</span>
                  <span>{{ transfer.to }}</span>
                </li>
              </ul>
              <p v-else>{{ t("createElection.noTransfers") }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="grid-action-buttons">
      <router-link to="/Home" class="btn-primary align-end">
        {{ t("review.home") }}
      </router-link>
      <router-link :to="`/createEdit/${election.id}`" class="btn-primary" v-if="election.status === 'SCHEDULED'">
        {{ t("review.edit") }}
      </router-link>
      <router-link :to="`/results/${election.id}`" class="btn-primary" v-if="election.status === 'CLOSED'">
        {{ t("review.results") }}
      </router-link>
      <Button v-if="election.status != 'ACTIVE'" @click="deleteElection" class="btn-danger" severity="danger" label="Delete" />
    </div>
  </div>

  <div v-else class="app-page-layout">
    <p>{{ t("review.loading") }}</p>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { useRoute, useRouter } from "vue-router";
import { useApi } from "@/composables/useApi";
import { useNotifications } from "@/composables/useNotifications";
import MailPreview from "@/components/MailPreview.vue";

const { t } = useI18n();
const { apiFetch } = useApi();
const notifications = useNotifications();
const router = useRouter();

const route = useRoute();
const election = ref(null);
const previewData = ref({});
const isUpdatingTurnout = ref(false);
const EMPTY_BALLOT_OPTION_TEXT = "Empty ballot";
const ABSTAIN_OPTION_TEXT = "ABSTAIN";

const visibleOptions = (question) => {
  const options = question.options || [];
  const lastOption = options[options.length - 1];

  if (question.type === "SINGLE_CHOICE" && lastOption?.text === EMPTY_BALLOT_OPTION_TEXT) {
    return options.slice(0, -1);
  }

  return options;
};

const formatQuestionType = (type) => {
  if (type === "SINGLE_CHOICE") return t("common.questionTypes.singleChoice");
  if (type === "MULTIPLE_CHOICE") return t("common.questionTypes.multipleChoice");
  return t("common.questionTypes.unknown");
};

const getAbstainOption = (question) => {
  return visibleOptions(question).find((option) => option.text === ABSTAIN_OPTION_TEXT) ?? null;
};

const selectableOptions = (question) => {
  return visibleOptions(question).filter((option) => option.text !== ABSTAIN_OPTION_TEXT);
};

const isAbstainSelected = (question, qIndex) => {
  if (!getAbstainOption(question)) {
    return false;
  }

  const selected = previewData.value[qIndex];
  if (Array.isArray(selected)) {
    return selected.includes(ABSTAIN_OPTION_TEXT);
  }

  return selected === ABSTAIN_OPTION_TEXT;
};

const toggleAbstain = (question, qIndex) => {
  if (!getAbstainOption(question)) {
    return;
  }

  const currentlySelected = isAbstainSelected(question, qIndex);

  if (question.type === "MULTIPLE_CHOICE") {
    previewData.value[qIndex] = currentlySelected ? [] : [ABSTAIN_OPTION_TEXT];
  } else {
    previewData.value[qIndex] = currentlySelected ? null : ABSTAIN_OPTION_TEXT;
  }
};



const statusClass = (status) => {
  const normalizedStatus = (status ?? "").toLowerCase();

  if (normalizedStatus.includes("active")) {
    return "status-active";
  }

  if (normalizedStatus.includes("scheduled")) {
    return "status-scheduled";
  }

  if (normalizedStatus.includes("closed")) {
    return "status-closed";
  }

  return "status-unknown";
};



const formatDateTime = (value) => {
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
};

const formatVoterTurnout = (value) => {
  const turnout = Number(value);
  if (!Number.isFinite(turnout)) return "0%";

  const boundedTurnout = Math.min(Math.max(turnout, 0), 1);
  return new Intl.NumberFormat("en-GB", {
    style: "percent",
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  }).format(boundedTurnout);
};

const getStatusTone = (status) => {
  switch ((status || "").toUpperCase()) {
    case "ACTIVE":
      return "status-active";
    case "CLOSED":
      return "status-closed";
    case "SCHEDULED":
      return "status-scheduled";
    default:
      return "status-default";
  }
};

const getVoterTurnoutPercentage = (value) => {
  const turnout = Number(value);
  if (!Number.isFinite(turnout)) return 0;

  const boundedTurnout = Math.min(Math.max(turnout, 0), 1);
  return Math.round(boundedTurnout * 1000) / 10;
};

const getEligibleVoterCount = (data = election.value) => {
  const explicitCount = Number(data?.eligibleVoterCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  return Array.isArray(data?.voters) ? data.voters.length : 0;
};

const getCastBallotCount = (data = election.value) => {
  const explicitCount = Number(data?.castBallotCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  const turnout = Number(data?.voterTurnout);
  if (!Number.isFinite(turnout)) return 0;

  return Math.round(Math.min(Math.max(turnout, 0), 1) * getEligibleVoterCount(data));
};

const refreshVoterTurnout = async () => {
  const id = election.value?.id ?? route.params.id;
  if (!id || id === "undefined" || isNaN(Number(id))) return;

  isUpdatingTurnout.value = true;

  try {
    const data = await apiFetch(`/api/elections/${id}`);
    election.value = {
      ...election.value,
      voterTurnout: data.voterTurnout,
      eligibleVoterCount: data.eligibleVoterCount,
      castBallotCount: data.castBallotCount,
    };
    notifications.success("Voter turnout updated.");
  } catch (error) {
    console.error("Error while updating voter turnout:", error);
    notifications.apiError(error, t("createElection.errors.network"));
  } finally {
    isUpdatingTurnout.value = false;
  }
};

const deleteElection = async () => {
  if (window.confirm("Delete this election?")) {
    try {
      await apiFetch(`/api/elections/${election.value.id}`, { method: "DELETE" });
      notifications.success("Election deleted.");
      router.push("/Home");
    } catch (error) {
      console.error("Error of button:", error);
      notifications.apiError(error, t("createElection.errors.network"));
    }
  }
};

const handleSelection = (question, qIndex) => {
  if (question.type === "MULTIPLE_CHOICE") {
    let selected = previewData.value[qIndex] || [];

    // Selecting a regular option clears any abstain selection.
    if (selected.includes(ABSTAIN_OPTION_TEXT)) {
      selected = selected.filter((text) => text !== ABSTAIN_OPTION_TEXT);
      previewData.value[qIndex] = selected;
    }

    if (question.maxChoices && selected.length > question.maxChoices) {
      notifications.warn(t("review.maxChoicesExceeded", { maxChoices: question.maxChoices }));
      previewData.value[qIndex].pop();
    }
  }
};

onMounted(async () => {
  const id = route.params.id;
  if (!id || id === "undefined" || isNaN(Number(id))) return;

  try {
    const data = await apiFetch(`/api/elections/${id}`);

    if (data) {
      election.value = data;
      data.questions.forEach((q, index) => {
        previewData.value[index] = q.type === "MULTIPLE_CHOICE" ? [] : null;
      });
    }
  } catch (error) {
    console.error("Fehler beim Laden:", error);
    notifications.apiError(error, t("createElection.errors.network"));
  }
});
</script>

<style scoped>
.app-page-layout {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px 48px;
  position: relative;
  overflow: hidden;
  background:
    radial-gradient(circle at 86% 18%, rgba(205, 235, 244, 0.55), rgba(205, 235, 244, 0) 60%), radial-gradient(circle at 72% 42%, rgba(205, 235, 244, 0.35), rgba(205, 235, 244, 0) 62%),
    radial-gradient(circle at 14% 18%, rgba(220, 236, 248, 0.45), rgba(220, 236, 248, 0) 58%), radial-gradient(circle at 22% 82%, rgba(229, 243, 234, 0.45), rgba(229, 243, 234, 0) 60%),
    linear-gradient(120deg, rgba(13, 45, 58, 0.04) 0%, rgba(13, 45, 58, 0) 60%), linear-gradient(0deg, rgba(13, 45, 58, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(13, 45, 58, 0.04) 1px, transparent 1px), #f3f6f9;
  background-size:
    auto,
    auto,
    auto,
    auto,
    auto,
    28px 28px,
    28px 28px,
    auto;
  color: #0d2d3a;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
}

.review-page {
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

h1 {
  margin: 0;
  font-weight: 900;
}

h3, h4 {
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

.grid-4-cols {
  grid-template-columns: 2fr 2fr 1fr 1fr !important;
  gap: 1.5rem;
  align-items: center;

}

.align-end {
  justify-self: end;
}

.grid-action-buttons {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr 1fr;
  gap: 1.5rem;
  align-items: flex-end;
}

.grid-action-buttons > :only-child {
  grid-column: 1 / -1;
  justify-self: center;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.status-field {
  align-items: flex-start;
}

.status-bubble {
  display: inline-flex;
  align-items: center;
  width: fit-content;
  padding: 0.45rem 0.85rem;
  border-radius: 999px;
  font-size: 0.84rem;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  border: 1px solid transparent;
}

.status-active {
  background: rgba(25, 135, 84, 0.12);
  color: #198754;
  border-color: rgba(25, 135, 84, 0.22);
}

.status-closed {
  background: rgba(108, 117, 125, 0.12);
  color: #5f6973;
  border-color: rgba(108, 117, 125, 0.22);
}

.status-scheduled {
  background: rgba(28, 139, 176, 0.12);
  color: #1c8bb0;
  border-color: rgba(28, 139, 176, 0.22);
}

.status-default {
  background: rgba(13, 45, 58, 0.08);
  color: #0d2d3a;
  border-color: rgba(13, 45, 58, 0.12);
}

.field-full {
  grid-column: 1 / -1;
}

.container {
  background-color: var(--p-surface-0);
  border: 1px solid var(--p-surface-300);
  padding: 20px;
  margin-bottom: 20px;
  border-radius: 4px;
}

.review-list-container {
  margin-top: 10px;
}

.scrollable-list {
  height: 300px;
  overflow-y: auto;
  border: 1px solid var(--p-surface-300);
}

.review-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.review-list-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-color, #eee);
  overflow-wrap: anywhere;
}

.review-list-item:last-child {
  border-bottom: 0;
}

.list-icon {
  flex: 0 0 auto;
}

.transfer-list-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
}

.turnout-card {
  margin-top: 1rem;
}

.turnout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.9rem;
}

.turnout-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.turnout-value {
  color: #1c8bb0;
  font-size: 1.6rem;
  font-weight: 700;
  line-height: 1;
}

.turnout-update-button {
  background: white;
  color: #1c8bb0;
  padding: 8px 12px;
  border: 1px solid #1c8bb0;
  border-radius: 4px;
  cursor: pointer;
  font-weight: 600;
}

.turnout-update-button:disabled {
  cursor: not-allowed;
  opacity: 0.65;
}

.turnout-count {
  margin: 0 0 0.75rem;
  color: var(--p-text-secondary-color);
}

.turnout-progress {
  width: 100%;
  height: 14px;
  overflow: hidden;
  background: #e3edf2;
  border-radius: 999px;
}

.turnout-progress-fill {
  display: block;
  width: 100%;
  height: 100%;
  border: 0;
  background: transparent;
  appearance: none;
}

.turnout-progress-fill::-webkit-progress-bar {
  background: transparent;
}

.turnout-progress-fill::-webkit-progress-value {
  background: #1c8bb0;
  border-radius: inherit;
}

.turnout-progress-fill::-moz-progress-bar {
  background: #1c8bb0;
  border-radius: inherit;
}

.voter-list-container {
  margin-top: 10px;
}

.voter-list {
  list-style-type: none;
  padding: 0;
  margin: 0;
}

.voter-list-item {
  padding: 8px 12px;
  border-bottom: 1px solid var(--border-color, #eee);
  display: flex;
  align-items: center;
}

.voter-icon {
  margin-right: 10px;
}

.turnout-scale {
  display: flex;
  justify-content: space-between;
  margin-top: 0.45rem;
  color: var(--p-text-secondary-color);
  font-size: 0.85rem;
}

.option-row input {
  margin-right: 15px;
  cursor: pointer;
  width: 12px;
  height: 12px;
}

.abstain-toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  width: fit-content;
  padding: 10px 16px;
  background: #ffffff;
  color: #4f6671;
  border: 1px solid #d5dde3;
  border-radius: 12px;
  font-family: inherit;
  font-size: 0.92rem;
  font-weight: 600;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background-color 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease;
}

.abstain-toggle:hover {
  border-color: #0f5e79;
  color: #0f5e79;
}

.abstain-toggle--active {
  background: #0f5e79;
  border-color: #0f5e79;
  color: #ffffff;
  box-shadow: 0 6px 14px rgba(15, 94, 121, 0.25);
}

.abstain-toggle--active:hover {
  color: #ffffff;
}

.abstain-toggle i {
  font-size: 1rem;
}

/* Status pill styles */
.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 0.72rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.08em;
}

.status-active {
  background: #dff4e7;
  color: #1d6d3e;
}

.status-scheduled {
  background: #e6f0ff;
  color: #1c4f8f;
}

.status-closed {
  background: #f1f1f1;
  color: #5a6b74;
}

.divider {
  width: 100%;
  height: 3px;
  background: #0f5e79;
  margin: 2rem 0;
}



/* Button styles */
.btn-primary {
  background: #1c8bb0;
  color: white;
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  display: inline-block;
  text-align: center;
  text-decoration: none;
  font-weight: 500;
  transition: none;
}

.btn-primary:hover {
  background-color: #1c8bb0;
}

.btn-danger {
  background-color: white;
  color: #e32733;
  padding: 5px 10px;
  border: 1px solid #e32733;
  border-radius: 4px;
  cursor: pointer;
  height: 100%;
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

.btn-primary:hover {
  background-color: #206d87;
}

@media (max-width: 720px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .grid-action-buttons {
    grid-template-columns: 1fr;
  }

  .align-end {
    justify-self: stretch;
  }
}
</style>
<!-- The fancy Abstain was done with help of AI -->