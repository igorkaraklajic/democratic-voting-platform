<template>
  <div class="key-page">
    <div class="key-card">
      <h1>{{ t("keyDisplay.title") }}</h1>
      <p class="intro-text">{{ t("keyDisplay.subtitle") }}</p>

      <div v-if="displaySecretKey" class="key-container">
        <label class="key-label" for="secret-key">{{ t("keyDisplay.secretKeyLabel") }}</label>
        <code id="secret-key" class="secret-key">{{ displaySecretKey }}</code>

        <div class="key-actions">
          <Button type="button" @click="copyKey" class="btn-secondary" icon="pi pi-copy" :label="t('keyDisplay.copyButton')" />
          <Button type="button" @click="downloadKey" class="btn-secondary" icon="pi pi-download" :label="t('keyDisplay.downloadButton')" />
        </div>
      </div>

      <div v-else class="missing-key-panel" role="alert">
        {{ t("keyDisplay.missingKey") }}
      </div>

      <div class="acknowledgement">
        <Checkbox
            inputId="key-acknowledgement"
            v-model="hasAcknowledgedKey"
            :binary="true"
            :disabled="!displaySecretKey"
        />
        <label for="key-acknowledgement">
          {{ t("keyDisplay.acknowledgement") }}
        </label>
      </div>

      <Button type="button" class="btn-primary" :disabled="!canContinue" :label="t('keyDisplay.continueToReview')" @click="continueToReview" />
    </div>
  </div>
</template>


<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";
import { useI18n } from "vue-i18n";
import { useRoute, useRouter } from "vue-router";
import Checkbox from "primevue/checkbox";
import { useApi } from "@/composables/useApi";
import { useNotifications } from "@/composables/useNotifications";
import { useElectionPrivateKeyStore } from "@/stores/ElectionPrivateKeyStore";

const keyStore = useElectionPrivateKeyStore();
const { t } = useI18n();
const { apiFetch } = useApi();
const route = useRoute();
const router = useRouter();
const notifications = useNotifications();

const hasAcknowledgedKey = ref(false);
const electionTitle = ref("");

const displaySecretKey = computed(() => {
  if (keyStore.privateKey === null || keyStore.privateKey === undefined) {
    return "";
  }

  return keyStore.privateKey.toString();
});

const electionId = computed(() => {
  const queryValue = route.query.electionId;
  return Array.isArray(queryValue) ? queryValue[0] : queryValue;
});

const canContinue = computed(() => Boolean(displaySecretKey.value && hasAcknowledgedKey.value && electionId.value));

const slugifyTitle = (title) => {
  return title
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_+|_+$/g, "");
};

const createDownloadFileName = () => {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");

  const titleSlug = slugifyTitle(electionTitle.value);
  const prefix = titleSlug ? `${titleSlug}_key` : "election_key";

  return `${prefix}_${year}${month}${day}.txt`;
};

const copyKey = async () => {
  if (!displaySecretKey.value) {
    return;
  }

  try {
    await navigator.clipboard.writeText(displaySecretKey.value);
    notifications.success(t("keyDisplay.copySuccess"));
  } catch (error) {
    console.error("Could not copy key:", error);
    notifications.error(t("keyDisplay.copyError"));
  }
};

const downloadKey = () => {
  if (!displaySecretKey.value) {
    return;
  }

  try {
    const blob = new Blob([`${displaySecretKey.value}\n`], { type: "text/plain;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");

    link.href = url;
    link.download = createDownloadFileName();
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    notifications.success(t("keyDisplay.downloadSuccess"));
  } catch (error) {
    console.error("Could not download key:", error);
    notifications.error(t("keyDisplay.downloadError"));
  }
};

const continueToReview = () => {
  if (!canContinue.value) {
    notifications.warn(t("keyDisplay.confirmBeforeContinue"));
    return;
  }

  router.push({ name: "review", params: { id: electionId.value } });
};

onMounted(async () => {
  if (!electionId.value) {
    return;
  }

  try {
    const data = await apiFetch(`/api/elections/${electionId.value}`);
    electionTitle.value = data?.title ?? "";
  } catch (error) {
    console.error("Could not load election title:", error);
  }
});

onUnmounted(() => {
  keyStore.clearPrivateKey();
});

</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.key-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px;
  background: #f3f6f9;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
  color: #0d2d3a;
}

.key-card {
  width: min(560px, 100%);
  background: #ffffff;
  border: 1px solid #e2e9ee;
  border-radius: 8px;
  padding: 32px;
  text-align: center;
  box-shadow: 0 18px 36px rgba(15, 32, 44, 0.12);
}

h1 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 2rem;
  margin: 0 0 10px;
  font-weight: 700;
}

.intro-text {
  color: #4f6671;
  margin: 0 0 22px;
  line-height: 1.5;
}

.key-container {
  text-align: left;
  margin-top: 20px;
}

.key-label {
  display: block;
  font-weight: 700;
  margin-bottom: 8px;
}

.secret-key {
  display: block;
  max-height: 180px;
  overflow: auto;
  padding: 14px;
  background: #f7fafc;
  border: 1px solid #d7e2e8;
  border-radius: 6px;
  color: #092733;
  word-break: break-all;
  overflow-wrap: anywhere;
  font-family: "SFMono-Regular", Consolas, "Liberation Mono", monospace;
  font-size: 0.95rem;
  line-height: 1.5;
  white-space: pre-wrap;
}

.key-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
}

.missing-key-panel {
  margin-top: 20px;
  padding: 14px;
  background: #fff4f4;
  border: 1px solid #f2b8b8;
  border-left: 4px solid #e32733;
  border-radius: 6px;
  color: #7f1d1d;
  text-align: left;
  line-height: 1.45;
}

.acknowledgement {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 12px;
  align-items: flex-start;
  margin: 22px 0;
  padding: 14px;
  background: #f7fafc;
  border: 1px solid #d7e2e8;
  border-radius: 6px;
  text-align: left;
}

.acknowledgement label {
  color: #284b59;
  line-height: 1.45;
  cursor: pointer;
}

.btn-primary,
.btn-secondary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: 600;
  text-decoration: none;
}

.btn-primary {
  min-height: 44px;
  padding: 12px 18px;
  background: #0f5e79;
  color: #ffffff;
}

.btn-secondary {
  min-height: 40px;
  padding: 10px 14px;
  background: #e8eff3;
  color: #0d2d3a;
}

.btn-primary:disabled,
.btn-secondary:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

@media (max-width: 560px) {
  .key-card {
    padding: 24px;
  }

  h1 {
    font-size: 1.7rem;
  }

  .btn-primary,
  .btn-secondary {
    width: 100%;
  }
}
</style>
