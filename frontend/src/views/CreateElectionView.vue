<template>
  <div>
    <h1>Create Election</h1>

    <input v-model="title" placeholder="Title" />
    <textarea v-model="description" placeholder="Description" />

    <input v-model="startAt" type="datetime-local" />
    <input v-model="endAt" type="datetime-local" />

    <hr />

    <h3>Question</h3>
    <input v-model="questionText" placeholder="Question text" />

    <select v-model="questionType">
      <option>SINGLE_CHOICE</option>
      <option>MULTIPLE_CHOICE</option>
    </select>

    <input v-model.number="minChoices" type="number" placeholder="Min choices" />
    <input v-model.number="maxChoices" type="number" placeholder="Max choices" />

    <h4>Options</h4>
    <div v-for="(option, index) in options" :key="index" style="margin-bottom: 10px;">
      <input 
        v-model="option.text" 
        :placeholder="'Option ' + (index + 1)" 
      />
      
      <button 
        v-if="options.length > 1" 
        @click="removeOption(index)" 
        type="button"
      >
        Delete
      </button>
    </div>
    <button @click="addOption" type="button">+ Add Option</button>
    <button @click="createElection">Review</button>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const title = ref('')
const description = ref('')
const status = ref('ACTIVE')
const startAt = ref('')
const endAt = ref('')

const questionText = ref('')
const questionType = ref('SINGLE_CHOICE')
const minChoices = ref(1)
const maxChoices = ref(1)

const options = ref([
  { text: '' }, 
  { text: '' }  
])

const addOption = () => {
  options.value.push({ text: '' })
}

const removeOption = (index) => {
  if (options.value.length > 1) {
    options.value.splice(index, 1)
  }
}

const createElection = async () => {
  const payload = {
    creatorId: 1, //TODO change later
    
    title: title.value,
    description: description.value,
    status: status.value, 
    
  
    startAt: startAt.value ? new Date(startAt.value).toISOString() : null,
    endAt: endAt.value ? new Date(endAt.value).toISOString() : null,
    
    questions: [
      {
        text: questionText.value,
        type: questionType.value,
        minChoices: Number(minChoices.value),
        maxChoices: Number(maxChoices.value),
        options: options.value
      }
    ]
  };
  try {
  const response = await fetch('/api/elections', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  })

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
      alert("Error: Please fill out all required fields correctly.");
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