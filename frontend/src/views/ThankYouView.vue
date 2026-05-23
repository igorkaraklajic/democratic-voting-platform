<template>
  <div class="thank-you-page">
    <div class="thank-you-card">
      <p class="eyebrow">{{ t("thankYou.brand") }}</p>
      <h1>{{ t("thankYou.title") }}</h1>
      <p>{{ t("thankYou.message") }}</p>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from "vue-i18n";

const { t } = useI18n();
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600&family=Space+Grotesk:wght@500;600;700&display=swap");

.thank-you-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px;
  background: #f3f6f9;
  font-family: "Plus Jakarta Sans", "Segoe UI", sans-serif;
  color: #0d2d3a;
}

.thank-you-card {
  width: min(520px, 100%);
  background: #ffffff;
  border: 1px solid #e2e9ee;
  border-radius: 20px;
  padding: 32px;
  text-align: center;
  box-shadow: 0 18px 36px rgba(15, 32, 44, 0.12);
}

.eyebrow {
  font-size: 0.72rem;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: #0f5e79;
  margin-bottom: 10px;
  font-weight: 600;
}

h1 {
  font-family: "Space Grotesk", "Plus Jakarta Sans", sans-serif;
  font-size: 2rem;
  margin-bottom: 10px;
  font-weight: 700;
}

p {
  color: #4f6671;
  margin-bottom: 18px;
}

.btn-primary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 12px 18px;
  background: #0f5e79;
  color: #ffffff;
  border-radius: 12px;
  text-decoration: none;
  font-weight: 600;
}
</style>
