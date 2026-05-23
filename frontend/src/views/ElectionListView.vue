<template>
  <div class="election-list-container">
    <h2>{{ t("electionList.title") }}</h2>

    <!-- Loading State -->
    <div v-if="loading">
      <p>{{ t("electionList.loading") }}</p>
    </div>

    <!-- List View -->
    <div v-else-if="elections.length > 0">
      <ul class="election-list">
        <li v-for="e in elections" :key="e.id" class="election-card">
          <div class="election-info">
            <h3>{{ e.title }}</h3>
            <p v-if="e.description">{{ e.description }}</p>
          </div>

          <!-- Link to the Review/Detail page you showed me -->
          <router-link :to="`/review/${e.id}`" class="details-button">
            {{ t("electionList.details") }}
          </router-link>

          <button
              type="button"
              class="delete-button"
              :disabled="deletingId === e.id"
              @click="deleteElection(e)"
          >
            {{ deletingId === e.id ? 'Deleting...' : 'Delete' }}
          </button>
        </li>
      </ul>
    </div>

    <!-- Empty State -->
    <div v-else>
      <p>{{ t("electionList.empty") }}</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { useApi } from "@/composables/useApi";

const { t } = useI18n();
const { apiFetch } = useApi();

const elections = ref([]);
const loading = ref(true);
const deletingId = ref(null);


onMounted(async () => {
  try {
    elections.value = await apiFetch("/api/elections");
  } catch (error) {
    console.error("Network error:", error);
  } finally {
    loading.value = false;
  }
});

const deleteElection = async (election) => {
  if (!window.confirm(`Delete election "${election.title}"?`)) {
    return
  }

  deletingId.value = election.id

  try {
    await apiFetch(`/api/elections/${election.id}`, {
      method: 'DELETE',
    });

    elections.value = elections.value.filter(e => e.id !== election.id);
  } catch (error) {
    console.error("Error while deleting election:", error);
    alert("Election could not be deleted.");
  } finally {
    deletingId.value = null;
  }
};
</script>

<style scoped>
.election-list {
  list-style: none;
  padding: 0;
}

.election-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border: 1px solid #ddd;
  padding: 1.5rem;
  margin-bottom: 1rem;
  border-radius: 8px;
  background-color: #f9f9f9;
}

.election-info h3 {
  margin: 0 0 0.5rem 0;
  color: #2c3e50;
}

.details-button {
  background-color: #42b983;
  color: white;
  padding: 8px 16px;
  text-decoration: none;
  border-radius: 4px;
  font-weight: bold;
}

.details-button:hover {
  background-color: #3aa876;
}

.delete-button {
  background-color: #e32733;
  color: white;
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  font-weight: bold;
  cursor: pointer;
}

.delete-button:hover:not(:disabled) {
  background-color: #b91f29;
}

.delete-button:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}
</style>