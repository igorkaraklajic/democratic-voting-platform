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
          <textarea id="secret-key" v-model="secretKeyText" :placeholder="t('results.secretKeyPlaceholder')" rows="6"></textarea>

          <div class="form-actions">
            <button type="button" class="btn-secondary btn-small" @click.prevent="triggerFileUpload">
              <i class="pi pi-upload"></i>
              {{ t('results.uploadKeyFile') }}
            </button>

            <input
                id="secret-key-upload"
                type="file"
                ref="fileInputRef"
                style="display: none"
                accept=".txt"
                @change="handleFileUpload"
            />

            <Button class="btn-primary" type="submit" :disabled="isSubmitting || isReadingFile" :label="isSubmitting ? t('results.fetching') : t('results.loadButton')" />
          </div>

          <p v-if="resultError" class="error-text">{{ resultError }}</p>
        </form>
      </section>

      <section v-if="resultData" class="results-output">
        <h2>{{ t("results.resultHeading") }}</h2>

        <div class="election-details">
          <h3 class="election-title">{{ election.title }}</h3>
          <p class="election-description">{{ election.description || t("home.noDescription") }}</p>
          <div class="election-meta">
            <div class="meta-item">
              <span class="meta-label">{{ t('results.startTime') }}</span>
              <span class="meta-value">{{ formatDateTime(election.startAt) }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">{{ t('results.endTime') }}</span>
              <span class="meta-value">{{ formatDateTime(election.endAt) }}</span>
            </div>
          </div>
        </div>

        <div class="turnout-card">
          <div class="turnout-header">
            <div>
              <h3>{{ t('results.voterTurnout') }}</h3>
              <p>{{ t('results.voterTurnoutDescription', {
                cast: getCastBallotCount(resultData),
                eligible: getEligibleVoterCount(resultData),
              }) }}</p>
            </div>

            <div class="turnout-actions">
              <span class="turnout-value">{{ formatVoterTurnout(getVoterTurnout(resultData)) }}</span>
            </div>
          </div>

          <div
              class="turnout-progress"
              role="progressbar"
              :aria-label="t('results.voterTurnoutAriaLabel', { turnout: formatVoterTurnout(getVoterTurnout(resultData)) })"
              :aria-valuenow="getVoterTurnoutPercentage(getVoterTurnout(resultData))"
              aria-valuemin="0"
              aria-valuemax="100"
          >
            <progress class="turnout-progress-fill" :value="getVoterTurnoutPercentage(getVoterTurnout(resultData))"
                      max="100"></progress>
          </div>

          <div class="turnout-scale">
            <span>{{ t('results.zeroPercent') }}</span>
            <span>{{ t('results.hundredPercent') }}</span>
          </div>
        </div>

        <div class="results-container">
          <div v-for="question in resultData.questions" :key="question.questionId" class="question-card">
            <div class="question-header">
              <h3>{{ question.text }}</h3>
              <span class="question-type">{{ formatQuestionType(question.type) }}</span>
            </div>

            <div class="options-list">
              <div v-for="option in question.options" :key="option.optionId" class="option-item">

                <!-- 1. The Header: Handles renaming ABSTAIN to Abstain -->
                <div class="option-header">
                  <span class="option-text">
                    {{ option.text === 'ABSTAIN' ? t('results.abstain') : option.text }}
                  </span>

                  <span class="vote-count">
                    {{ option.numOfVotes }}
                    {{ option.text === 'ABSTAIN'
                      ? (option.numOfVotes === 1 ? t('results.time') : t('results.times'))
                      : (option.numOfVotes === 1 ? t('results.vote') : t('results.votes'))
                    }}
                  </span>
                </div>

                <!-- 2. The Progress Bar: Only shows if the option is NOT 'ABSTAIN' -->
                <div v-if="option.text !== 'ABSTAIN'" class="progress-bar-container">
                  <progress
                      class="progress-bar"
                      :value="getPercentage(option.numOfVotes, question.options)"
                      max="100"></progress>
                </div>

                <!-- 3. The Percentage: Only shows if the option is NOT 'ABSTAIN' -->
                <span v-if="option.text !== 'ABSTAIN'" class="percentage">
                  {{ getSharePercentage(option.numOfVotes, question.options) }}%
                </span>

              </div>
            </div>


            <div class="question-footer">
              <span class="total-votes">
                {{ t('results.totalVotes') }}: {{ getTotalVotes(question.options) }}
              </span>
            </div>
          </div>
        </div>

        <Button
          :label="t('results.downloadPdf')"
          icon="pi pi-file-pdf"
          severity="info"
          :loading="isExportingPdf"
          :disabled="isExportingPdf"
          @click="handlePDFExport"
        />

        <ElectionPDFExporter ref="pdfExporterRef" :election="election" :resultData="resultData"/>
      </section>
    </div>

    <div v-if="isExportingPdf" class="pdf-loading-overlay">
      <div class="pdf-loading-card">
        <i class="pi pi-spin pi-spinner pdf-loading-spinner"></i>
        <p class="pdf-loading-text">{{ t("results.generatingPdf") }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
//=================
// Imports
//=================
import {onMounted, ref} from "vue";
import {useRoute} from "vue-router";
import {useI18n} from "vue-i18n";
import {useApi} from "@/composables/useApi";
import {CryptoConstants} from "@/composables/CryptoConstants.js";
import {useElectionPrivateKeyStore} from "@/stores/ElectionPrivateKeyStore.js";
import ElectionPDFExporter from "@/components/pdfExporter.vue";

//=================
// Variables
//=================
const {t} = useI18n();
const {apiFetch} = useApi();
const route = useRoute();
const keyStore = useElectionPrivateKeyStore();

const election = ref(null);
const loading = ref(true);
const loadError = ref("");
const secretKeyText = ref("");
const resultText = ref("");
const resultData = ref(null);
const resultError = ref("");
const isSubmitting = ref(false);
const showRawData = ref(false);
const fileInputRef = ref(null);
const isReadingFile = ref(false);

//=================
// Functions
//=================
function formatQuestionType(type) {
  if (type === "SINGLE_CHOICE") return t("common.questionTypes.singleChoice");
  if (type === "MULTIPLE_CHOICE") return t("common.questionTypes.multipleChoice");
  return t("common.questionTypes.unknown");
}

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

const pdfExporterRef = ref(null);
const isExportingPdf = ref(false);
const handlePDFExport = async () => {
  if (!pdfExporterRef.value || isExportingPdf.value) {
    return;
  }

  isExportingPdf.value = true;
  try {
    await pdfExporterRef.value.triggerDownload();
  } catch (error) {
    console.error("Error while generating PDF:", error);
  } finally {
    isExportingPdf.value = false;
  }
};

function toBigInt(value) {
  if (typeof value === "bigint") return value;
  if (typeof value === "number" && Number.isFinite(value)) return BigInt(value);
  if (typeof value === "string" && value.trim() !== "") return BigInt(value.trim());
  return null;
}

function modPow(base, exponent, modulus) {
  if (modulus === 1n) return 0n;

  let result = 1n;
  let currentBase = ((base % modulus) + modulus) % modulus;
  let currentExponent = exponent;

  while (currentExponent > 0n) {
    if (currentExponent % 2n === 1n) {
      result = (result * currentBase) % modulus;
    }

    currentExponent /= 2n;
    currentBase = (currentBase * currentBase) % modulus;
  }

  return result;
}

function parseSecretKeyInput(value) {
  const trimmedValue = value.trim();

  if (!trimmedValue) {
    return null;
  }

  if (!trimmedValue.startsWith("{") && !trimmedValue.startsWith("[") && !trimmedValue.startsWith('"')) {
    return trimmedValue.replace(/\D/g, '');
  }

  try {
    return JSON.parse(trimmedValue);
  } catch {
    return trimmedValue;
  }
}

function triggerFileUpload() {
  if (fileInputRef.value) {
    fileInputRef.value.click();
  }
}

function handleFileUpload(event) {
  const file = event.target.files[0];
  if (!file) return;

  isReadingFile.value = true;
  resultError.value = "";

  const reader = new FileReader();

  reader.onload = (e) => {
    const result = e.target?.result;
    if (typeof result === "string") {
      secretKeyText.value = result;
    }
    isReadingFile.value = false;
  };

  reader.onerror = () => {
    resultError.value = t("results.fileReadError");
    isReadingFile.value = false;
  }

  reader.readAsText(file);
  event.target.value = null;
}

function getPrivateKeyFromSecret(secretKey) {
  if (secretKey == null) {
    return null;
  }

  if (typeof secretKey === "bigint") {
    return secretKey;
  }

  if (typeof secretKey === "number" && Number.isFinite(secretKey)) {
    return BigInt(secretKey);
  }

  if (typeof secretKey === "string") {
    const trimmedValue = secretKey.trim();
    if (!trimmedValue) {
      return null;
    }

    if (/^0x[0-9a-f]+$/i.test(trimmedValue) || /^-?[0-9]+$/.test(trimmedValue)) {
      return BigInt(trimmedValue);
    }

    return null;
  }

  if (typeof secretKey === "object") {
    const candidateKey = secretKey.privateKey ?? secretKey.secretKey ?? secretKey.key_share ?? secretKey.x_coordinate;
    return getPrivateKeyFromSecret(candidateKey);
  }

  return null;
}

function getQuestionId(question) {
  return question.questionId ?? question.id ?? question.question_id;
}

function getOptionId(option) {
  return option.optionId ?? option.id ?? option.option_id;
}

function getOptionCiphertext(option) {
  const c1 = option.c1 ?? option.cypherX ?? option.x ?? option.C1 ?? option.ciphertext?.c1 ?? option.ciphertext?.x;
  const c2 = option.c2 ?? option.cypherY ?? option.y ?? option.C2 ?? option.ciphertext?.c2 ?? option.ciphertext?.y;

  return {
    c1: toBigInt(c1),
    c2: toBigInt(c2),
  };
}

function decryptTallyValue(option, privateKey, fallbackLimit) {
  if (option.numOfVotes !== undefined && option.numOfVotes !== null && Number.isFinite(Number(option.numOfVotes))) {
    return Number(option.numOfVotes);
  }

  const {c1, c2} = getOptionCiphertext(option);

  if (c1 === null || c2 === null) {
    if (option.numOfVotes !== undefined && option.numOfVotes !== null && Number.isFinite(Number(option.numOfVotes))) {
      return Number(option.numOfVotes);
    }
    return null;
  }

  if (privateKey === null) {
    return null;
  }

  const p = CryptoConstants.P;
  const generator = CryptoConstants.G;
  const encryptedMessage = (c2 * modPow(modPow(c1, privateKey, p), p - 2n, p)) % p;
  const searchLimit = Number.isFinite(fallbackLimit) && fallbackLimit >= 0 ? fallbackLimit : 1000;

  let currentValue = 1n;
  for (let votes = 0; votes <= searchLimit; votes += 1) {
    if (currentValue === encryptedMessage) {
      return votes;
    }

    currentValue = (currentValue * generator) % p;
  }

  return null;
}

function normalizeResultQuestion(question, privateKey, fallbackLimit) {
  const options = Array.isArray(question.options)
      ? question.options.map((option) => {
        const decryptedVotes = decryptTallyValue(option, privateKey, fallbackLimit);

        return {
          ...option,
          optionId: getOptionId(option),
          numOfVotes: decryptedVotes,
        };
      })
      : [];

  return {
    ...question,
    questionId: getQuestionId(question),
    options,
  };
}

function normalizeResultsPayload(payload, privateKey, fallbackLimit) {
  const questions = Array.isArray(payload?.questions) ? payload.questions.map((question) => normalizeResultQuestion(question, privateKey, fallbackLimit)) : [];

  return {
    ...payload,
    questions,
  };
}

function clampTurnout(value) {
  const turnout = Number(value);
  if (!Number.isFinite(turnout)) return 0;
  return Math.min(Math.max(turnout, 0), 1);
}

function formatVoterTurnout(value) {
  return new Intl.NumberFormat("en-GB", {
    style: "percent",
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  }).format(clampTurnout(value));
}

function getVoterTurnoutPercentage(value) {
  return Math.round(clampTurnout(value) * 1000) / 10;
}

function getEligibleVoterCount(data = resultData.value ?? election.value) {
  const explicitCount = Number(data?.eligibleVoterCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  return Array.isArray(election.value?.voters) ? election.value.voters.length : 0;
}

function getCastBallotCount(data = resultData.value ?? election.value) {
  const explicitCount = Number(data?.castBallotCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  return Math.round(clampTurnout(data?.voterTurnout) * getEligibleVoterCount(data));
}

function getVoterTurnout(data = resultData.value ?? election.value) {
  const explicitTurnout = Number(data?.voterTurnout);
  if (Number.isFinite(explicitTurnout)) return clampTurnout(explicitTurnout);

  const eligibleVoterCount = getEligibleVoterCount(data);
  if (eligibleVoterCount === 0) return 0;

  return getCastBallotCount(data) / eligibleVoterCount;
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

async function fetchResults({preserveResult = false} = {}) {
  resultError.value = "";
  resultText.value = "";
  if (!preserveResult) {
    resultData.value = null;
    showRawData.value = false;
  }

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
    const secretKeyPayload = parseSecretKeyInput(secretKeyText.value);
    const privateKey = getPrivateKeyFromSecret(parseSecretKeyInput(secretKeyText.value)) ?? getPrivateKeyFromSecret(keyStore.privateKey);

    if (privateKey === null) {
      resultError.value = t("results.invalidKeyFormat");
      isSubmitting.value = false;
      return;
    }

    const payload = {
      creatorId: election.value.creatorId,
      electionId: election.value.id,
      secretKey: secretKeyPayload,
    };

    const data = await apiFetch("/api/elections/results", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
    });

    const parsedData = typeof data === "string" ? JSON.parse(data) : data;
    const fallbackLimit = Number(election.value.voterCount ?? election.value.voters?.length ?? election.value.maxVotes ?? 1000);

    //this is a check if key correct
    const normalizedData = normalizeResultsPayload(parsedData, privateKey, fallbackLimit);
    let totalOptionsChecked = 0;
    let failedDecryptions = 0;

    if (normalizedData && Array.isArray(normalizedData.questions)) {
      normalizedData.questions.forEach(question => {
        if (Array.isArray(question.options)) {
          question.options.forEach(option => {
            const c1 = option.c1 ?? option.cypherX ?? option.x ?? option.C1 ?? option.ciphertext?.c1 ?? option.ciphertext?.x;
            const c2 = option.c2 ?? option.cypherY ?? option.y ?? option.C2 ?? option.ciphertext?.c2 ?? option.ciphertext?.y;


            if (c1 !== undefined && c2 !== undefined && c1 !== null && c2 !== null) {
              totalOptionsChecked++;
              if (option.numOfVotes === null) {
                failedDecryptions++;
              }
            }
          });
        }
      });
    }


    if (totalOptionsChecked > 0 && failedDecryptions === totalOptionsChecked) {
      resultError.value = t("results.wrongKey");
      resultData.value = null; // Bleibt auf der Formular-Seite
    } else {
      resultText.value = JSON.stringify(parsedData, null, 2);
      resultData.value = normalizedData;
    }

  } catch (error) {
    console.error("Error while fetching results:", error);
    resultError.value = t("results.fetchError");
  } finally {
    isSubmitting.value = false;
  }
}

async function updateVoterTurnout() {
  await fetchResults({preserveResult: true});
}

function getTotalVotes(options) {
  return (options || []).reduce((sum, opt) => sum + Number(opt.numOfVotes || 0), 0);
}

function getPercentage(votes, options) {
  const validOptions = (options || []).filter(opt => opt.text !== 'ABSTAIN');
  if (validOptions.length === 0) return 0;
  const maxVotes = Math.max(...validOptions.map(opt => opt.numOfVotes || 0));
  if (maxVotes === 0) return 0;
  return Math.round((votes / maxVotes) * 100);
}

// Share of all ballots cast for this question (sums to ~100% across options),
// distinct from getPercentage() which scales the bar against the leading candidate.
function getSharePercentage(votes, options) {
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
onMounted(() => {
  if (keyStore.privateKey !== null && keyStore.privateKey !== undefined) {
    secretKeyText.value = String(keyStore.privateKey);
  }

  loadElection();
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.results-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 32px 20px 48px;
  color: #0d2d3a;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
  box-sizing: border-box;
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
  transition: border-color 0.2s ease,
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

.election-details {
  padding-bottom: 18px;
  border-bottom: 1px solid #e2e9ee;
  margin-bottom: 18px;
}

.election-meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-top: 12px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.meta-label {
  font-size: 0.85rem;
  font-weight: 600;
  color: #5c737f;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.meta-value {
  font-size: 0.95rem;
  color: #0d2d3a;
  font-weight: 500;
}

@media (max-width: 780px) {
  .election-meta {
    grid-template-columns: 1fr;
  }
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
  justify-content: space-between;
  align-items: center;
}

.btn-small {
  padding: 8px 12px;
  font-size: 0.85rem;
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
  transition: transform 0.2s ease,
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

.turnout-card {
  background: #f7fafc;
  border: 1px solid #e2e9ee;
  border-radius: 14px;
  padding: 18px;
  margin: 18px 0 22px;
}

.turnout-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 18px;
  margin-bottom: 14px;
}

.turnout-header h3 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.05rem;
  margin: 0 0 4px;
}

.turnout-header p {
  margin: 0;
  color: #5c737f;
}

.turnout-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.turnout-value {
  color: #0f5e79;
  font-size: 1.6rem;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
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
  background: #0f5e79;
  border-radius: inherit;
}

.turnout-progress-fill::-moz-progress-bar {
  background: #0f5e79;
  border-radius: inherit;
}

.turnout-scale {
  display: flex;
  justify-content: space-between;
  margin-top: 0.45rem;
  color: #5c737f;
  font-size: 0.85rem;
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
  display: block;
  width: 100%;
  height: 100%;
  border: 0;
  background: transparent;
  appearance: none;
}

.progress-bar::-webkit-progress-bar {
  background: transparent;
}

.progress-bar::-webkit-progress-value {
  background: linear-gradient(90deg, #0f5e79 0%, #1a7a9d 100%);
}

.progress-bar::-moz-progress-bar {
  background: linear-gradient(90deg, #0f5e79 0%, #1a7a9d 100%);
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
  transition: transform 0.2s ease,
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
  width: 100%;
  max-width: 100%;
  min-width: 0;
  overflow-x: auto;
  overflow-y: hidden;
}

.raw-data-section h3 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1rem;
  margin-bottom: 10px;
  color: #0d2d3a;
}

pre {
  display: block;
  width: 100%;
  max-width: 100%;
  box-sizing: border-box;
  margin: 0;
  background: #0d2d3a;
  color: #f1f5f7;
  border-radius: 12px;
  padding: 16px;
  overflow-x: auto;
  overflow-y: hidden;
  white-space: pre;
  word-break: normal;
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

  .turnout-header {
    flex-direction: column;
  }

  .turnout-actions {
    justify-content: flex-start;
  }

  .btn-secondary {
    width: 100%;
  }
}

.pdf-loading-overlay {
  position: fixed;
  inset: 0;
  background: rgba(13, 45, 58, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.pdf-loading-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 32px 40px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  box-shadow: 0 24px 48px rgba(15, 32, 44, 0.28);
}

.pdf-loading-spinner {
  font-size: 2rem;
  color: #0f5e79;
}

.pdf-loading-text {
  margin: 0;
  font-weight: 600;
  color: #0d2d3a;
}
</style>
