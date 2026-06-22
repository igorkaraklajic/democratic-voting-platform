<template>
  <div class="auth-page">
    <div v-if="election" class="auth-card">
      <p class="eyebrow">{{ t("common.brand") }}</p>
      <h1>{{ election.title }}</h1>
      <p class="subtitle">{{ election.description }}</p>
      <div v-if="errorMessageArray.length > 0" class="error-list">
        <p v-for="(err, index) in errorMessageArray" :key="index" class="error-message">
          {{ t(err.key, err.params) }}
        </p>
      </div>

      <p v-else-if="errorMessage" class="error-message-title">{{ errorMessage }}</p>
      <p v-else-if="errorSubtitle" class="error-message-subtitle">{{ errorSubtitle }}</p>


      <form class="login-form" @submit.prevent="submitVote">
        <div v-if="election.questions?.length" class="question-list">
          <div v-for="(question, qIndex) in election.questions" :key="qIndex" class="question-block">
            <label class="question-label">{{ question.text }}</label>
            <p class="question-hint">({{ formatQuestionType(question.type) }})</p>

            <div v-if="hasOptions(question)" class="options-list">
              <div v-for="(option, oIndex) in selectableOptions(question)" :key="option.id" class="option-row">
                <RadioButton v-if="question.type === 'SINGLE_CHOICE'" :inputId="`q-${qIndex}-${oIndex}`" :name="`question-${qIndex}`" :value="option.id" v-model="answers[qIndex]" />
                <Checkbox v-else :inputId="`q-${qIndex}-${oIndex}`" :value="option.id" v-model="answers[qIndex]" @change="handleSelection(question, qIndex)" />
                <label :for="`q-${qIndex}-${oIndex}`">{{ optionLabel(option) }}</label>
              </div>

              <button
                v-if="getEmptyBallotOption(question)"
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

            <div v-else class="field">
              <InputText :id="`question-${qIndex}`" v-model="answers[qIndex]" type="text" :placeholder="t('voter.yourAnswer')" />
            </div>

            <p v-if="question.type === 'MULTIPLE_CHOICE' && question.maxChoices" class="question-note">{{ t("voter.chooseUpTo", { maxChoices: question.maxChoices }) }}</p>
          </div>
        </div>

        <p v-else class="empty-text">{{ t("voter.noQuestions") }}</p>

        <div class="form-actions">
          <Button :label="isSubmitting ? t('voter.submitLoading') : t('voter.submit')" type="submit" class="btn-primary" :loading="isSubmitting" :disabled="isSubmitting" />
          <Button
            :label="isSubmitting ? t('voter.submitLoading') : t('voter.emptyVote')"
            type="button"
            class="btn-secondary"
            :loading="isSubmitting"
            :disabled="isSubmitting || !hasSelectableEmptyBallotOptions"
            @click="submitEmptyBallot"
          />
        </div>
      </form>
    </div>

    <div v-else-if="errorMessage || errorSubtitle || errorMessageArray.length > 0" class="auth-card">
      <p class="eyebrow">{{ t("common.brand") }}</p>
      <div v-if="errorMessageArray.length > 0" class="error-list">
        <p v-for="(err, index) in errorMessageArray" :key="index" class="error-message">
          {{ t(err.key, err.params) }}
        </p>
      </div>
      <p v-if="errorMessage" class="error-message-title">{{ errorMessage }}</p>
      <p v-if="errorSubtitle" class="error-message-subtitle">{{ errorSubtitle }}</p>
    </div>

    <div v-if="isSubmitting" class="loading-overlay">
      <div class="loading-spinner-box">
        <div class="spinner"></div>
        <p class="loading-text">{{ t("voter.ballotEncrypting") }}</p>
      </div>
    </div>

    <div v-if="showEmptyBallotConfirm" class="modal-overlay" @click.self="cancelEmptyBallot">
      <div class="modal-content" role="dialog" aria-modal="true">
        <h2 class="modal-title">{{ t("voter.emptyBallotConfirmTitle") }}</h2>
        <p class="modal-message">{{ t("voter.emptyBallotConfirmMessage") }}</p>
        <div class="modal-actions">
          <Button :label="t('voter.emptyBallotCancel')" type="button" class="btn-secondary" :disabled="isSubmitting" @click="cancelEmptyBallot" />
          <Button :label="isSubmitting ? t('voter.submitLoading') : t('voter.emptyBallotConfirm')" type="button" class="btn-primary" :loading="isSubmitting" :disabled="isSubmitting" @click="confirmEmptyBallot" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
//=================
// Imports
//=================
import { computed, onMounted, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRouter, useRoute } from "vue-router";
import { useApi } from "@/composables/useApi";
import { i18n } from "@/i18n";
import Button from "primevue/button";
import Checkbox from "primevue/checkbox";
import InputText from "primevue/inputtext";
import RadioButton from "primevue/radiobutton";
import { CryptoUtils } from "@/composables/useCrypto.js";
import { CryptoConstants } from "@/composables/CryptoConstants.js";

//=================
// Variables
//=================
const { t } = useI18n();
const router = useRouter();
const route = useRoute();
const { apiFetch } = useApi();
const election = ref(null);
const answers = ref({});
const sessionToken = ref(null);
const errorMessage = ref("");
const errorSubtitle = ref("");
const isSubmitting = ref(false);
const showEmptyBallotConfirm = ref(false);
const EMPTY_BALLOT_OPTION_TEXT = "ABSTAIN";
const hasSelectableEmptyBallotOptions = computed(() => {
  const questions = election.value?.questions ?? [];
  return questions.length > 0 && questions.every((question) => getEmptyBallotOption(question));
});
const errorMessageArray = ref([]);

//=================
// Helper Functions
//=================
function setErrorMessage(message) {
  errorMessage.value = message;
}

function setVoteClosedError() {
  errorMessage.value = t("voter.voteClosedTitle");
  errorSubtitle.value = t("voter.voteClosedSubtitle");
}

function clearErrorMessage() {
  setErrorMessage("");
  errorSubtitle.value = "";
}

//=================
// Functions
//=================
function formatQuestionType(type) {
  if (!type) return t("common.questionTypes.unknown");
  if (type === "SINGLE_CHOICE") return t("common.questionTypes.singleChoice");
  if (type === "MULTIPLE_CHOICE") return t("common.questionTypes.multipleChoice");
  return t("common.questionTypes.unknown");
}

function hasOptions(question) {
  return Array.isArray(question.options) && question.options.length > 0;
}

function optionLabel(option) {
  return option.text === EMPTY_BALLOT_OPTION_TEXT ? t("voter.abstain") : option.text;
}

// Voters have no language selector, so the voter UI follows the election's language.
// Set the global locale (like SettingsStore) so the thank-you page inherits it too.
function applyElectionLanguage(language) {
  const map = { en: "en", de: "de", zh: "ch", ch: "ch" };
  const target = map[(language || "").toLowerCase()];
  if (target) {
    i18n.global.locale.value = target;
  }
}

function getEmptyBallotOption(question) {
  if (!Array.isArray(question.options) || question.options.length === 0) {
    return null;
  }

  const lastOption = question.options[question.options.length - 1];
  return lastOption.text === EMPTY_BALLOT_OPTION_TEXT ? lastOption : null;
}

function visibleOptions(question) {
  if (!Array.isArray(question.options)) {
    return [];
  }

  return question.options;
}

function selectableOptions(question) {
  const abstainOption = getEmptyBallotOption(question);
  if (!abstainOption) {
    return visibleOptions(question);
  }

  return visibleOptions(question).filter((option) => option.id !== abstainOption.id);
}

function isAbstainSelected(question, qIndex) {
  const abstainOption = getEmptyBallotOption(question);
  if (!abstainOption) {
    return false;
  }

  const selected = answers.value[qIndex];
  if (Array.isArray(selected)) {
    return selected.includes(abstainOption.id);
  }

  return selected === abstainOption.id;
}

function toggleAbstain(question, qIndex) {
  const abstainOption = getEmptyBallotOption(question);
  if (!abstainOption) {
    return;
  }

  const currentlySelected = isAbstainSelected(question, qIndex);

  if (question.type === "MULTIPLE_CHOICE") {
    answers.value[qIndex] = currentlySelected ? [] : [abstainOption.id];
  } else {
    answers.value[qIndex] = currentlySelected ? null : abstainOption.id;
  }
}

function initializeAnswers(questions) {
  questions?.forEach((question, index) => {
    if (hasOptions(question)) {
      answers.value[index] = question.type === "MULTIPLE_CHOICE" ? [] : null;
      return;
    }

    answers.value[index] = "";
  });
}

function handleSelection(question, qIndex) {
  if (question.type !== "MULTIPLE_CHOICE") {
    return;
  }

  let selected = answers.value[qIndex] || [];
  const abstainOption = getEmptyBallotOption(question);

  // Selecting a regular option clears any abstain selection.
  if (abstainOption && selected.includes(abstainOption.id)) {
    selected = selected.filter((id) => id !== abstainOption.id);
    answers.value[qIndex] = selected;
  }

  if (question.maxChoices && selected.length > question.maxChoices) {
    selected.pop();
    answers.value[qIndex] = [...selected];
  }
}

function selectEmptyBallotOptions() {
  election.value?.questions?.forEach((question, qIndex) => {
    const emptyBallotOption = getEmptyBallotOption(question);
    if (emptyBallotOption) {
      if (question.type === "MULTIPLE_CHOICE") {
        answers.value[qIndex] = [emptyBallotOption.id];
      } else {
        answers.value[qIndex] = emptyBallotOption.id;
      }
    }
  });
}

function checkLastOptionChecked(question, qIndex) {
  const selected = answers.value[qIndex];
  const lastOptionId = question.options[question.options.length - 1].id;
  return selected.includes(lastOptionId);
}

function submitEmptyBallot() {
  showEmptyBallotConfirm.value = true;
}

function cancelEmptyBallot() {
  if (isSubmitting.value) {
    return;
  }
  showEmptyBallotConfirm.value = false;
}

async function confirmEmptyBallot() {
  selectEmptyBallotOptions();
  await submitVote();
  showEmptyBallotConfirm.value = false;
}

function generateNonce() {
  const array = new BigUint64Array(1);
  crypto.getRandomValues(array);
  return array[0];
}

function postVote(payload) {
  return apiFetch("/api/voter/vote", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

function navigateToThankYou() {
  router.push("/thank-you");
}

function handleRequestError(error, fallbackMessage) {
  if (error?.status === 400) {
    setVoteClosedError();
    return;
  }

  setErrorMessage(error.message || fallbackMessage);
}

/**
 * Helper function to handle all encryption and ZKP generations for a ballot.
 * @param {Array} questionsList - Vue ref value containing questions and options
 * @param {Array} answersState - Array that given a question index gives the chosen option
 * @param {string} publicKeyStr - The election public key string
 * @returns {Array} The encrypted and formatted questions payload
 */
function encryptBallotData(questionsList, answersState, publicKeyStr) {
  const h = BigInt(publicKeyStr);

  return questionsList.map((q, qIndex) => {
    const currentAnswer = answersState[qIndex];

    // Encrypt every individual option & generate its individual ZKP
    const encryptedOptionsData = q.options.map((opt) => {
      let isSelected = false;

      if (currentAnswer !== undefined && currentAnswer !== null) {
        if (q.type === "SINGLE_CHOICE") {
          // Single choice stores a single option ID string
          isSelected = currentAnswer === opt.id;
        } else if (q.type === "MULTIPLE_CHOICE" && Array.isArray(currentAnswer)) {
          // Multiple choice stores an array of option ID strings
          isSelected = currentAnswer.includes(opt.id);
        }
      }
      const m = isSelected ? 1n : 0n;

      const encryption = CryptoUtils.encryptOption(m, h);
      const disjunctiveZkp = CryptoUtils.generateGeneralizedDisjunctiveZkp(election.value.id, m, encryption.x, encryption.y, encryption.r, h, 0n, 1n);

      return {
        optionId: opt.id, // keep  reference for mapping if needed
        x: encryption.x.toString(),
        y: encryption.y.toString(),
        r: encryption.r, // temporary tracking for overall ZKP calculation
        disjunctiveZkp,
      };
    });
    let overallZkpValues = null;
    let blankProof = null;

    // Generate the overall sum ZKP for this entire question
    if (q.type === "SINGLE_CHOICE") {
      const overallZkp = CryptoUtils.generateOverallZkp(election.value.id, encryptedOptionsData, h, 1n);
      overallZkpValues = {
        overallEvalue: [overallZkp.overallEvalue],
        overallSvalue: [overallZkp.overallSvalue],
        x: overallZkp.x,
        y: overallZkp.y,
      };
      blankProof = {
        eZero: generateNonce(),
        sZero: generateNonce(),
        eSigma: generateNonce(),
        sSigma: generateNonce(),
        alphaZero: generateNonce(),
        betaZero: generateNonce(),
        alphaSigma: generateNonce(),
        betaSigma: generateNonce()
      }
    } else if (q.type === "MULTIPLE_CHOICE") {

      const mZero = checkLastOptionChecked(q, qIndex) ? 1n : 0n;
      const candidateOptionsData = encryptedOptionsData.slice(0, -1);
      const overallValues = CryptoUtils.generateOverallZkp(election.value.id, candidateOptionsData, h);

      let actualSelectionsCount = 0n;
      const emptyBallotEncryptedValues = encryptedOptionsData.at(-1);
      const r = mZero === 1n ? BigInt(emptyBallotEncryptedValues.r) : BigInt(overallValues.r);

      try {
        if (Array.isArray(currentAnswer)) {
          actualSelectionsCount = BigInt(currentAnswer.filter(Boolean).length);
        } else if (currentAnswer) {
          actualSelectionsCount = 1n;
        }

        const minChoices = BigInt(q.minChoices || 0);
        const maxChoices = BigInt(q.maxChoices || 0);

        if (mZero === 0n && (actualSelectionsCount < minChoices || actualSelectionsCount > maxChoices)) {
          console.error("Message 'm' is out of the specified [min, max] range.");
        }

        if (mZero === 1n) {
          actualSelectionsCount = -1n;
        }

        const overallZkp = CryptoUtils.generateOverallProofEmptyBallot(election.value.id, actualSelectionsCount,
                                                                      BigInt(emptyBallotEncryptedValues.x), BigInt(emptyBallotEncryptedValues.y),
                                                                      BigInt(overallValues.x), BigInt(overallValues.y), r, h, q.minChoices,
                                                                      q.maxChoices, mZero);
        overallZkpValues = {
          e: overallZkp.e,
          s: overallZkp.s,
          x: overallValues.x,
          y: overallValues.y,
        };
      } catch (error) {
        console.error(error.message);
      }

      try {
        const rBlank = mZero === 1n ? BigInt(overallValues.r) : BigInt(emptyBallotEncryptedValues.r);
        const {eZero, sZero, eSigma, sSigma} = CryptoUtils.generateBlankProof(election.value.id, emptyBallotEncryptedValues.x, emptyBallotEncryptedValues.y, overallValues.x, overallValues.y, h, rBlank, mZero);
        blankProof = {
          eZero: eZero,
          sZero: sZero,
          eSigma: eSigma,
          sSigma: sSigma,
          alphaZero: emptyBallotEncryptedValues.x.toString(),
          betaZero: emptyBallotEncryptedValues.y.toString(),
          alphaSigma: overallValues.x.toString(),
          betaSigma: overallValues.y.toString()
        };
      } catch (error) {
        console.error(error.message);
      }
    }

    // Format to clean payload (strip out 'r' so it's not leaked to backend!)
    return {
      questionId: q.id,
      questionType: q.type,
      questionMin: q.minChoices,
      questionMax: q.maxChoices,
      options: encryptedOptionsData.map((o) => ({
        optionId: o.optionId,
        x: o.x,
        y: o.y,
        disjunctiveZkp: o.disjunctiveZkp,
      })),
      blankProof: blankProof,
      overallZkp: overallZkpValues
    };
  });
}

//=================
// Lifecycle
//=================

function sanitizePayload(obj) {
  return JSON.parse(JSON.stringify(obj, (key, value) =>
      typeof value === 'bigint' ? value.toString() : value
  ));
}

function validateBallot() {
  const errors = [];

  election.value.questions.forEach((q, index) => {
    if (q.type !== "MULTIPLE_CHOICE") return;

    const currentAnswer = answers.value[index] || [];
    const isBlank = getEmptyBallotOption(q) && currentAnswer.includes(getEmptyBallotOption(q).id);

    if (!isBlank) {
      const count = currentAnswer.length;
      if (count < q.minChoices) {
        errors.push({ key: "voter.errorMin", params: { text: q.text, min: q.minChoices } });
      } else if (count > q.maxChoices) {
        errors.push({ key: "voter.errorMax", params: { text: q.text, max: q.maxChoices } });
      }
    }
  });

  return errors;
}

async function submitVote() {
  const validationErrors = validateBallot();
  if (validationErrors.length > 0) {
    errorMessageArray.value = validationErrors;
    errorMessage.value = "";
    return;
  }

  if (isSubmitting.value) {
    return;
  }

  isSubmitting.value = true;
  clearErrorMessage();

  if (!election.value?.publicKey) {
    setErrorMessage(t("voter.loadingEncryptionParams"));
    isSubmitting.value = false;
    return;
  }

  try {
    const encryptedQuestions = encryptBallotData(election.value.questions, answers.value, election.value.publicKey);

    const payload = {
      voterToken: sessionToken.value,
      electionId: election.value.id,
      questions: encryptedQuestions,
    };

    const safePayload = sanitizePayload(payload);
    console.log("Submitting filled ballot payload:", safePayload);

    const trackingCode = await postVote(safePayload);
    console.log("Vote submitted successfully. Tracking code:", trackingCode);

    navigateToThankYou();
  } catch (error) {
    handleRequestError(error, t("voter.submitFailed"));
  } finally {
    isSubmitting.value = false;
  }
}

onMounted(async () => {
  clearErrorMessage();
  const fingerprint = route.query.fingerprint;
  if (!fingerprint) {
    setErrorMessage(t("voter.missingFingerprint"));
    return;
  }

  try {
    const response = await apiFetch("/api/voter/validate", {
      method: "POST",
      body: JSON.stringify({ fingerprint: fingerprint }),
    });

    sessionToken.value = response.voterToken;
    applyElectionLanguage(response.language);
    election.value = {
      id: response.id,
      title: response.title,
      description: response.description,
      publicKey: response.publicKey,
      questions: (response.questions || []).map((question) => ({
        id: question.id,
        text: question.text,
        type: question.type,
        minChoices: question.minChoices,
        maxChoices: question.maxChoices,
        options: question.options,
      })),
    };
    initializeAnswers(election.value.questions);
  } catch (error) {
    console.error("Validation error:", error);
    if (error?.status === 400) {
      setVoteClosedError();
      return;
    }

    setErrorMessage(error.message || t("voter.validationFailed"));
  }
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

.abstain-toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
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

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(13, 32, 44, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  z-index: 1000;
}

.modal-content {
  width: min(440px, 100%);
  background: #ffffff;
  border-radius: 18px;
  padding: 28px;
  box-shadow: 0 24px 48px rgba(15, 32, 44, 0.28);
}

.modal-title {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.35rem;
  font-weight: 700;
  margin: 0 0 12px;
  color: #0d2d3a;
}

.modal-message {
  color: #4f6671;
  line-height: 1.5;
  margin: 0 0 24px;
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  flex-wrap: wrap;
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

.error-message-title {
  margin: 0 0 0.35rem;
  font-size: 1.25rem;
  font-weight: 700;
  color: #ce3e4f;
}

.error-message {
  color: #ce3e4f; /* oder jede andere rot-ähnliche Farbe */
}

.error-message-subtitle {
  margin: 0;
  font-size: 0.98rem;
  line-height: 1.45;
  color: #6e4650;
}

.loading-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  background: rgba(255, 255, 255, 0.75); /*grey out page*/
  backdrop-filter: blur(4px);            /* blurrs background */
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;                        
  pointer-events: all;                
}

.loading-spinner-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  background: #ffffff;
  padding: 32px 40px;
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(15, 32, 44, 0.1);
  border: 1px solid #e2e9ee;
}

.spinner {
  width: 48px;
  height: 48px;
  border: 4px solid #e3edf2;
  border-top: 4px solid #0f5e79; /* Nutzt deine Primärfarbe aus den anderen Views */
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

.loading-text {
  font-family: "Plus Jakarta Sans", sans-serif;
  font-size: 1rem;
  font-weight: 600;
  color: #0d2d3a;
  margin: 0;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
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
<!-- The fancy Abstain was done with help of AI -->