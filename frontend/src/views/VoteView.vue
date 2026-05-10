<template>
  <div v-if="election" class="vote-container">
    <div class="review-box">
      <h2>{{ election.title }}</h2>
      <p>{{ election.description }}</p>
    </div>

    <div v-for="(question, qIndex) in election.questions" :key="qIndex" class="question-card">
      <h3>{{ question.text }}</h3>
      <p class="hint">
        ({{ getHintText(question) }})
        </p>
      <div class="options-list">
        <label 
          v-for="(option, oIndex) in question.options" 
          :key="oIndex" 
          class="option-item"
          :class="{ disabled: isMaxReached(qIndex, option.text) }"
        >
          <!-- Checkbox für die Wahl -->
          <input 
            type="checkbox" 
            :value="option.text" 
            v-model="userVotes[qIndex]"
            :disabled="isMaxReached(qIndex, option.text)"
          />
          <span class="option-text">{{ option.text }}</span>
        </label>
      </div>
    </div>
    
    
    <router-link to="/Home">
            <button class="vote-button" @click="submitVote">Confirm and Home</button>
        </router-link>
  </div>

  <div v-else>
    <p>Loading Data...</p>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const election = ref(null)
const userVotes = ref({}) 

onMounted(async () => {
  const id = route.params.id
  if (!id || isNaN(Number(id))) return

  try {
    const response = await fetch(`/api/elections/${id}`)
    if (response.ok) {
      election.value = await response.json()
    
      election.value.questions.forEach((_, index) => {
        userVotes.value[index] = []
      })
    }
  } catch (error) {
    console.error("Fehler beim Laden:", error)
  }
})

// deactivate options when max choices is reached
const isMaxReached = (qIndex, optionText) => {
  const question = election.value.questions[qIndex]
  const selected = userVotes.value[qIndex]
  return selected.length >= question.maxChoices && !selected.includes(optionText)
}

const getHintText = (question) => {
  const min = question.minChoices;
  const max = question.maxChoices;
  if (min === 1 && max === 1) {
    return "Choose one";
  }

  if (min === 1 && max > 1) {
    return `Choose up to ${max} options`;
  }
  if (min > 1) {
    return `Choose between ${min} and ${max} options`;
  }
  return `Choose ${max} options`; 
}

const submitVote = async () => {
  // validation: check if min/max choices are respected
  for (let i = 0; i < election.value.questions.length; i++) {
    const q = election.value.questions[i]
    const count = userVotes.value[i].length
    if (count < q.minChoices || count > q.maxChoices) {
      alert(`Bitte wähle für "${q.text}" zwischen ${q.minChoices} und ${q.maxChoices} Optionen.`);
      return
    }
  }

  console.log("Sende Votes ans Backend:", userVotes.value)
  // Hier käme dein fetch-POST für den Vote
}


</script>

