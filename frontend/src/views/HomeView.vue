<template>
  <div class="home-page">
    <div class="home-shell">
      <header class="home-header">
        <div class="header-copy">
          <p class="eyebrow">{{ t("common.brand") }}</p>
          <h1 id="home-heading">{{ t("home.title") }}</h1>
          <p class="subtitle">{{ t("home.subtitle") }}</p>
        </div>

        <div class="header-actions">
          <router-link id="home-create-election-link" to="/createEdit" class="btn-primary link-button">{{ t("home.createElection") }}</router-link>

          <div class="user-menu" ref="userMenuRef">
            <Button class="user-avatar-button" type="button" icon="pi pi-user" text :aria-label="t('home.userMenu.ariaLabel')" @click="toggleUserMenu" />

            <div v-if="isUserMenuOpen" class="user-menu-panel">
              <Button class="user-menu-action" type="button" text :label="t('home.userMenu.settings')" @click="goToSettings" />
              <Button class="user-menu-action user-menu-action-danger" type="button" text severity="danger" :label="t('common.actions.logout')" @click="handleLogout" />
            </div>
          </div>
        </div>
      </header>

      <section class="search-card">
        <div class="field">
          <label for="election-search">{{ t("home.searchLabel") }}</label>
          <InputText id="election-search" v-model="searchTerm" type="search" :placeholder="t('home.searchPlaceholder')" />
        </div>
      </section>

      <div v-if="loading" class="state-box empty-state">
        <p>{{ t("electionList.loading") }}</p>
      </div>

      <div v-else-if="loadingError" class="state-box empty-state">
        <p>{{ t("createElection.errors.network") }}</p>
      </div>

      <section v-else-if="filteredElections.length > 0" class="election-list">
        <article v-for="election in filteredElections" :key="election.id ?? election.title" class="election-card">
          <div class="election-copy">
            <div class="election-title-row">
              <h2>
                <router-link :to="`/review/${election.id}`" class="title-link">
                  {{ election.title ?? election.name }}
                </router-link>
              </h2>
              <span class="status-pill" :class="statusClass(election.status)">{{ statusLabel(election.status) }}</span>
            </div>
            <p class="election-description">{{ election.description || t("home.noDescription") }}</p>
          </div>

          <div class="card-actions">
            <router-link :to="`/review/${election.id}`" class="details-link">{{ t("home.viewDetails") }}</router-link>
            <router-link v-if="canViewResults(election.status)" :to="`/results/${election.id}`" class="results-link">
              {{ t("home.viewResults") }}
            </router-link>
          </div>
        </article>
      </section>

      <div v-else class="state-box empty-state">
        <p v-if="searchTerm">{{ t("home.empty.noSearchResults") }}</p>
        <p v-else>{{ t("home.empty.noElections") }}</p>
        <router-link id="home-create-election-link-empty" to="/createEdit" class="btn-primary link-button">{{ t("home.createElection") }}</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { useI18n } from "vue-i18n";
import Button from "primevue/button";
import { useAuthStore } from "@/stores/AuthStore";
import { useApi } from "@/composables/useApi";

const { t } = useI18n();

const { apiFetch } = useApi();

const router = useRouter();
const authStore = useAuthStore();
const isUserMenuOpen = ref(false);
const userMenuRef = ref(null);

const elections = ref([]);
const loading = ref(true);
const loadingError = ref(false);
const searchTerm = ref("");

const normalizedSearch = computed(() => searchTerm.value.trim().toLowerCase());

const filteredElections = computed(() => {
  const query = normalizedSearch.value;

  if (!query) {
    return elections.value;
  }

  return elections.value.filter((election) => {
    const title = (election.title ?? election.name ?? "").toLowerCase();
    const description = (election.description ?? "").toLowerCase();
    const status = (election.status ?? "").toLowerCase();

    return title.includes(query) || description.includes(query) || status.includes(query);
  });
});

const statusLabel = (status) => {
  switch (String(status ?? "").toUpperCase()) {
    case "ACTIVE":
      return t("common.states.active");
    case "CLOSED":
      return t("common.states.closed");
    case "SCHEDULED":
      return t("common.states.scheduled");
    default:
      return t("common.states.unknown");
  }
};

const statusClass = (status) => {
  const normalizedStatus = (status ?? "").toLowerCase();

  if (normalizedStatus.includes("live") || normalizedStatus.includes("active")) {
    return "status-live";
  }

  if (normalizedStatus.includes("draft") || normalizedStatus.includes("scheduled")) {
    return "status-draft";
  }

  if (normalizedStatus.includes("closed") || normalizedStatus.includes("finished") || normalizedStatus.includes("ended")) {
    return "status-closed";
  }

  return "status-unknown";
};

const canViewResults = (status) => {
  return String(status ?? "").toUpperCase() === "CLOSED";
};

const closeUserMenu = () => {
  isUserMenuOpen.value = false;
};

const toggleUserMenu = () => {
  isUserMenuOpen.value = !isUserMenuOpen.value;
};

const goToSettings = async () => {
  closeUserMenu();
  await router.push({ name: "settings" });
};

const handleLogout = async () => {
  closeUserMenu();
  authStore.logout();
  await router.replace({ name: "login" });
};

const handleDocumentClick = (event) => {
  if (!isUserMenuOpen.value) {
    return;
  }

  if (userMenuRef.value && !userMenuRef.value.contains(event.target)) {
    closeUserMenu();
  }
};

const handleEscapeKey = (event) => {
  if (event.key === "Escape") {
    closeUserMenu();
  }
};

onMounted(async () => {
  document.addEventListener("click", handleDocumentClick);
  document.addEventListener("keydown", handleEscapeKey);

  try {
    const data = await apiFetch(`/api/elections`);
    elections.value = Array.isArray(data) ? data.sort((a, b) => b.id - a.id) : [];
  } catch (error) {
    console.error("Error while loading elections:", error);
    loadingError.value = true;
  } finally {
    loading.value = false;
  }
});

onBeforeUnmount(() => {
  document.removeEventListener("click", handleDocumentClick);
  document.removeEventListener("keydown", handleEscapeKey);
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.home-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px 48px;
  position: relative;
  color: #0d2d3a;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
}

.home-shell {
  width: min(1100px, 100%);
  display: grid;
  gap: 22px;
  position: relative;
  z-index: 1;
  animation: shell-in 0.45s ease;
}

.home-header {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: flex-start;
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
  font-size: 2.4rem;
  margin-bottom: 8px;
  color: #0d2d3a;
  font-weight: 700;
}

.subtitle {
  color: #4f6671;
  max-width: 56ch;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
  position: relative;
}

.user-menu {
  position: relative;
}

.user-avatar-button {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid #c5d6de;
  background: linear-gradient(180deg, #ffffff, #edf6fa);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #0f5e79;
  box-shadow: 0 10px 22px rgba(15, 32, 44, 0.08);
  cursor: pointer;
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.user-avatar-button:hover {
  transform: translateY(-1px);
  border-color: #0f5e79;
  box-shadow: 0 14px 28px rgba(15, 32, 44, 0.12);
}

.user-avatar-button:focus-visible {
  outline: none;
  box-shadow:
    0 0 0 3px rgba(15, 94, 121, 0.18),
    0 14px 28px rgba(15, 32, 44, 0.12);
}

.user-avatar-icon {
  width: 22px;
  height: 22px;
  fill: currentColor;
}

.user-menu-panel {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  min-width: 170px;
  padding: 10px;
  border-radius: 14px;
  border: 1px solid #dfe7ec;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 36px rgba(15, 32, 44, 0.14);
  display: grid;
  gap: 8px;
  z-index: 10;
}

.user-menu-action {
  width: 100%;
  border: 1px solid #d4dde3;
  background: #f7fafc;
  color: #0d2d3a;
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 0.92rem;
  font-weight: 600;
  text-align: left;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background-color 0.2s ease,
    color 0.2s ease;
}

.user-menu-action:hover {
  border-color: #0f5e79;
  background: #edf7fb;
}

.user-menu-action-danger {
  color: #a61f1f;
}

.user-menu-action-danger:hover {
  border-color: #c84b4b;
  background: #fff1f1;
}

.search-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 18px;
  align-items: end;
  padding: 18px 20px;
  border-radius: 18px;
  background: #ffffff;
  border: 1px solid #e2e9ee;
  box-shadow: 0 16px 30px rgba(15, 32, 44, 0.08);
}

.field {
  display: grid;
  gap: 6px;
}

.field label {
  font-size: 0.9rem;
  font-weight: 600;
  color: #0d2d3a;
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
  background: #f7fafc;
  color: #0d2d3a;
}

.field :deep(.p-inputtext:enabled:focus) {
  border-color: #0f5e79;
  box-shadow: 0 0 0 3px rgba(15, 94, 121, 0.15);
  background: #ffffff;
}

.result-meta {
  font-size: 0.92rem;
  color: #5c737f;
  text-align: right;
  white-space: nowrap;
}

.state-box {
  border: 1px solid #e2e9ee;
  border-radius: 16px;
  background: #ffffff;
  padding: 20px;
  color: #0d2d3a;
  box-shadow: 0 14px 26px rgba(15, 32, 44, 0.06);
}

.empty-state {
  display: grid;
  gap: 14px;
  justify-items: start;
}

.election-list {
  display: grid;
  gap: 16px;
}

.election-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 20px;
  align-items: center;
  padding: 18px 22px;
  border: 1px solid #e2e9ee;
  border-radius: 16px;
  background: #ffffff;
  box-shadow: 0 14px 26px rgba(15, 32, 44, 0.06);
  animation: card-in 0.45s ease;
}

.election-card:nth-child(2) {
  animation-delay: 0.05s;
}

.election-card:nth-child(3) {
  animation-delay: 0.1s;
}

.election-card:nth-child(4) {
  animation-delay: 0.15s;
}

.election-copy {
  min-width: 0;
}

.election-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.election-title-row h2 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 1.15rem;
  color: #0d2d3a;
  font-weight: 600;
}

.title-link {
  color: inherit;
  text-decoration: none;
  transition: color 0.2s ease;
}

.title-link:hover {
  color: #0f5e79;
}

.election-description {
  color: #5c737f;
}

.card-actions {
  display: grid;
  gap: 10px;
  justify-items: end;
  align-content: center;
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
}

.status-live {
  background: #dff4e7;
  color: #1d6d3e;
}

.status-draft {
  background: #e6f0ff;
  color: #1c4f8f;
}

.status-closed {
  background: #f1f1f1;
  color: #5a6b74;
}

.status-unknown {
  background: #fff2d9;
  color: #8a5200;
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

.btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 16px 26px rgba(15, 94, 121, 0.26);
}

.link-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
}

.details-link {
  color: #0f5e79;
  font-weight: 600;
  text-decoration: none;
  padding-bottom: 2px;
  border-bottom: 2px solid transparent;
  transition:
    border-color 0.2s ease,
    color 0.2s ease;
}

.details-link:hover {
  color: #0c4b60;
  border-color: #0c4b60;
}

.results-link {
  color: #1f61b9;
  font-weight: 600;
  text-decoration: none;
  padding-bottom: 2px;
  border-bottom: 2px solid transparent;
  transition:
    border-color 0.2s ease,
    color 0.2s ease;
}

.results-link:hover {
  color: #1a4f92;
  border-color: #1a4f92;
}

@keyframes shell-in {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 820px) {
  .home-header {
    flex-direction: column;
  }

  .header-actions {
    justify-content: flex-start;
  }

  .search-card {
    grid-template-columns: 1fr;
  }

  .result-meta {
    text-align: left;
  }

  .election-card {
    grid-template-columns: 1fr;
  }

  .card-actions {
    justify-items: start;
  }
}
</style>
