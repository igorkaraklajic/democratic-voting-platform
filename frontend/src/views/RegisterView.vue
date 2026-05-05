<template>
  <div class="register-container">
    <h1>Register</h1>

    <form @submit.prevent="handleRegister">
      <div>
        <label for="email">Email:</label>
        <input id="email" v-model="newUser.email" type="email" required />
      </div>

      <div>
        <label for="password">Password:</label>
        <input id="password" v-model="newUser.password" type="password" required />
      </div>

      <div>
        <label for="passwordRepeat">Repeat password:</label>
        <input id="passwordRepeat" v-model="passwordRepeat" type="password" required />
      </div>

      <button type="submit" :disabled="isLoading">
        {{ isLoading ? 'Creating account...' : 'Register' }}
      </button>
    </form>

    <p v-if="errorMessage" style="color: red;">{{ errorMessage }}</p>
    <p v-if="successMessage" style="color: green;">{{ successMessage }}</p>

    <hr />
    <router-link to="/"><button>Back to Login</button></router-link>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useRouter } from 'vue-router';

const router = useRouter();
const isLoading = ref(false);
const errorMessage = ref('');
const successMessage = ref('');

const newUser = reactive({
  email: '',
  password: ''
});
const passwordRepeat = ref('');

const handleRegister = async () => {
  if (newUser.password !== passwordRepeat.value) {
    errorMessage.value = "Passwords do not match!";
    return;
  }

  isLoading.value = true;
  errorMessage.value = '';

  try {
    const response = await fetch('/api/v1/authentication/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(newUser)
    });

    if (!response.ok) {
      // e.g email already exists, password too weak, etc. 
      const errorText = await response.text();
      throw new Error(errorText || 'Registration failed');
    }

    successMessage.value = "Account successfully created! You will be redirected to the login page...";
    
    // Nach 2 Sekunden zum Login schicken
    setTimeout(() => {
      router.push('/Login');
    }, 2000);

  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    isLoading.value = false;
  }
};
</script>