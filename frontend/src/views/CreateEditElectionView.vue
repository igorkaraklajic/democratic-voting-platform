<template>
  <div class="create-election-page app-page-layout">
    <div class="page-header">
      <h1 id="create-election-heading">{{ isEditMode ? t("createElection.title1") : t("createElection.title2") }}</h1>
      <p>{{ t("createElection.subtitle") }}</p>
    </div>

    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <label for="title">{{ t("createElection.titleLabel") }}</label>
          <InputText id="title" v-model="title" :placeholder="t('createElection.titlePlaceholder')" />
        </div>

        <div class="field field-full">
          <label for="description">{{ t("createElection.descriptionLabel") }}</label>
          <Textarea id="description" v-model="description" autoResize rows="5" :placeholder="t('createElection.descriptionPlaceholder')" />
        </div>

        <div class="form-section">
          <div class="form-grid">
            <div class="field">
              <label for="startAt">{{ t("createElection.startAtLabel") }}</label>
              <DatePicker id="startAt" v-model="startAt" showTime hourFormat="24" :minDate="minDate" @date-select="validateDates" />
            </div>

            <div class="field">
              <label for="endAt">{{ t("createElection.endAtLabel") }}</label>
              <DatePicker id="endAt" v-model="endAt" showTime hourFormat="24" :minDate="startAt || minDate" @date-select="validateDates" />
            </div>
          </div>
        </div>
      </div>

      <!-- Loop through all Questions -->
      <div v-for="(question, qIndex) in questions" :key="qIndex" class="field">
        <label for="question">{{ t("createElection.questionLabel", { index: qIndex + 1 }) }}</label>
        <div class="question-container">
          <div class="form-grid">
            <!-- Question Text -->
            <div class="field field-full">
              <label :for="'q-text-' + qIndex">{{ t("createElection.questionTitleLabel") }}</label>
              <InputText :id="'q-text-' + qIndex" v-model="question.text" :placeholder="t('createElection.questionPlaceholder')" />
            </div>

            <!-- Question Type Selection -->

            <!-- Multiple Choice Limits (Only if MC) -->
            <div class="form-section">
              <div class="form-grid" :class="{ 'grid-3-cols': question.type === 'MULTIPLE_CHOICE' }">
                <!-- 1. Type Selection -->
                <div class="field">
                  <label for="question-type">{{ t("createElection.questionTypeLabel") }}</label>
                  <Select
                    v-model="question.type"
                    :options="questionTypes"
                    optionLabel="name"
                    optionValue="value"
                    :placeholder="t('createElection.questionTypePlaceholder')"
                    @change="handleTypeChange(qIndex)"
                    class="w-full"
                  />
                </div>

                <!-- 2. Min Choices -->
                <div class="field" v-if="question.type === 'MULTIPLE_CHOICE'">
                  <label for="min-choices">{{ t("createElection.minChoicesLabel") }}</label>
                  <input v-model.number="question.minChoices" type="number" min="1" :max="question.maxChoices" class="small-number-input" />
                </div>

                <!-- 3. Max Choices -->
                <div class="field" v-if="question.type === 'MULTIPLE_CHOICE'">
                  <label for="max-choices">{{ t("createElection.maxChoicesLabel") }}</label>
                  <input v-model.number="question.maxChoices" type="number" :min="question.minChoices" :max="question.options.length" class="small-number-input" />
                </div>
              </div>
            </div>

            <!-- Options Section -->
            <div class="field field-full">
              <div class="options-section-header">
                <label for="options">{{ t("createElection.optionsLabel") }}</label>
              </div>

              <div class="options-list">
                <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-row">
                  <InputText v-model="option.text" :placeholder="t('createElection.optionPlaceholder', { index: oIndex + 1 })" />
                  <Button v-if="question.options.length > 1" type="button" class="btn-remove btn-small" icon="pi pi-times" text @click="removeOption(qIndex, oIndex)" />
                </div>
              </div>

              <p v-if="hasDuplicateOptions(question)" class="error-text">
                ⚠
                <span class="helper-text" style="font-style: italic;">
                  {{ t('createElection.duplicateOption', 'Duplicate options are not recommended. Please check your selection.') }}
                </span>
              </p>

              <div style="margin-top: 1rem; display: flex; flex-direction: column; gap: 0.5rem;">
                <Button @click="addOption(qIndex)" type="button" class="btn-secondary btn-small add-option-btn" :label="t('createElection.addOption')" />
                <span class="helper-text" style="font-style: italic;">
                  {{ t('createElection.abstainFinePrint', 'Additionally the option to abstain will be included') }}
                </span>
              </div>
            </div>
            <div class="question-header">
              <Button v-if="questions.length > 1" @click="removeQuestion(qIndex)" class="btn-danger btn-small" severity="danger" icon="pi pi-trash" :label="t('createElection.removeQuestion')" />
            </div>
          </div>
        </div>
      </div>

      <Button @click="addQuestion" type="button" class="btn-secondary" :label="t('createElection.addQuestion')" />

      <div class="field field-full">
        <label for="custom-mail">{{ t("createElection.customMailLabel") }}</label>
        <Textarea id="custom-mail" v-model="customMail" autoResize rows="5" :placeholder="t('createElection.customMailPlaceholder')" />
        <MailPreview
          :custom-mail="debouncedCustomMail"
          :title="t('createElection.mailPreviewTitle')"
          :loading-label="t('createElection.mailPreviewLoading')"
          :error-label="t('createElection.mailPreviewError')"
        />
      </div>
      <div class="form-section">
        <div class="form-grid">
          <div class="field field-full">
            <label for="new-voter-email">{{ t("createElection.votersLabel") }}</label>

            <div class="input-group">
              <InputText id="new-voter-email" v-model="newEmail" :placeholder="t('createElection.voterEmailPlaceholder')" @keyup.enter="addEmail" class="flex-1" />
              <Button type="button" @click="addEmail" class="btn-primary btn-inline" :label="t('common.actions.add')" />
            </div>
          </div>
        </div>
      </div>

      <div class="form-section">
        <div class="form-grid">
          <div class="field">
            <!-- CSV Upload -->
            <label for="csv-upload">{{ t("createElection.orUploadCsv") }}</label>
            <div class="field">
              <label for="csv-upload" class="btn-secondary btn-small add-option-btn"> <i class="pi pi-upload"></i> {{ t("common.actions.upload") }} </label>
              <input id="csv-upload" type="file" accept=".csv" @change="handleCsvUpload" class="hidden-input" />
            </div>
          </div>

          <div class="field">
            <label for="transfer-from">{{ t("createElection.transfersLabel") }}</label>

            <div class="input-group">
              <Select inputId="transfer-from" v-model="transferFrom" :options="transferSourceOptions" :placeholder="t('createElection.transferFromEmailPlaceholder')" filter class="flex-1" />
              <span>➔</span>
              <Select inputId="transfer-to" v-model="transferTo" :options="transferTargetOptions" :placeholder="t('createElection.transferToEmailEmailPlaceholder')" filter class="flex-1" />
              <button type="button" @click="addTransfer" class="btn-primary btn-inline">
                {{ t("common.actions.add") }}
              </button>
            </div>
          </div>
        </div>
        <div class="form-grid">
          <div class="field">
            <!-- List of voters -->
            <div class="email-list scrollable-list" v-if="voters.length > 0">
              <div v-for="(email, index) in voters" :key="index" class="email-item">
                <span>{{ email }}</span>
                <Button @click="removeEmail(index)" class="btn-remove" icon="pi pi-times" text />
              </div>
            </div>
            <p v-if="voters.length > 0" class="helper-text">{{ t("createElection.totalVoters", { count: voters.length }) }}</p>
            <p v-else class="empty-state">{{ t("createElection.noVoters") }}</p>
          </div>
          <div class="field">
            <div v-if="transfers.length > 0" class="field scrollable-list">
              <div v-for="item in transfers" :key="`${item.from}-${item.to}`" class="email-row">
                <div class="email-pill">{{ item.from }}</div>
                <span>➔</span>
                <div class="email-pill">{{ item.to }}</div>
                <Button @click="removeTransfer(item)" class="btn-remove" icon="pi pi-times" text />
                <div class="spacer"></div>
              </div>
            </div>
            <p v-if="transfers.length > 0" style="font-size: 0.8rem; color: #666">{{ t("createElection.totalTransfers", { count: transfers.length }) }}</p>
            <p v-if="transfers.length > 0" style="margin-top: 1em">
              <strong>{{ t("createElection.privacyFinePrintTitle") }}</strong>
              {{ t("createElection.privacyFinePrint") }}
            </p>
            <p v-else class="empty-state">{{ t("createElection.noTransfers") }}</p>
          </div>
        </div>
      </div>
    </div>
    <!-- Display global error message if exists -->
    <div v-if="globalErrorMessage" class="error-panel form-section field-full" role="alert">
      <h5>{{ globalErrorMessage }}</h5>
      <ul v-if="backendErrors.length > 0">
        <li v-for="(err, index) in backendErrors" :key="index">
          {{ formatErrorMessage(err) }}
        </li>
      </ul>
    </div>

    <div class="form-section">
      <div class="button-container">
        <Button @click="home" class="btn-primary" label="Back" />

        <!-- Save election Button, checked that can only be pressed once -->
        <Button
          @click="saveElection"
          class="btn-primary"
          :disabled="isSaving"
          :class="{ 'btn-disabled': isSaving }"
          :label="isSaving ? 'Saving...' : isEditMode ? t('createElection.update') : t('createElection.save')"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from "vue";
import { useRouter, useRoute } from "vue-router";
import { useI18n } from "vue-i18n";
import Button from "primevue/button";
import InputText from "primevue/inputtext";
import Textarea from "primevue/textarea";
import DatePicker from "primevue/datepicker";
import MailPreview from "@/components/MailPreview.vue";
import { useApi } from "@/composables/useApi";
import { useNotifications } from "@/composables/useNotifications";
import { CryptoUtils } from "@/composables/useCrypto";
import { CryptoConstants } from "@/composables/CryptoConstants.js";
import { useElectionPrivateKeyStore } from "@/stores/ElectionPrivateKeyStore.js";

const isSaving = ref(false);
const keyStore = useElectionPrivateKeyStore();
const { t } = useI18n();
const { apiFetch } = useApi();
const notifications = useNotifications();

const isEditMode = computed(() => !!route.params.id);
const router = useRouter();
const route = useRoute();
const backendErrors = ref([]);
const globalErrorMessage = ref("");
const publicKey = ref("");

const title = ref("");
const description = ref("");
const customMail = ref("");
const debouncedCustomMail = ref("");
let debounceTimer = null;
const startAt = ref(null);
const endAt = ref(null);
const minDate = ref(new Date());

const voters = ref([]);
const newEmail = ref("");
const transfers = ref([]);
const transferFrom = ref("");
const transferTo = ref("");
const EMPTY_BALLOT_OPTION_TEXT = "ABSTAIN";

const getEditableOptions = (question) => {
  const options = question.options || [];
  const lastOption = options[options.length - 1];

  if (question.type === "SINGLE_CHOICE" && lastOption?.text === EMPTY_BALLOT_OPTION_TEXT) {
    return options.slice(0, -1);
  }

  return options;
};

onMounted(async () => {
  const id = route.params.id;

  if (id && id !== "undefined" && !isNaN(Number(id))) {
    try {
      const data = await apiFetch(`/api/elections/${id}`);
      if (data) {
        title.value = data.title || "";
        description.value = data.description || "";
        startAt.value = data.startAt ? new Date(data.startAt) : null;
        endAt.value = data.endAt ? new Date(data.endAt) : null;

        if (data.questions && Array.isArray(data.questions)) {
          questions.value = data.questions.map((q) => ({
            ...q,
            minChoices: Number(q.minChoices),
            maxChoices: Number(q.maxChoices),
            options: getEditableOptions(q),
          }));
        } else {
          questions.value = [];
        }

        customMail.value = data.customMail || "";
        publicKey.value = data.publicKey || "";
        voters.value = data.voters ? data.voters.map((v) => v.email) : [];
        transfers.value = Array.isArray(data.transfers) ? data.transfers.map(({ from, to }) => ({ from, to })) : [];
      }
    } catch (error) {
      console.error("Error while loading election:", error);
      notifications.apiError(error, t("createElection.errors.network"));
    }
  }
});

const validateDates = () => {
  const now = new Date();
  now.setSeconds(0, 0);

  const bufferTime = new Date(now.getTime() + 2 * 60 * 1000);
  bufferTime.setSeconds(0, 0);

  if (startAt.value && new Date(startAt.value) < now) {
    startAt.value = bufferTime;
  }

  if (endAt.value && startAt.value) {
    const startDateObj = new Date(startAt.value);
    startDateObj.setSeconds(0, 0);
    const endDateObj = new Date(endAt.value);
    endDateObj.setSeconds(0, 0);

    if (endDateObj <= startDateObj) {
      const suggestedEnd = new Date(startDateObj.getTime() + 60 * 60 * 1000);
      suggestedEnd.setSeconds(0, 0)
      endAt.value = suggestedEnd;
    }
  }
};

const questionTypes = computed(() => [
  { name: t("common.questionTypes.singleChoice"), value: "SINGLE_CHOICE" },
  { name: t("common.questionTypes.multipleChoice"), value: "MULTIPLE_CHOICE" },
]);

const questions = ref([
  {
    text: "",
    type: "SINGLE_CHOICE",
    minChoices: 1,
    maxChoices: 1,
    options: [{ text: "" }, { text: "" }],
  },
]);

const addQuestion = () => {
  questions.value.push({
    text: "",
    type: "SINGLE_CHOICE",
    minChoices: 1,
    maxChoices: 1,
    options: [{ text: "" }, { text: "" }],
  });
};

const removeQuestion = (qIndex) => {
  if (questions.value.length > 1) {
    questions.value.splice(qIndex, 1);
  }
};

const addOption = (qIndex) => {
  questions.value[qIndex].options.push({ text: "" });
};

const removeOption = (qIndex, oIndex) => {
  const question = questions.value[qIndex];
  if (question.options.length > 1) {
    question.options.splice(oIndex, 1);

    if (question.maxChoices > question.options.length) {
      question.maxChoices = question.options.length;
    }
    if (question.minChoices > question.options.length) {
      question.minChoices = question.options.length;
    }
  }
};

const handleTypeChange = (qIndex) => {
  const question = questions.value[qIndex];

  if (question.type === "SINGLE_CHOICE") {
    question.minChoices = 1;
    question.maxChoices = 1;
  } else {
    question.minChoices = 1;
    question.maxChoices = question.options.length;
  }
};

const addEmail = () => {
  const email = newEmail.value.trim().toLowerCase();

  if (!email) return;
  const emailRegex = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

  if (!emailRegex.test(email)) {
    notifications.warn(t("createElection.errors.invalidEmail"));
    return;
  }
  if (voters.value.includes(email)) {
    notifications.warn(t("createElection.errors.duplicateEmail"));
    return;
  }

  voters.value.push(email);
  newEmail.value = "";
};

const removeEmail = (index) => {
  const [removedEmail] = voters.value.splice(index, 1);
  transfers.value = transfers.value.filter((transfer) => transfer.from !== removedEmail && transfer.to !== removedEmail);

  if (transferFrom.value === removedEmail) transferFrom.value = "";
  if (transferTo.value === removedEmail) transferTo.value = "";
};

const transferSourceOptions = computed(() => voters.value.filter((email) => !transfers.value.some((transfer) => transfer.from === email || transfer.to === email)));

const transferTargetOptions = computed(() => voters.value.filter((email) => email !== transferFrom.value && !transfers.value.some((transfer) => transfer.from === email)));

const addTransfer = () => {
  const fromEmail = transferFrom.value;
  const toEmail = transferTo.value;

  if (!fromEmail || !toEmail) return;

  const emailRegex = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

  if (!emailRegex.test(fromEmail) || !emailRegex.test(toEmail)) {
    notifications.warn(t("createElection.errors.invalidEmail"));
    return;
  }

  if (fromEmail === toEmail) {
    notifications.warn(t("createElection.errors.invalidTransfer"));
    return;
  }

  if (!voters.value.includes(fromEmail) || !voters.value.includes(toEmail)) {
    notifications.warn(t("createElection.errors.emailIsNotInTheVoterList"));
    return;
  }

  const hasConflict = transfers.value.some((transfer) => transfer.from === fromEmail || transfer.to === fromEmail || transfer.from === toEmail);

  if (hasConflict) {
    notifications.warn(t("createElection.errors.duplicateTransfer"));
    return;
  }

  transfers.value.push({ from: fromEmail, to: toEmail });
  transferFrom.value = "";
  transferTo.value = "";
};

const removeTransfer = (itemToRemove) => {
  const index = transfers.value.indexOf(itemToRemove);
  if (index !== -1) {
    transfers.value.splice(index, 1);
  }
};

const handleCsvUpload = (event) => {
  const file = event.target.files[0];
  if (!file) return;

  const reader = new FileReader();
  reader.onload = (e) => {
    const text = e.target.result;

    const emails = text
      .split(/[,;\n\r]+/)
      .map((email) => email.trim().toLowerCase())
      .filter((email) => email.includes("@") && !voters.value.includes(email));

    voters.value.push(...emails);
  };
  reader.readAsText(file);
  event.target.value = null;
};

const home = () => {
  router.push("/home");
};

const createKeyPair = () => {
  let r = CryptoUtils.getSecureRandomBigInt(CryptoConstants.Q);
  let h = CryptoUtils.Exp(CryptoConstants.G, r, CryptoConstants.P);
  return {
    privateKey: r,
    publicKey: h,
  };
};
const isDuplicateOption = (question, oIndex) => {
  const text = question.options[oIndex].text.trim().toLowerCase();
  if (!text) return false;

  const firstIndex = question.options.findIndex(o => o.text.trim().toLowerCase() === text);
  const lastIndex = question.options.findLastIndex(o => o.text.trim().toLowerCase() === text);

  // The logic is: If the first occurrence isn't the last occurrence, it's a duplicate
  return firstIndex !== lastIndex;
};

// Helper to check if a question has any duplicates at all
const hasDuplicateOptions = (question) => {
  return question.options.some((_, idx) => isDuplicateOption(question, idx));
};

const saveElection = async () => {
  if (isSaving.value) {
    return;
  }

  const questionWithoutOption = questions.value.findIndex((question) => !question.options.some((option) => option.text.trim() !== ""));
  if (questionWithoutOption !== -1) {
    notifications.warn(t("createElection.errors.missingOption", { index: questionWithoutOption + 1 }));
    return;
  }


  let privateKey = null;

  try {
    if (!isEditMode.value) {
      const keyPair = createKeyPair();
      publicKey.value = keyPair.publicKey;
      privateKey = keyPair.privateKey;

      keyStore.setPrivateKey(privateKey);
    }

    globalErrorMessage.value = "";
    backendErrors.value = [];
    const method = isEditMode.value ? "PUT" : "POST";
    const url = isEditMode.value ? `/api/elections/${route.params.id}` : "/api/elections";
    const cleanTransfer = transfers.value.filter((t) => t.from !== "" && t.to !== "");
    const payload = {
      title: title.value,
      description: description.value,
      startAt: startAt.value,
      endAt: endAt.value,
      questions: questions.value.map((q) => ({
        text: q.text,
        type: q.type,
        minChoices: Number(q.minChoices),
        maxChoices: Number(q.maxChoices),
        options: [
          ...q.options
              .filter((opt) => opt.text.trim() !== "")
              .map((opt) => ({ text: opt.text })),
          ...[{ text: EMPTY_BALLOT_OPTION_TEXT }]
        ],
      })),
      voters: voters.value.map((address) => ({
        email: address,
      })),
      customMail: customMail.value,
      publicKey: publicKey.value?.toString(),
      transfers: cleanTransfer,
    };

    const result = await apiFetch(url, {
      method: method,
      body: JSON.stringify(payload),
    });

    if (!isEditMode.value) {
      notifications.success(t("createElection.messages.created"));

      if (result && result.electionId) {
        router.push(`/key-display?electionId=${result.electionId}`);
      } else {
        console.error("electionId konnte nicht ausgelesen werden, obwohl result existiert:", result);
      }
    } else {
      notifications.success(t("createElection.messages.updated"));
      const electionId = (result && result.electionId) || route.params.id;
      router.push(`/review/${electionId}`);
    }
  } catch (error) {
    console.error("Error of button:", error);
    if (error.backendErrors && error.backendErrors.length > 0) {
      globalErrorMessage.value = error.message;
      backendErrors.value = error.backendErrors;
      notifications.error(error.message || t("createElection.errors.failed"));
    } else if (error.status) {
      globalErrorMessage.value = t("createElection.errors.server", { status: error.status });
      notifications.error(globalErrorMessage.value);
    } else {
      globalErrorMessage.value = t("createElection.errors.offline");
      notifications.error(t("createElection.errors.network"));
    }
  } finally {
    isSaving.value = false;
  }
};
const formatErrorMessage = (errorStr) => {
  if (!errorStr) return "";

  const lowerError = errorStr.toLowerCase();

  if (lowerError.includes("questions[")) {
    const match = lowerError.match(/questions\[(\d+)\]/);
    const questionNumber = match ? parseInt(match[1]) + 1 : "";

    if (lowerError.includes(".text")) {
      return `Question ${questionNumber}: Question text cannot be empty.`;
    }
    if (lowerError.includes(".options")) {
      return `Question ${questionNumber}: Answer options must be provided.`;
    }
    return `Error with question ${questionNumber}.`;
  }

  return errorStr;
};

watch(customMail, (newValue) => {
  if (debounceTimer) clearTimeout(debounceTimer);
  debounceTimer = setTimeout(() => {
    debouncedCustomMail.value = newValue;
  }, 650);
});

onUnmounted(() => {
  if (debounceTimer) clearTimeout(debounceTimer);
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
.email-pill {
  flex: 0 1 170px;
  min-width: 0;
  background: var(--p-surface-0);
  border: 1px solid var(--p-surface-300);
  border-radius: 6px;
  padding: 0.5rem 0.45rem;
  display: flex;
  align-items: center;
  white-space: nowrap;
  overflow-x: auto;
  font-family: inherit;
  font-size: 1rem;
}

.email-row {
  display: flex;
  flex-direction: row;
  flex-wrap: nowrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 0.4em;
  width: 100%;
}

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
  align-items: start;
}

.grid-3-cols {
  grid-template-columns: 2fr 1fr 1fr !important;
  gap: 1.5rem;
  align-items: flex-end;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 0;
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

.flex-1 {
  flex: 1;
  min-width: 0;
}

.question-grid {
  margin-bottom: 1.5rem;
}

.question-container {
  background-color: var(--p-surface-0);
  border: 1px solid var(--p-surface-300);
  padding: 20px;
  margin-bottom: 20px;
  border-radius: 4px;
}

.button-container {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 1rem;
  width: 100%;
  margin-top: 2rem;
  flex-wrap: wrap;
}

.options-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin: 1.5rem 0 1rem;
}

.form-divider {
  grid-column: 1 / -1;
  border: 0;
  border-top: 1px solid #ccc;
  margin-top: 2rem;
  width: 100%;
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
  margin-bottom: 5px;
}

.actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 2rem;
  justify-content: stretch;
  width: 5%;
}

.actions :deep(button) {
  min-width: 11rem;
}

/* Button styles */
.btn-primary {
  background: #1c8bb0;
  color: white;
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  width: auto;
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

.btn-inline {
  width: auto !important;
  min-width: fit-content;
  padding: 0.5rem 1.5rem;
  white-space: nowrap;
}

.add-option-btn {
  width: auto !important;
  padding: 8px 20px;
  align-self: flex-start;
}

.btn-danger {
  background-color: white;
  color: #e32733;
  padding: 5px 10px;
  border: 1px solid #e32733;
  border-radius: 4px;
  cursor: pointer;
}

.btn-outline {
  background: white;
  color: black;
  padding: 10px 20px;
  border: 1px solid #ccc;
  border-radius: 4px;
  cursor: pointer;
}

.btn-small {
  padding: 5px;
  font-size: 0.9em;
}

/* Email list styles */
.email-list {
  display: flex;
  flex-direction: column;
  gap: 5px;
  margin-top: 0;
}

.email-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #f9f9f9;
  width: 100%;
  white-space: nowrap;
  gap: 10px;
}

.email-item span {
  flex: 1;
  white-space: nowrap;
  overflow-x: auto;
  min-width: 0;
}

.spacer {
  flex: 1;
}

.btn-remove {
  background: none;
  border: none;
  color: #e32733;
  font-size: 1.9em;
  cursor: pointer;
  margin-top: -0.3em;
}

/* Input styles */
.question-input {
  width: 100%;
  padding: 8px;
  margin-top: 5px;
  border: 1px solid var(--p-surface-300);
  border-radius: 4px;
}

.hidden-input {
  display: none;
}

.small-number-input {
  width: 80px;
  padding: 13px;
  border: 1px solid var(--p-surface-300);
  border-radius: 6px;
  text-align: center;
}

.input-group {
  display: flex;
  gap: 0.75rem;
  align-items: center;
  width: 100%;
  min-height: 2.5rem;
}
.error-panel {
  background: #fff4f4;
  border: 1px solid #f2b8b8;
  border-left: 4px solid #e32733;
  border-radius: 6px;
  color: #7f1d1d;
  margin-bottom: 20px;
  padding: 1rem;
}

.error-panel h5 {
  font-size: 1rem;
  margin: 0 0 0.5rem;
}

.error-panel ul {
  margin: 0.5rem 0 0;
  padding-left: 1.25rem;
}

.helper-text {
  font-size: 0.8rem;
  color: #666;
}

.scrollable-list {
  height: 300px;
  overflow-y: auto;
  border: 1px solid #ddd;
  padding: 8px;
  border-radius: 4px;
}

.empty-state {
  color: #999;
  font-style: italic;
}

.privacy-fineprint {
  margin-top: 1em;
}

.option-input {
  flex: 1;
  padding: 5px;
  border: 1px solid var(--p-surface-300);
  border-radius: 4px;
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
}
</style>
