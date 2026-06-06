<template>
  <div class="key-page">
    <div class="key-card">
      <h1>{{ t("keyDisplay: please safe this key to be able to see results in the end") }}</h1>
      <div class="key-container" v-if="displaySecretKey">
        <code class="secret-key">{{ displaySecretKey }}</code>

        <button @click="copyKey" class="btn-icon" :title="t('copyKey') || 'Kopieren'">
            <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" fill="currentColor" class="bi bi-copy" viewBox="0 0 16 16">
            <path fill-rule="evenodd" d="M4 2a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zm2-1a1 1 0 0 0-1 1v8a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1V2a1 1 0 0 0-1-1zM2 5a1 1 0 0 0-1 1v8a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1v-1h1v1a2 2 0 0 1-2 2H2a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h1v1z"/>
            </svg>
        </button>
      </div>


      <router-link 
        :to="`/review/${route.query.electionId}`" 
        class="btn-primary link-button"
      >
        {{ t("continueToReview")}}
      </router-link>
    </div>
  </div>
</template>


<script setup>
import { computed } from "vue";
import { useI18n } from "vue-i18n";
import { useRoute } from "vue-router";
import { useNotifications } from "@/composables/useNotifications";
import { useElectionPrivateKeyStore } from '@/stores/ElectionPrivateKeyStore';
import { onUnmounted } from "vue";

const keyStore = useElectionPrivateKeyStore();
const { t } = useI18n();
const route = useRoute();
const notifications = useNotifications();

const displaySecretKey = computed(() => keyStore.privateKey || "");

const copyKey = async () => {
  if (!displaySecretKey.value) {
    return;
  }

  try {
    await navigator.clipboard.writeText(displaySecretKey.value);
    notifications.success("Key copied to clipboard.");
  } catch (error) {
    console.error("Could not copy key:", error);
    notifications.error("Key could not be copied.");
  }
};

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
  width: min(520px, 100%);
  background: #ffffff;
  border: 1px solid #e2e9ee;
  border-radius: 20px;
  padding: 32px;
  text-align: center;
  box-shadow: 0 18px 36px rgba(15, 32, 44, 0.12);
}

.eyebrow {
  font-size: 0.72rem;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: #0f5e79;
  margin-bottom: 10px;
  font-weight: 600;
}

.link-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
}

h1 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 2rem;
  margin-bottom: 10px;
  font-weight: 700;
}

p {
  color: #4f6671;
  margin-bottom: 18px;
}

.btn-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 12px 18px;
  background: #0f5e79;
  color: #ffffff;
  border-radius: 12px;
  text-decoration: none;
  font-weight: 600;
}

.secret-key {
  word-break: break-all;
  overflow-wrap: break-word;
  font-family: monospace;
  white-space: pre-wrap;
}
</style>
