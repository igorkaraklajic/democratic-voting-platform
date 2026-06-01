<template>

  <div class="review-page app-page-layout" v-if="election">
    <div class="page-header">
      <h1>{{ t("review.title") }}</h1>
      <p>{{ t("review.subtitle") }}</p>
      <p>{{ t("review.previewNotice") }}</p>
    </div>

    <div class="form-section">

      <div class="container field-full form-grid">
        <div class="field">
          <p>{{ t("review.startAt") }}: </p>
          <p>{{ formatDateTime(election.startAt) }}</p>
        </div>

        <div class="field">
          <p>{{ t("review.endAt") }}: </p>
          <p>{{ formatDateTime(election.endAt) }}</p>
        </div>
      </div>

      <div class="form-grid">
        <div class ="field field-full">
          <h3>{{ election.title }}</h3>
        </div>

        <div class ="field field-full">
          <p>{{ election.description }}</p>
        </div>
      </div>
      <div class="field">
        <p>{{ election.status }}</p>
      </div>
    </div>


    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full container" v-for="(question, qIndex) in election.questions" :key="qIndex">
          <p><strong>{{ question.text }}</strong> <small>({{ question.type }})</small></p>

          <div class="options-container">
            <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-row">
              <input
                :type="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                :id="'opt-' + qIndex + '-' + oIndex"
                :name="'question-' + qIndex"
                :value="option.text"
                v-model="previewData[qIndex]"
                @change="handleSelection(question, qIndex)"
              />
              <label :for="'opt-' + qIndex + '-' + oIndex">
                {{ option.text }}
              </label>
            </div>
          </div>

          <div class="preview-info" v-if="question.type === 'MULTIPLE_CHOICE'">
            <small>{{ t("review.selected") }}: {{ previewData[qIndex]?.length || 0 }} / {{ t("review.max") }}: {{ question.maxChoices || '∞' }}</small>
          </div>
        </div>
      </div>

      <div class="form-section" v-if="election.customMail">
        <div class="form-grid">
          <div class="field field-full">
            <h3>Einladungstext (E-Mail)</h3>
            <!-- white-space: pre-wrap sorgt dafür, dass Zeilenumbrüche aus der Textarea erhalten bleiben -->
            <div class="container" style="white-space: pre-wrap; margin-top: 10px; background-color: var(--surface-variant, #f5f5f5); padding: 15px; border-radius: 4px;">
              {{ election.customMail }}
            </div>
          </div>
        </div>
      </div>
      <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <h3>Voters ({{ election.voters?.length || 0 }})</h3>
          
          <div class="container" style="margin-top: 10px;">
            <ul v-if="election.voters && election.voters.length > 0" style="list-style-type: none; padding: 0; margin: 0;">
              <li v-for="(voter, vIndex) in election.voters" :key="vIndex" 
                  style="padding: 8px 12px; border-bottom: 1px solid var(--border-color, #eee); display: flex; align-items: center;">
                <span class="voter-icon" style="margin-right: 10px;">✉️</span>
                <span>{{ voter.email }}</span>
              </li>
            </ul>
            <p v-else>Keine Wähler für diese Wahl hinterlegt.</p>
          </div>
        </div>
      </div>
    </div>


    </div>

    <div class=" grid-3-cols">
      <router-link to="/Home" class="btn-primary align-end">
        {{ t("review.home") }}
      </router-link>
      <router-link :to="`/createEdit/${election.id}`" class="btn-primary" v-if="election.status === 'SCHEDULED'">
        {{ t("review.edit") }}
      </router-link>
      <button @click="deleteElection" class="btn-danger" v-if="election.status != 'ACTIVE'">
        {{ t("Delete") }}
      </button>

      <!--delete later: for pdf export -->
      <Button 
        label="Download Draft PDF" 
        icon="pi pi-file-pdf" 
        severity="info" 
        @click="handlePDFExport" 
      />
      
    </div>

    <!--delete later: for pdf export -->
    <ElectionPDFExporter 
      ref="pdfExporterRef" 
      :election="election" 
    />
  </div>

  <div v-else class="app-page-layout">
    <p>{{ t("review.loading") }}</p>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { useI18n } from "vue-i18n";
import { useRoute, useRouter } from "vue-router";
import { useApi } from "@/composables/useApi";

import ElectionPDFExporter from "@/components/pdfExporter.vue"; // todo delete later: for pdf export

const { t } = useI18n();
const { apiFetch } = useApi();
const router = useRouter();

const route = useRoute()
const election = ref(null)
const previewData = ref({})


// todo delete later: for pdf export
const pdfExporterRef = ref(null);
const handlePDFExport = () => {
  if (pdfExporterRef.value) {
    pdfExporterRef.value.triggerDownload();
  }
};



const formatDateTime = (value) => {
    if (!value) return '';
    const date = new Date(value);
    return new Intl.DateTimeFormat('en-GB', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit', hour12: false
    }).format(date);
};

const deleteElection = async () => {
    if (confirm(t("delete?"))) {
        try {
            await apiFetch(`/api/elections/${election.value.id}`, { method: 'DELETE' });
            alert(t("deleted"));
            router.push('/Home');
        } catch (error) {
          console.error("Error of button:", error);
          if (error.backendErrors && error.backendErrors.length > 0) {
            alert(error.message);
          } else {
            alert(t("createElection.errors.network"));
            globalErrorMessage.value = t("createElection.errors.offline");
          }
        }
    }
};

const handleSelection = (question, qIndex) => {
    if (question.type === 'MULTIPLE_CHOICE') {
        const selected = previewData.value[qIndex] || [];
        if (question.maxChoices && selected.length > question.maxChoices) {
            alert(t("review.maxChoicesExceeded", { maxChoices: question.maxChoices }));
            previewData.value[qIndex].pop();
        }
    }
};

onMounted(async () => {
  const id = route.params.id
  if (!id || id === 'undefined' || isNaN(Number(id))) return;

  try {
    const data = await apiFetch(`/api/elections/${id}`);

    if (data) {
      election.value = data
      data.questions.forEach((q, index) => {
        previewData.value[index] = q.type === 'MULTIPLE_CHOICE' ? [] : null;
      });
    }
  } catch (error) {
    console.error("Fehler beim Laden:", error);
  }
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
    radial-gradient(circle at 86% 18%, rgba(205, 235, 244, 0.55), rgba(205, 235, 244, 0) 60%),
    radial-gradient(circle at 72% 42%, rgba(205, 235, 244, 0.35), rgba(205, 235, 244, 0) 62%),
    radial-gradient(circle at 14% 18%, rgba(220, 236, 248, 0.45), rgba(220, 236, 248, 0) 58%),
    radial-gradient(circle at 22% 82%, rgba(229, 243, 234, 0.45), rgba(229, 243, 234, 0) 60%),
    linear-gradient(120deg, rgba(13, 45, 58, 0.04) 0%, rgba(13, 45, 58, 0) 60%),
    linear-gradient(0deg, rgba(13, 45, 58, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(13, 45, 58, 0.04) 1px, transparent 1px),
    #f3f6f9;
  background-size: auto, auto, auto, auto, auto, 28px 28px, 28px 28px, auto;
  color: #0d2d3a;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
}

.review-page {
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
}

.align-end {
  justify-self: end;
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
}

.field-full {
  grid-column: 1 / -1;
}

.container {
  background-color: var(--p-surface-0);
  border: 1px solid var(--p-surface-300);
  padding: 20px;
  margin-bottom: 20px;
  border-radius: 4px;
}

.option-row input {
  margin-right: 15px;
  cursor: pointer;
  width: 12px;
  height: 12px;
}



/* Button styles */
.btn-primary {
  background: #1C8BB0;
  color: white;
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  width: 80px;
}

.btn-danger {
  background-color: white;
  color: #e32733;
  padding: 5px 10px;
  border: 1px solid #e32733;
  border-radius: 4px;
  cursor: pointer;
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

.btn-primary:hover {
  background-color: #206d87;
}
</style>
