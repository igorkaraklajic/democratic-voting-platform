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

          <Button type="button" class="delete-button" severity="danger" :disabled="deletingId === e.id" :label="deletingId === e.id ? 'Deleting...' : 'Delete'" @click="deleteElection(e)" />

          <Button
            type="button"
            class="results-button"
            severity="info"
            :disabled="fetchingResultsId === e.id"
            :label="fetchingResultsId === e.id ? 'Fetching...' : 'Get Results'"
            @click="openResultsModal(e)"
          />

          <div v-if="showModalForElection" class="modal-overlay">
            <div class="modal-content">
              <h3>Enter Secret Key for {{ showModalForElection.title }}</h3>
              <textarea v-model="inputFromUser" :placeholder="KEY_PLACEHOLDER" rows="6"></textarea>
              <div class="modal-actions">
                <Button @click="confirmResults" class="results-button" severity="info" label="Submit" />
                <Button @click="showModalForElection = null" class="delete-button" severity="danger" label="Cancel" />
              </div>
            </div>
          </div>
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
import { onMounted, ref } from "vue";
import { useI18n } from "vue-i18n";
import Button from "primevue/button";
import { useApi } from "@/composables/useApi";
import { useNotifications } from "@/composables/useNotifications";

const { t } = useI18n();
const { apiFetch } = useApi();
const notifications = useNotifications();

const elections = ref([]);
const loading = ref(true);
const deletingId = ref(null);
const fetchingResultsId = ref(null);
const showModalForElection = ref(null);
const inputFromUser = ref("");
const KEY_PLACEHOLDER = '{"id":"admin-trustee-1","x_coordinate":1,"polynomial_coefficients":["4..0"],"key_share":"4..0"}';

const openResultsModal = (election) => {
  showModalForElection.value = election;
  inputFromUser.value = "";
};

const confirmResults = async () => {
  const election = showModalForElection.value;
  fetchingResultsId.value = election.id;

  try {
    if (inputFromUser.value.length > 5000) {
      notifications.warn("Key is too long.");
      return;
    }
    const secretKeyObject = JSON.parse(inputFromUser.value);
    await getElectionResults(election, secretKeyObject);
    showModalForElection.value = null;
  } catch (error) {
    if (error instanceof SyntaxError) {
      notifications.error("Invalid JSON format, please check your key.");
    } else {
      console.error("Error while fetching results:", error);
      notifications.apiError(error, "Could not fetch election results.");
    }
  } finally {
    fetchingResultsId.value = null;
  }
};

onMounted(async () => {
  try {
    elections.value = await apiFetch("/api/elections");
  } catch (error) {
    console.error("Network error:", error);
    notifications.apiError(error, t("createElection.errors.network"));
  } finally {
    loading.value = false;
  }
});

const deleteElection = async (election) => {
  if (!window.confirm(`Delete election "${election.title}"?`)) {
    return;
  }

  deletingId.value = election.id;

  try {
    await apiFetch(`/api/elections/${election.id}`, {
      method: "DELETE",
    });

    elections.value = elections.value.filter((e) => e.id !== election.id);
  } catch (error) {
    console.error("Error while deleting election:", error);
    notifications.apiError(error, "Election could not be deleted.");
  } finally {
    deletingId.value = null;
  }
};

const getElectionResults = async (election, secretKeyObject) => {
  const decryptPayload = {
    adminId: 1,
    election_id: election.id,
    secretKey: JSON.stringify(secretKeyObject),
  };

  return await apiFetch(`/api/elections/results`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(decryptPayload),
  });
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

.results-button {
  background-color: #277ae3;
  color: white;
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  font-weight: bold;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.results-button:hover:not(:disabled) {
  background-color: #1f61b9;
}

.results-button:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  padding: 25px;
  border-radius: 8px;
  width: 90%;
  max-width: 500px;
}

textarea {
  width: 100%;
  margin: 10px 0;
  font-family: monospace;
  padding: 10px;
  border: 1px solid #ccc;
  border-radius: 4px;
}

.modal-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
}
</style>
