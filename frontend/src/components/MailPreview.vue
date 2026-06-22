<template>
  <section class="mail-preview" aria-live="polite">
    <div class="mail-preview-header">
      <h3>{{ title }}</h3>
      <span v-if="loading" class="mail-preview-status">{{ loadingLabel }}</span>
    </div>

    <div v-if="errorMessage" class="mail-preview-error" role="alert">
      {{ errorMessage }}
    </div>
    <pre v-else class="mail-preview-body">{{ previewText }}</pre>
  </section>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from "vue";
import { useI18n } from "vue-i18n";
import { useApi } from "@/composables/useApi";

const props = defineProps({
  customMail: {
    type: String,
    default: "",
  },
  title: {
    type: String,
    required: true,
  },
  loadingLabel: {
    type: String,
    default: "Loading...",
  },
  errorLabel: {
    type: String,
    default: "Email preview could not be loaded.",
  },
});

const { apiFetch } = useApi();
const { locale } = useI18n();

const previewText = ref("");
const loading = ref(false);
const errorMessage = ref("");

let timeoutId = null;
let requestId = 0;

const buildPreviewUrl = () => {
  if (!props.customMail) {
    return "/api/elections/mail-preview";
  }

  return `/api/elections/mail-preview?customMail=${encodeURIComponent(props.customMail)}`;
};

const loadPreview = async () => {
  const currentRequestId = ++requestId;
  loading.value = true;
  errorMessage.value = "";

  try {
    const response = await apiFetch(buildPreviewUrl());
    if (currentRequestId !== requestId) {
      return;
    }

    previewText.value = response?.text || "";
  } catch (error) {
    if (currentRequestId !== requestId) {
      return;
    }

    previewText.value = "";
    errorMessage.value = error instanceof Error && error.message ? error.message : props.errorLabel;
  } finally {
    if (currentRequestId === requestId) {
      loading.value = false;
    }
  }
};

const scheduleLoadPreview = () => {
  requestId += 1;

  if (timeoutId) {
    clearTimeout(timeoutId);
  }

  timeoutId = setTimeout(loadPreview, 300);
};

watch(() => props.customMail, scheduleLoadPreview, { immediate: true });
watch(locale, scheduleLoadPreview);

onBeforeUnmount(() => {
  if (timeoutId) {
    clearTimeout(timeoutId);
  }
  requestId += 1;
});
</script>

<style scoped>
.mail-preview {
  background: var(--p-surface-0);
  border: 1px solid var(--p-surface-300);
  border-radius: 4px;
  padding: 1rem;
  margin-top: 0.75rem;
}

.mail-preview-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.75rem;
}

.mail-preview-header h3 {
  margin: 0;
}

.mail-preview-status {
  color: var(--p-text-secondary-color);
  font-size: 0.9rem;
}

.mail-preview-body {
  background: #f8fafc;
  border: 1px solid var(--p-surface-200);
  border-radius: 4px;
  color: #0d2d3a;
  font: inherit;
  line-height: 1.5;
  margin: 0;
  max-height: 360px;
  overflow: auto;
  overflow-wrap: anywhere;
  padding: 1rem;
  white-space: pre-wrap;
}

.mail-preview-error {
  background: #fff4f4;
  border: 1px solid #f2b8b8;
  border-left: 4px solid #e32733;
  border-radius: 4px;
  color: #7f1d1d;
  padding: 0.75rem 1rem;
}
</style>
