<template>
  <div class="home-page">
    <div class="home-shell">
      <header class="home-header">
        <div class="header-copy">
          <p class="eyebrow">VoteFlow</p>
          <h1>Election Overview</h1>
          <p class="subtitle">Search existing elections, review their current status, or create a new one.</p>
        </div>

        <div class="header-actions">
          <router-link to="/create" class="btn-primary link-button">Create Election</router-link>
        </div>
      </header>

      <section class="search-card">
        <div class="field">
          <label for="election-search">Search Elections</label>
          <InputText id="election-search" v-model="searchTerm" type="search" placeholder="Search by name, description or status" />
        </div>
      </section>

      <section v-if="filteredElections.length > 0" class="election-list">
        <article v-for="election in filteredElections" :key="election.id ?? election.title" class="election-card">
          <div class="election-copy">
            <div class="election-title-row">
              <h2>
                <router-link :to="`/review/${election.id}`" class="title-link">
                  {{ election.title ?? election.name }}
                </router-link>
              </h2>
              <span class="status-pill" :class="statusClass(election.status)">{{ election.status ?? "Unknown" }}</span>
            </div>
            <p class="election-description">{{ election.description || "No description provided." }}</p>
          </div>

          <div class="card-actions">
            <router-link :to="`/review/${election.id}`" class="details-link">View details</router-link>
          </div>
        </article>
      </section>

      <div v-else class="state-box empty-state">
        <p v-if="searchTerm">No elections match your search.</p>
        <p v-else>No elections have been created yet.</p>
        <router-link to="/create" class="btn-primary link-button">Create Election</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/AuthStore";

const router = useRouter();
const authStore = useAuthStore();
const elections = ref([
  {
    id: 1,
    title: "Student Council Election",
    description: "Choose the representatives for the upcoming semester.",
    status: "Active",
  },
  {
    id: 2,
    title: "Department Board Vote",
    description: "Internal vote for the new department board members.",
    status: "Draft",
  },
  {
    id: 3,
    title: "Campus Event Committee",
    description: "Election for the planning committee of the summer event.",
    status: "Closed",
  },
  {
    id: 4,
    title: "Budget Approval Round",
    description: "Approval poll for next year's student budget allocation.",
    status: "Active",
  },
]);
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

const statusClass = (status) => {
  const normalizedStatus = (status ?? "").toLowerCase();

  if (normalizedStatus.includes("live") || normalizedStatus.includes("active")) {
    return "status-live";
  }

  if (normalizedStatus.includes("draft")) {
    return "status-draft";
  }

  if (normalizedStatus.includes("closed") || normalizedStatus.includes("finished") || normalizedStatus.includes("ended")) {
    return "status-closed";
  }

  return "status-unknown";
};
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

.home-page::before,
.home-page::after {
  content: "";
  position: absolute;
  border-radius: 50%;
  opacity: 0.6;
  pointer-events: none;
}

.home-page::before {
  width: 360px;
  height: 360px;
  right: -120px;
  top: -140px;
  background: radial-gradient(circle at 30% 30%, #cdebf4, rgba(205, 235, 244, 0));
}

.home-page::after {
  width: 420px;
  height: 420px;
  left: -160px;
  bottom: -200px;
  background: radial-gradient(circle at 60% 40%, #e5f3ea, rgba(229, 243, 234, 0));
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
