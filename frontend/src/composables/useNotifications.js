import { useToast } from "primevue/usetoast";

const DEFAULT_LIFE_MS = 5000;
const ERROR_LIFE_MS = 8000;

const toMessage = (value, fallbackMessage) => {
    if (Array.isArray(value)) {
        return value.map((entry) => toMessage(entry, "")).filter(Boolean).join("; ");
    }

    if (value instanceof Error) {
        return value.message || fallbackMessage;
    }

    if (value && typeof value === "object") {
        return value.message || JSON.stringify(value);
    }

    return String(value || fallbackMessage || "");
};

export function useNotifications() {
    const toast = useToast();

    const show = ({ severity, detail, summary, life = DEFAULT_LIFE_MS }) => {
        const normalizedDetail = toMessage(detail, "");
        const normalizedSummary = toMessage(summary, "");

        if (!normalizedDetail) {
            return;
        }

        toast.add({
            severity,
            summary: normalizedSummary || normalizedDetail,
            detail: normalizedSummary ? normalizedDetail : undefined,
            life,
        });
    };

    const success = (detail, summary) => show({ severity: "success", summary, detail });
    const info = (detail, summary) => show({ severity: "info", summary, detail });
    const warn = (detail, summary) => show({ severity: "warn", summary, detail });
    const error = (detail, summary) => show({ severity: "error", summary, detail, life: ERROR_LIFE_MS });

    const apiError = (apiErrorValue, fallbackMessage) => {
        const backendErrors = Array.isArray(apiErrorValue?.backendErrors)
            ? apiErrorValue.backendErrors.filter(Boolean)
            : [];

        if (backendErrors.length > 0) {
            error(backendErrors, apiErrorValue?.message || fallbackMessage);
            return;
        }

        if (apiErrorValue?.status === 0 && fallbackMessage) {
            error(fallbackMessage);
            return;
        }

        error(toMessage(apiErrorValue, fallbackMessage));
    };

    return {
        success,
        info,
        warn,
        error,
        apiError,
    };
}
