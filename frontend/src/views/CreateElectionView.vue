<template>
  <div class="create-election-page">
    <div class="page-header">
      <h1>Create Election</h1>
      <p>Enter the election details and configure the first question below.</p>
    </div>

    <div class="form-section">
      <div class="form-grid">
        <div class="field field-full">
          <label for="title">Title</label>
          <InputText id="title" v-model="title" placeholder="Election title" />
        </div>

        <div class="field field-full">
          <label for="description">Description</label>
          <Textarea id="description" v-model="description" autoResize rows="5" placeholder="Election description" />
        </div>

        <div class="field">
          <label for="startAt">Start At</label>
          <input
              id="startAt"
              v-model="startAt"
              type="datetime-local"
              :min="now"
              @change="validateDates"
          />
        </div>

        <div class="field">
          <label for="endAt">End At</label>
          <input
              id="endAt"
              v-model="endAt"
              type="datetime-local"
              :min="startAt || now"
              @change="validateDates"
          />
        </div>
      </div>

      <hr />

      <!-- All Questions -->
      <div 
        class="form-grid question-grid question-container" 
        v-for="(question, qIndex) in questions" 
        :key="qIndex" 
      >
        <div style="display: flex; justify-content: space-between;">
          <h3>Question {{ qIndex + 1 }}</h3>
          <button v-if="questions.length > 1" @click="removeQuestion(qIndex)" class="btn-danger">
            Remove Question
          </button>
        </div>

        <div style="margin-top: 10px;">
          <label>Question:</label>
          <input 
            v-model="question.text" 
            placeholder="Question text" 
            class="question-input"
          />
        </div>

        <div class="field">
          <label class="limit-label">Question Type (Multiple Choice cant be sent to backend yet):</label>
          <select
            v-model="question.type"
            @change="handleTypeChange(qIndex)"
            style="display: block; margin-bottom: 10px;"
          >
            <option value="SINGLE_CHOICE">Single Choice</option>
            <option value="MULTIPLE_CHOICE">Multiple Choice</option>
          </select>

          <div class="field" v-if="question.type === 'MULTIPLE_CHOICE'">
            <p class="limit-label">Allowed number of choices:</p>
            <div class="limit-inputs">
              <div class="input-with-hint">
                <label>Min</label>
                <input
                  v-model.number="question.minChoices"
                  type="number"
                  min="1"
                  :max="question.maxChoices"
                  @input="validateChoices(qIndex)"
                  style="width: 60px;"
                />
              </div>

            <div class="input-with-hint"> 
              <label>Max</label>
              <input
                v-model.number="question.maxChoices"
                type="number"
                :min="question.minChoices"
                :max="question.options.length"
                @input="validateChoices(qIndex)"
                style="width: 60px;"
              />
            </div>
          </div>
        </div>
      </div>

        <div class="options-header">
          <h4>Options</h4>
          <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-row">
            <input v-model="option.text" :placeholder="'Option ' + (oIndex + 1)" class="option-input" />
            <button v-if="question.options.length > 1" @click="removeOption(qIndex, oIndex)"  class="btn-remove">×</button>
          </div>
        </div>

        <button @click="addOption(qIndex)" type="button" class="btn-secondary btn-small">+ Add Option</button>
      </div>
    
      <button @click="addQuestion" type="button" class="btn-secondary">
        + Add Another Question
      </button>

    

      <div class="participants-section">
        <h3>Participants</h3>

        <!-- Add email -->
        <div style="display: flex; gap: 10px; margin-bottom: 10px;">
          <input
            v-model="newEmail"
            placeholder="Enter participant email"
            @keyup.enter="addEmail"
          />
          <button type="button" @click="addEmail" class="btn-primary">Add</button>
        </div>
        

        <!-- CSV Upload -->
        <div style="margin-bottom: 15px;">
          <label style="font-size: 0.8rem; display: block; margin-bottom: 5px;">Or upload CSV list:</label>
          <input type="file" accept=".csv, .txt" @change="handleCsvUpload" />
        </div>

        <!-- List of participants -->
        <div v-if="participants.length > 0" class="email-list">
          <div v-for="(email, index) in participants" :key="index" class="email-item">
            <span>{{ email }}</span>
            <button @click="removeEmail(index)" class="btn-remove">×</button>
          </div>
          <p style="font-size: 0.8rem; color: #666;">Total: {{ participants.length }} participants</p>
        </div>
        <p v-else style="color: #999; font-style: italic;">No participants added yet.</p>
      
      </div>
      <div class="actions">
        <hr />
        <button @click="createElection" class="btn-primary">Save and View</button>
        <button @click="createElection" class="btn-outline">Dev: Vote</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'

const router = useRouter()
const title = ref('')
const description = ref('')
const status = ref('ACTIVE')
const startAt = ref('')
const endAt = ref('')


const now = new Date().toISOString().slice(0, 16);

const participants = ref([])
const newEmail = ref('')

const validateDates = () => {
  const currentNow = new Date();
  const startDate = new Date(startAt.value);
  const endDate = new Date(endAt.value);

  // if start time is in the past, reset to now and alert user
  if (startAt.value && startDate < currentNow) {
    startAt.value = now;
  }

  // if end time is before start time, alert user
  if (endAt.value && startAt.value && endDate <= startDate) {
    const suggestedEnd = new Date(startDate.getTime() + 60 * 60 * 1000);
    endAt.value = suggestedEnd.toISOString().slice(0, 16);
  }
}

const questions = ref([
  {
    text: '',
    type: 'SINGLE_CHOICE',
    minChoices: 1,
    maxChoices: 1,
    options: [{ text: '' }, { text: '' }]
  }
])

const addQuestion = () => {
  questions.value.push({
    text: '',
    type: 'SINGLE_CHOICE',
    minChoices: 1,
    maxChoices: 1,
    options: [{ text: '' }, { text: '' }]
  })
}

const removeQuestion = (qIndex) => {
  if (questions.value.length > 1) {
    questions.value.splice(qIndex, 1)
  }
}



const validateChoices = (qIndex) => {
  const question = questions.value[qIndex];
  const totalOptions = question.options.length;

  //cant have more choices than options
  if (question.maxChoices > totalOptions) {
    question.maxChoices = totalOptions;
  }
  if (question.minChoices > totalOptions-1) {
    question.minChoices = totalOptions - 1;
  }

  //max choice has to be at least min choice
  if (question.maxChoices < question.minChoices) {
    question.maxChoices = question.minChoices;
  }

  //min choices must be at least 1
  if (question.minChoices < 1) {
    question.minChoices = 1;
  }
}


const addOption = (qIndex) => {
  questions.value[qIndex].options.push({ text: '' })
}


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
}

const handleTypeChange = (qIndex) => {
  const question = questions.value[qIndex];

  if (question.type === 'SINGLE_CHOICE') {
    question.minChoices = 1;
    question.maxChoices = 1;
  } else {
    question.minChoices = 1;
    question.maxChoices = question.options.length;
  }
}

const addEmail = () => {
  const email = newEmail.value.trim().toLowerCase()

  if (!email) return
  if (!email.includes('@')) {
    alert('Please enter a valid email address.')
    return
  }
  if (participants.value.includes(email)) {
    alert('This email is already in the list.')
    return
  }

  participants.value.push(email)
  newEmail.value = ''
}

const removeEmail = (index) => {
  participants.value.splice(index, 1)
}

const handleCsvUpload = (event) => {
  const file = event.target.files[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = (e) => {
    const text = e.target.result
    const emails = text.split(/[,;\n\r]+/)
      .map(email => email.trim().toLowerCase())
      .filter(email => email.includes('@') && !participants.value.includes(email))

    participants.value.push(...emails)
  }
  reader.readAsText(file)
  event.target.value = null
}

const createElection = async () => {
  const payload = {
    creatorId: 1, //TODO change later
    
    title: title.value,
    description: description.value,
    status: status.value, 
    startAt: startAt.value || null,
    endAt: endAt.value || null,
    questions: questions.value.map(q => ({
      text: q.text,
      type: q.type,
      minChoices: Number(q.minChoices),
      maxChoices: Number(q.maxChoices),
      options: q.options
        .filter(opt => opt.text.trim() !== '')
        .map(opt => ({ text: opt.text }))
    }))
  };
  console.log("Sende Payload:", JSON.stringify(payload, null, 2));

  try {
    const response = await fetch("/api/elections", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });

  if (response.ok) {
    const savedElection = await response.json()
    router.push(`/review/${savedElection.id}`)
  } else if (response.status === 400) {
    // validation error, likely from missing fields or invalid data
    const errorData = await response.json().catch(() => null);
    
    // show errors received from backend if possible, otherwise show generic message
    if (errorData && errorData.message) {
      alert(`Validation error: ${errorData.message}`);
    } else {
      alert("Bad request 400 error: Please fill out all required fields correctly.");
    }
  } else {
    // everything else (500, 404 etc.)
    console.error('Server error:', response.status);
    alert("An unexpected server error occurred.");
  }
} catch (error) {
  // backend not reachable
  console.error('Network error:', error)
  alert("Network error: The backend could not be reached.");
}

}


</script>

<style scoped>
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
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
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

.question-grid {
  margin-bottom: 1.5rem;
}

.question-container {
  border: 1px solid #ccc;
  padding: 20px;
  margin-bottom: 20px;
}

.options-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin: 1.5rem 0 1rem;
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
}

.actions :deep(button) {
  min-width: 11rem;
}

/* Button styles */
.btn-primary {
  background: green;
  color: white;
  padding: 10px 20px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.btn-secondary {
  background: #e0e0e0;
  color: black;
  padding: 10px;
  width: 100%;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  margin-bottom: 20px;
}

.btn-danger {
  background: red;
  color: white;
  padding: 5px 10px;
  border: none;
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
  margin-top: 10px;
}

.email-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #f9f9f9;
}

.btn-remove {
  background: none;
  border: none;
  color: red;
  font-size: 1.2em;
  cursor: pointer;
}

/* Input styles */
.question-input {
  width: 100%;
  padding: 8px;
  margin-top: 5px;
  border: 1px solid #ccc;
  border-radius: 4px;
}

.option-input {
  flex: 1;
  padding: 5px;
  border: 1px solid #ccc;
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

  .actions {
    justify-content: stretch;
  }

  .actions :deep(button) {
    width: 100%;
  }
}
</style>
