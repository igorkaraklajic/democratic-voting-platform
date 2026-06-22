import { useAuthStore } from "@/stores/AuthStore";
import router from "@/router";
import { i18n } from "@/i18n";

export function useApi() {
  const authStore = useAuthStore();

  // Use the global i18n instance (not useI18n()) so this data-layer composable
  // also works outside of a component setup context, e.g. in unit tests.
  const t = (key, params) => i18n.global.t(key, params);
  const te = (key) => i18n.global.te(key);

  const translateCode = (code) => {
    const key = `backendErrors.${code}`;
    return te(key) ? t(key) : code;
  };

  // Maps the frontend i18n locale to a backend-understood language tag.
  const toLanguageTag = (loc) => (loc === "ch" ? "zh" : loc);
  const BACKEND_BASE_URL = import.meta.env.VITE_BACKEND_URL ?? "http://localhost:8080";


  const apiFetch = async (url, options = {}) => {
    const headers = {
      "Content-Type": "application/json",
      "Accept-Language": toLanguageTag(i18n.global.locale.value),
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
        let errorMessage = t("common.errors.requestFailed", { status: response.status });


        const contentType = response.headers.get("content-type");
        if (contentType && contentType.includes("application/json")) {
          const errorData = await response.json();
          if (errorData.message) errorMessage = translateCode(errorData.message);
          if (errorData.errors) backendErrors = errorData.errors.map(translateCode);
        } else {
          const textError = await response.text();
          if (textError) errorMessage = textError;
        }

   

        const apiError = new Error(errorMessage);
        apiError.status = response.status;
        apiError.backendErrors = backendErrors;
        throw apiError;
      }
      

    const contentType = response.headers.get("content-type");

    if (contentType && contentType.includes("application/json")) {
      const jsonData = await response.json();
      return jsonData;
    }
    
    const textData = await response.text();
    return textData;

  }catch (error) {
      if (!error.status) {
        console.error("networkerror Server offline:", error);
        authStore.logout();
        const networkError = new Error(t("common.errors.serverNotReachable"));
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