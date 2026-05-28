import { useAuthStore } from "@/stores/AuthStore";
import router from "@/router";

export function useApi() {
  const authStore = useAuthStore();
  const BACKEND_BASE_URL = "http://localhost:8080";


  const apiFetch = async (url, options = {}) => {
    const headers = {
      "Content-Type": "application/json",
      ...options.headers,
    };

    if (authStore.token) {
        headers["Authorization"] = `Bearer ${authStore.token}`;
    }

    const config = {
      ...options,
      headers,
    };

    const fullUrl = url.startsWith("http") ? url : `${BACKEND_BASE_URL}${url}`;

    let response;

    try {
      response = await fetch(fullUrl, config);
    } catch (networkError) {
      throw networkError;
    }

    if (!response.ok) {
      if (response.status === 401) {
        authStore.logout();
        router.push({ name: "login" });
      }
      let errorMessage = `Request failed with status ${response.status}`;
      let backendErrors = [];

      try {
        const contentType = response.headers.get("content-type");
        if (contentType && contentType.includes("application/json")) {
          const errorData = await response.json();
          if (errorData.message) errorMessage = errorData.message;
          if (errorData.errors) backendErrors = errorData.errors;
        } else {
          const textError = await response.text();
          if (textError) errorMessage = textError;
        }
      } catch (e) {
      }

      const error = new Error(errorMessage);
      error.status = response.status;
      error.backendErrors = backendErrors; 
      
      throw error;
    }

    const contentType = response.headers.get("content-type");
    const httpMethod = (options.method || 'GET').toUpperCase();

    if (contentType && contentType.includes("application/json")) {
      const jsonData = await response.json();
      
      console.log(`[API Success] ${httpMethod} ${fullUrl}:`, jsonData);
      
      return jsonData;
    }
    
    const textData = await response.text();
    console.log(`[API Success Text] ${httpMethod} ${fullUrl}:`, textData);
    return textData;
  };

  return {
    apiFetch,
  };
}