<template>
  <!-- Off-screen source the PDF engine captures and paginates automatically. -->
  <div class="pdf-offscreen">
    <div ref="pdfElement" v-if="election" class="pdf-root">
      <!-- ===================== COVER ===================== -->
      <section class="cover no-break">
        <div class="cover-accent"></div>

        <div class="cover-center">
          <span class="cover-brand">{{ appName }}</span>
          <p class="cover-kicker">Election Results Document</p>
          <h1 class="cover-title">{{ election.title }}</h1>
          <div class="cover-divider"></div>
          <p v-if="election.description" class="cover-desc">{{ election.description }}</p>
        </div>

        <div class="cover-meta">
          <div class="cover-meta-item">
            <span class="meta-label">Status</span>
            <span class="meta-strong">Closed</span>
          </div>
          <div class="cover-meta-item">
            <span class="meta-label">Election start</span>
            <span class="meta-value">{{ formatDateTime(election.startAt) }}</span>
          </div>
          <div class="cover-meta-item">
            <span class="meta-label">Election end</span>
            <span class="meta-value">{{ formatDateTime(election.endAt) }}</span>
          </div>
          <div class="cover-meta-item">
            <span class="meta-label">Generated</span>
            <span class="meta-value">{{ formatDateTime(now) }}</span>
          </div>
        </div>
      </section>

      <div class="html2pdf__page-break"></div>

      <!-- ===================== RESULTS ===================== -->
      <section class="section-head no-break">
        <h2 class="section-h2">Results overview</h2>
        <p class="section-sub">Final tally for "{{ election.title }}".</p>
      </section>

      <!-- Turnout summary -->
      <div class="stat-grid no-break">
        <div class="stat-card">
          <span class="stat-label">Voter turnout</span>
          <span class="stat-value">{{ formatVoterTurnout(getVoterTurnout()) }}</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Ballots cast</span>
          <span class="stat-value">{{ getCastBallotCount() }}</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">Eligible voters</span>
          <span class="stat-value">{{ getEligibleVoterCount() }}</span>
        </div>
      </div>

      <!-- Per-question results: each card is atomic and never split across pages -->
      <div
        v-for="(question, qIndex) in questions"
        :key="qIndex"
        class="question-card"
      >
        <div class="question-card-head no-break">
          <h3 class="question-text">{{ qIndex + 1 }}. {{ question.text }}</h3>
          <span class="question-type">{{ formatType(question.type) }}</span>
        </div>

        <div class="option-list">
          <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-block no-break">
            <div class="option-row">
              <span class="option-name">{{ displayOptionText(option) }}</span>
              <span class="option-count">
                {{ optionVotes(option) }}
                <template v-if="hasResults">
                  {{ countNoun(option, optionVotes(option)) }}
                  <span v-if="!isAbstain(option)" class="option-pct">
                    · {{ getPercentage(optionVotes(option), question.options) }}%
                  </span>
                </template>
              </span>
            </div>

            <div v-if="hasResults && !isAbstain(option)" class="bar-track">
              <div class="bar-fill" :style="{ width: getRelativeBarWidth(option, question.options) + '%' }"></div>
            </div>
          </div>
        </div>

        <div v-if="hasResults" class="question-foot">
          Total votes: <strong>{{ getTotalVotes(question.options) }}</strong>
        </div>
      </div>

      <div class="html2pdf__page-break"></div>

      <!-- ===================== SUMMARY TABLE ===================== -->
      <section class="section-head no-break">
        <h2 class="section-h2">Tally summary</h2>
        <p class="section-sub">Vote counts per option across all questions.</p>
      </section>

      <table class="summary-table">
        <thead>
          <tr class="summary-head-row no-break">
            <th class="cell-left">Option</th>
            <th class="cell-right">Votes</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="(question, qIndex) in questions" :key="'sum-' + qIndex">
            <tr class="summary-q-row no-break">
              <td class="cell-left">Q{{ qIndex + 1 }}: {{ question.text }}</td>
              <td class="cell-right">{{ hasResults ? getTotalVotes(question.options) : "—" }}</td>
            </tr>
            <tr v-for="(option, oIndex) in question.options" :key="'sum-o-' + oIndex" class="summary-o-row no-break">
              <td class="cell-left cell-indent">{{ displayOptionText(option) }}</td>
              <td class="cell-right">{{ hasResults ? optionVotes(option) : 0 }}</td>
            </tr>
          </template>
        </tbody>
      </table>

      <!-- Base figures -->
      <p class="table-caption no-break">Summary figures</p>
      <table class="summary-table base-table">
        <tbody>
          <tr class="summary-o-row no-break">
            <td class="cell-left">Eligible voters</td>
            <td class="cell-right">{{ getEligibleVoterCount() }}</td>
          </tr>
          <tr class="summary-o-row no-break">
            <td class="cell-left">Ballots cast</td>
            <td class="cell-right">{{ getCastBallotCount() }}</td>
          </tr>
          <tr class="summary-o-row no-break">
            <td class="cell-left">Voter turnout</td>
            <td class="cell-right">{{ formatVoterTurnout(getVoterTurnout()) }}</td>
          </tr>
          <tr class="summary-o-row no-break">
            <td class="cell-left">Total valid votes</td>
            <td class="cell-right">{{ getValidVoteCount() }}</td>
          </tr>
        </tbody>
      </table>

      <div class="html2pdf__page-break"></div>

      <!-- ===================== THANK YOU ===================== -->
      <section class="closing no-break">
        <div class="closing-accent"></div>
        <span class="closing-brand">{{ appName }}</span>
        <h2 class="closing-title">Thank you for using {{ appName }}</h2>
        <p class="closing-text">
          We hope your election ran smoothly. Thank you for trusting {{ appName }} to run
          "{{ election.title }}" — we look forward to powering your next vote.
        </p>
        <div class="closing-divider"></div>
        <p class="closing-contact">{{ webAdress }}</p>
        <p class="closing-contact">{{ contactMail }}</p>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from "vue";
import html2pdf from "html2pdf.js";

// Branding injected from env vars (see frontend/.env) so name/contact are not hard-coded.
const appName = import.meta.env.VITE_APP_NAME || "Pnyx";
const contactMail = import.meta.env.VITE_MAIL_FROM_ADDRESS || "pnyx@setman.at";
const webAdress = import.meta.env.VITE_WEB_ADRESS || "pnyx.setman.at";

const props = defineProps({
  election: { type: Object, required: true },
  resultData: { type: Object, required: false, default: null },
});

const pdfElement = ref(null);
const now = new Date();

// Prefer decrypted result questions; fall back to the plain election config.
const questions = computed(() => props.resultData?.questions ?? props.election?.questions ?? []);
const hasResults = computed(() => Boolean(props.resultData));

const ABSTAIN_TEXT = "ABSTAIN";

function isAbstain(option) {
  return option?.text === ABSTAIN_TEXT;
}

function displayOptionText(option) {
  return isAbstain(option) ? "Abstain" : option.text;
}

function optionVotes(option) {
  return Number(option?.numOfVotes ?? 0);
}

function countNoun(option, count) {
  if (isAbstain(option)) {
    return count === 1 ? "time" : "times";
  }
  return count === 1 ? "vote" : "votes";
}

function formatType(type) {
  if (type === "SINGLE_CHOICE") return "Single Choice";
  if (type === "MULTIPLE_CHOICE") return "Multiple Choice";
  return type ?? "";
}

function formatDateTime(value) {
  if (!value) return "—";
  return new Date(value).toLocaleString("en-GB", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
}

function getTotalVotes(options) {
  return (options || []).reduce((sum, opt) => sum + Number(opt.numOfVotes || 0), 0);
}

function getPercentage(votes, options) {
  const total = getTotalVotes(options);
  if (total === 0) return 0;
  return Math.round((votes / total) * 100);
}

function getLeadingCandidateVotes(options) {
  return (options || [])
    .filter((opt) => !isAbstain(opt))
    .reduce((max, opt) => Math.max(max, optionVotes(opt)), 0);
}

// Bar width relative to the leading (non-abstain) candidate, so the front-runner
// always fills the bar and the rest scale against them instead of the ballot total.
function getRelativeBarWidth(option, options) {
  if (isAbstain(option)) return 0;

  const leadingVotes = getLeadingCandidateVotes(options);
  if (leadingVotes === 0) return 0;

  return Math.round((optionVotes(option) / leadingVotes) * 100);
}

function clampTurnout(value) {
  const turnout = Number(value);
  if (!Number.isFinite(turnout)) return 0;
  return Math.min(Math.max(turnout, 0), 1);
}

function formatVoterTurnout(value) {
  return new Intl.NumberFormat("en-GB", {
    style: "percent",
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  }).format(clampTurnout(value));
}

function getEligibleVoterCount() {
  const explicitCount = Number(props.resultData?.eligibleVoterCount ?? props.election?.eligibleVoterCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  return Array.isArray(props.election?.voters) ? props.election.voters.length : 0;
}

function getCastBallotCount() {
  const explicitCount = Number(props.resultData?.castBallotCount ?? props.election?.castBallotCount);
  if (Number.isFinite(explicitCount)) return explicitCount;

  const explicitTurnout = Number(props.resultData?.voterTurnout ?? props.election?.voterTurnout);
  if (!Number.isFinite(explicitTurnout)) return 0;

  return Math.round(clampTurnout(explicitTurnout) * getEligibleVoterCount());
}

function getVoterTurnout() {
  const explicitTurnout = Number(props.resultData?.voterTurnout ?? props.election?.voterTurnout);
  if (Number.isFinite(explicitTurnout)) return clampTurnout(explicitTurnout);

  const eligibleVoterCount = getEligibleVoterCount();
  if (eligibleVoterCount === 0) return 0;

  return getCastBallotCount() / eligibleVoterCount;
}

function getValidVoteCount() {
  if (!props.resultData?.questions) return 0;
  return props.resultData.questions.reduce((sum, question) => sum + getTotalVotes(question.options), 0);
}

// A4 page height minus the top/bottom margins below = the usable content height per page.
const PAGE_MARGIN_TOP_MM = 16;
const PAGE_MARGIN_BOTTOM_MM = 18;
const MM_TO_PX = 96 / 25.4;

// Keep a question whole when it fits on one page; otherwise let it break between
// option rows so an oversized question (too many options) never gets clipped.
function tagQuestionCards() {
  const pageContentPx = (297 - PAGE_MARGIN_TOP_MM - PAGE_MARGIN_BOTTOM_MM) * MM_TO_PX;
  const cards = pdfElement.value.querySelectorAll(".question-card");

  cards.forEach((card) => {
    const fitsOnOnePage = card.offsetHeight <= pageContentPx * 0.99;
    card.classList.toggle("keep-together", fitsOnOnePage);
  });
}

const triggerDownload = () => {
  if (!pdfElement.value) return Promise.resolve();

  tagQuestionCards();

  const fileTitle = props.election?.title?.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "") || "export";

  const options = {
    // Per-page margins (mm): top, left, bottom, right. Page slicing happens inside these gutters.
    margin: [PAGE_MARGIN_TOP_MM, 14, PAGE_MARGIN_BOTTOM_MM, 14],
    filename: `election-results-${fileTitle}.pdf`,
    image: { type: "jpeg", quality: 0.98 },
    html2canvas: {
      scale: 3,
      useCORS: true,
      logging: false,
      letterRendering: true,
      backgroundColor: "#ffffff",
    },
    jsPDF: { unit: "mm", format: "a4", orientation: "portrait" },
    // 'avoid' keeps these elements from ever being split across a page boundary.
    // .keep-together is applied to questions that fit a page; oversized ones break
    // between their (no-break) option rows instead.
    pagebreak: { mode: ["css", "legacy"], avoid: [".no-break", ".keep-together", "tr"] },
  };

  return html2pdf()
    .set(options)
    .from(pdfElement.value)
    .toPdf()
    .get("pdf")
    .then((pdf) => {
      // Draw a consistent footer with page numbers on every generated page.
      const total = pdf.internal.getNumberOfPages();
      const width = pdf.internal.pageSize.getWidth();
      const height = pdf.internal.pageSize.getHeight();

      for (let i = 1; i <= total; i += 1) {
        pdf.setPage(i);
        pdf.setFontSize(8);
        pdf.setTextColor(150, 150, 150);
        pdf.text(appName, 14, height - 8);
        pdf.text(`Page ${i} of ${total}`, width - 14, height - 8, { align: "right" });
      }
    })
    .save();
};

defineExpose({
  triggerDownload,
});
</script>

<style scoped>
/* The capture root is sized to the A4 content area (210mm − 14mm − 14mm = 182mm). */
.pdf-offscreen {
  position: absolute;
  left: -10000px;
  top: 0;
}

.pdf-root {
  width: 182mm;
  background: #ffffff;
  color: #1f2937;
  font-family: "Helvetica Neue", Helvetica, Arial, sans-serif;
  font-size: 12px;
  line-height: 1.5;
}

.pdf-root * {
  box-sizing: border-box;
}

/* Force a hard page break (recognised by html2pdf legacy mode). */
.html2pdf__page-break {
  height: 0;
}

/* Atomic blocks: never split across a page boundary. */
.no-break {
  page-break-inside: avoid;
  break-inside: avoid;
}

/* Applied at render time to questions that fit on a single page so they are
   kept whole; oversized questions omit it and break between option rows. */
.keep-together {
  page-break-inside: avoid;
  break-inside: avoid;
}

/* Never leave a question heading stranded at the foot of a page. */
.question-card-head {
  page-break-after: avoid;
  break-after: avoid;
}

/* ===================== COVER ===================== */
.cover {
  /* Roughly one content page tall so the cover stands alone. */
  min-height: 250mm;
  display: flex;
  flex-direction: column;
}

.cover-accent {
  height: 5mm;
  width: 100%;
  background: #0f5e79;
  border-radius: 2px;
}

.cover-center {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  text-align: center;
  padding: 0 10mm;
}

.cover-brand {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #0f5e79;
}

.cover-kicker {
  margin: 10px 0 0;
  font-size: 14px;
  color: #6b7280;
}

.cover-title {
  margin: 10px 0 0;
  font-size: 32px;
  font-weight: 800;
  color: #0d2d3a;
  line-height: 1.2;
}

.cover-divider {
  width: 18mm;
  height: 1.4mm;
  background: #0f5e79;
  margin: 16px 0;
  border-radius: 2px;
}

.cover-desc {
  margin: 0;
  max-width: 130mm;
  font-size: 13px;
  color: #4b5563;
}

.cover-meta {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px 24px;
  padding-top: 8mm;
  border-top: 1px solid #e5e7eb;
}

.cover-meta-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

/* ===================== SHARED ===================== */
.meta-label {
  font-size: 9px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: #9ca3af;
  font-weight: 600;
}

.meta-value {
  font-size: 12px;
  color: #374151;
  font-weight: 500;
}

.meta-strong {
  font-size: 14px;
  color: #0f5e79;
  font-weight: 700;
}

.section-head {
  margin: 0 0 12px;
  padding-bottom: 6px;
  border-bottom: 2px solid #0f5e79;
}

.section-h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 800;
  color: #0d2d3a;
}

.section-sub {
  margin: 2px 0 0;
  font-size: 11px;
  color: #6b7280;
}

/* ===================== TURNOUT STATS ===================== */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.stat-card {
  border: 1px solid #e2e9ee;
  border-radius: 6px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  background: #f7fafc;
}

.stat-label {
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: #6b7280;
  font-weight: 600;
}

.stat-value {
  font-size: 20px;
  font-weight: 800;
  color: #0f5e79;
}

/* ===================== QUESTION CARDS ===================== */
.question-card {
  border: 1px solid #e2e9ee;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 12px;
  background: #ffffff;
}

.question-card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 10px;
}

.question-text {
  margin: 0;
  font-size: 13px;
  font-weight: 700;
  color: #0d2d3a;
}

.question-type {
  flex: 0 0 auto;
  font-size: 9px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: #ffffff;
  background: #0f5e79;
  padding: 3px 8px;
  border-radius: 4px;
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.option-block {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.option-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 12px;
}

.option-name {
  font-size: 12px;
  color: #1f2937;
  font-weight: 500;
}

.option-count {
  flex: 0 0 auto;
  font-size: 11px;
  color: #0f5e79;
  font-weight: 700;
  white-space: nowrap;
}

.option-pct {
  color: #6b7280;
  font-weight: 600;
}

.bar-track {
  width: 100%;
  height: 7px;
  background: #e8eef2;
  border-radius: 4px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  background: #0f5e79;
  border-radius: 4px;
}

.question-foot {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #eef2f5;
  font-size: 11px;
  color: #6b7280;
  text-align: right;
}

/* ===================== TABLES ===================== */
.summary-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  margin-bottom: 16px;
}

.base-table {
  margin-top: 0;
}

.table-caption {
  margin: 8px 0 6px;
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: #0f5e79;
}

.summary-table th,
.summary-table td {
  border: 1px solid #e5e7eb;
  padding: 7px 10px;
}

.summary-head-row th {
  background: #0f5e79;
  color: #ffffff;
  font-weight: 700;
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.summary-q-row td {
  background: #eef3f6;
  font-weight: 700;
  color: #0d2d3a;
}

.summary-o-row td {
  color: #334155;
}

.cell-left {
  text-align: left;
}

.cell-right {
  text-align: right;
  font-weight: 700;
  color: #0d2d3a;
  width: 32mm;
}

.cell-indent {
  padding-left: 20px;
}

/* ===================== THANK YOU ===================== */
.closing {
  min-height: 250mm;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}

.closing-accent {
  width: 14mm;
  height: 1.4mm;
  background: #0f5e79;
  border-radius: 2px;
  margin-bottom: 18px;
}

.closing-brand {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #0f5e79;
  margin-bottom: 12px;
}

.closing-title {
  margin: 0 0 14px;
  font-size: 28px;
  font-weight: 800;
  color: #0d2d3a;
}

.closing-text {
  max-width: 130mm;
  font-size: 13px;
  line-height: 1.7;
  color: #4b5563;
  margin: 0;
}

.closing-divider {
  width: 60mm;
  height: 1px;
  background: #e5e7eb;
  margin: 24px 0 14px;
}

.closing-contact {
  font-size: 12px;
  font-weight: 600;
  color: #0f5e79;
  margin: 0;
}
</style>
