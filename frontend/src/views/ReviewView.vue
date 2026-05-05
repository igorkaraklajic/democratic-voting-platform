<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const election = ref(null)

onMounted(async () => {
  const id = route.params.id // Gets ID from URL

  if (!id || id === 'undefined' || isNaN(Number(id))) {
    console.warn("Abbruch: Ungültige oder fehlende ID im Pfad.");
    return; 
  }

  try {
    const response = await fetch(`/api/elections/${id}`)
    if (response.ok) {
      // gets values from backend
      election.value = await response.json()
    } else {
      const errorText = await response.text();
      console.error("Backend meldet Fehler:", errorText);
    }
  } catch (error) {
    console.error("Fehler beim Laden:", error)
  }
})
</script>

<template>
  <div v-if="election">
    <h2>Review your Election</h2>
    
    <div class="review-box">
      <p><strong>Titel:</strong> {{ election.title }}</p>
      <p><strong>Beschreibung:</strong> {{ election.description }}</p>
      <p><strong>Startet am:</strong> {{ election.startAt }}</p>
    </div>

    <h3>Questions:</h3>
    <ul>
      <!-- loop through questions of backend-->
      <li v-for="(question, qIndex) in election.questions" :key="qIndex">
        {{ question.text }} (Typ: {{ question.type }})
        
        <ul>
          <!-- loop through options of each question -->
          <li v-for="(option, oIndex) in question.options" :key="oIndex">
            {{ option.text }}
          </li>
        </ul>
      </li>
    </ul>
    
    <button @click="confirm">Save</button>
  </div>

  <div v-else>
    <p>Loading Data...</p>
  </div>
</template>