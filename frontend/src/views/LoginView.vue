<template>
  <div class="login-container">
    <h1>Login</h1>

    <form @submit.prevent="handleLogin">
      <div>
        <label for="email">E-Mail:</label>
        <input 
          id="email"
          v-model="credentials.email" 
          type="email" 
          required 
          autocomplete="username"
        />
      </div>

      <div>
        <label for="password">Passwort:</label>
        <input 
          id="password"
          v-model="credentials.password" 
          type="password" 
          required 
          autocomplete="current-password"
        />
      </div>

      <button type="submit" :disabled="isLoading">
        {{ isLoading ? 'Check...' : 'Login' }}
      </button>
    </form>

    <!-- Error messages from the backend -->
    <p v-if="errorMessage" style="color: red;">{{ errorMessage }}</p>

    <hr />
    <p>No account? 
       <router-link to="/Register">
            <button>Register</button>
       </router-link>
    </p>

    <p>While login not implemented, you can access the homepage here:
        <router-link to="/Home" >
            <button>Homepage</button>
        </router-link>
    </p>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useRouter } from 'vue-router';

const router = useRouter();
const isLoading = ref(false);
const errorMessage = ref('');

const credentials = reactive({
  email: '',
  password: ''
});

const handleLogin = async () => {
  isLoading.value = true;
  errorMessage.value = '';

  try {
    const response = await fetch('/api/v1/authentication', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json', 
      },
      body: JSON.stringify(credentials) 
    });

    const data = await response.text(); // Token-String

    if (!response.ok) {
        throw new Error(data || 'Login failed');
    }

    
    // save token in browser storage for later use
    localStorage.setItem('user_token', data);

    router.push('/Home');
  } catch (error) {
    errorMessage.value = error.message;
  } finally {
    isLoading.value = false;
  }
};
</script>

