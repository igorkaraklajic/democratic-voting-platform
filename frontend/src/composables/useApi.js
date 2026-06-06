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
    let backendErrors = [];

    try {
      response = await fetch(fullUrl, config);

      if (!response.ok) {
        if (response.status === 401) {
          authStore.logout();
          router.push({ name: "login" });
        }
        let errorMessage = `Request failed with status ${response.status}`;

        try {
          const contentType = response.headers.get("content-type");
          if (contentType && contentType.includes("application/json")) {
            const errorData = await response.json();
            if (Array.isArray(errorData)) {
              const messages = errorData.filter((item) => typeof item === "string");
              if (messages.length) {
                errorMessage = messages.join(", ");
                backendErrors = messages;
              }
            } else {
              if (errorData.message) errorMessage = errorData.message;
              if (errorData.errors) {
                backendErrors = errorData.errors;
                if (Array.isArray(errorData.errors)) {
                  const messages = errorData.errors.filter((item) => typeof item === "string");
                  if (messages.length) {
                    errorMessage = messages.join(", ");
                  }
                }
              }
            }
          } else {
            const textError = await response.text();
            if (textError) errorMessage = textError;
          }
        } catch (e) {
        }

        const apiError = new Error(errorMessage);
        apiError.status = response.status;
        apiError.backendErrors = backendErrors;
        throw apiError;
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

  }catch (error) {
      if (!error.status) {
        console.error("networkerror Server offline:", error);
        authStore.logout();
        const networkError = new Error("Server not reachable");
        networkError.status = 0;
        networkError.backendErrors = [];
        throw networkError;
      }

      throw error;
    }
  };

  return {
    apiFetch,
  };
}