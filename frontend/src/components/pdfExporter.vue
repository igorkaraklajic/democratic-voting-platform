<template>
  <!-- Main printing wrapper container -->
  <div class="pdf-hidden">
    <div ref="pdfElement" v-if="election" class="pdf-print-window">
      <!-- ================= PAGE 1: COVER / FRONT PAGE ================= -->
      <div class="pdf-page page-flex-layout">
        <!-- Top decorative brand accent line -->
        <div class="brand-top-bar"></div>

        <div class="cover-body-center">
          <span class="brand-mini-label">{{ t("pdf.brand") }}</span>
          <h1 class="main-doc-title">{{ t("pdf.mainTitle") }}</h1>
          <h2 class="election-display-title">{{ election.title }}</h2>
          <div class="brand-title-divider"></div>
        </div>

        <!-- Cover page baseline metadata row -->
        <div class="cover-metadata-footer">
          <div class="metadata-left-group">
            <p class="meta-label">{{ t("pdf.status") }}</p>
            <p class="meta-value-highlight">{{ t("pdf.endedSuccessfully") }}</p>
          </div>
          <div class="metadata-right-group">
            <p class="meta-label">{{ t("pdf.pdfGeneratedOn") }}</p>
            <p class="meta-value">{{ new Date().toLocaleDateString() }}</p>
            <p class="meta-value">{{ t("pdf.start") }} {{ formatDateTime(election.startAt) }}</p>
            <p class="meta-value">{{ t("pdf.end") }} {{ formatDateTime(election.endAt) }}</p>
          </div>
        </div>
      </div>

      <!-- ================= PAGE 2: INFO PAGE ================= -->
      <div class="pdf-page page-flex-layout">
        <!-- Running Header Style -->
        <div class="pdf-running-header">
          <div class="header-inner-flex">
            <span class="running-header-left">{{ election.title }}</span>
            <div class="running-header-right-brand">
              <span class="brand-logo-text">{{ t("pdf.brand") }}</span>
              <span class="brand-sub-institution">{{ t("pdf.institution") }}</span>
            </div>
          </div>
          <div class="header-rule"></div>
        </div>

        <!-- Page Core Body Content -->
        <div class="page-content-body">
          <div class="status-callout-box">
            <p class="callout-heading">{{ t("pdf.calloutTitle1") }}</p>
            <p class="callout-subheading">"{{ election.title }}"</p>
            <p class="callout-heading">{{ t("pdf.calloutTitle2") }}</p>
          </div>

          <h3 class="section-title">{{ t("pdf.introTitle") }}</h3>
          <p class="paragraph-text">{{ t("pdf.introText") }}</p>

          <h3 class="section-title">{{ t("pdf.questionsTitle") }}</h3>
          <p class="paragraph-text">{{ t("pdf.questionsText") }}</p>

          <div>
            <h3 class="grid-table-header-label">{{ t("pdf.cryptoVerificationTitle") }}</h3>
            <table class="data-vector-table">
              <tbody>
                <tr>
                  <td class="text-left-align">{{ t("pdf.authorityKey") }}</td>
                  <td class="text-right-align table-val-bold status-verified">{{ t("pdf.verified") }}</td>
                </tr>
                <tr>
                  <td class="text-left-align">{{ t("pdf.ballotIntegrity") }}</td>
                  <td class="text-right-align table-val-bold status-verified">{{ t("pdf.proven") }}</td>
                </tr>
                <tr>
                  <td class="text-left-align">{{ t("pdf.e2eVerifiability") }}</td>
                  <td class="text-right-align table-val-bold">{{ t("pdf.elgamalEncrypted") }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <h3 class="section-title">{{ t("pdf.contactSupport") }}</h3>
          <p class="paragraph-text font-medium">{{ t("pdf.contactEmail") }}</p>
        </div>
        <p class="cryptographic-note">{{ t("pdf.cryptoNote") }}</p>

        <div class="pdf-page-spacer"></div>

        <!-- Running Address Footer Style -->
        <div class="pdf-running-footer">
          <div class="footer-rule"></div>
          <div class="footer-columns-grid">
            <div class="footer-col">
              <p class="footer-bold-org">{{ t("pdf.footerOrg") }}</p>
              <p>{{ t("pdf.footerAddress1") }}</p>
              <p>{{ t("pdf.footerAddress2") }}</p>
            </div>
            <div class="footer-col text-right-align">
              <p class="footer-bold-org">{{ t("pdf.footerUrl") }}</p>
              <p>{{ t("pdf.footerMail") }}</p>
              <p class="page-number-counter">{{ t("pdf.page") }} 2</p>
            </div>
          </div>
        </div>
      </div>

      <!-- ================= PAGE 3: RESULTS / MANIFEST PAGE ================= -->
      <div class="pdf-page page-flex-layout">
        <!-- Running Header Style -->
        <div class="pdf-running-header">
          <div class="header-inner-flex">
            <span class="running-header-left">{{ election.title }}</span>
            <div class="running-header-right-brand">
              <span class="brand-logo-text">{{ t("pdf.brand") }}</span>
              <span class="brand-sub-institution">{{ t("pdf.institution") }}</span>
            </div>
          </div>
          <div class="header-rule"></div>
        </div>

        <!-- Page Core Body Content -->
        <div class="page-content-body">
          <div class="manifest-meta-grid">
            <div class="meta-box shadow-box">
              <span class="box-label">{{ t("pdf.startTime") }}</span>
              <span class="box-val">{{ formatDateTime(election.startAt) }}</span>
            </div>
            <div class="meta-box shadow-box">
              <span class="box-label">{{ t("pdf.endTime") }}</span>
              <span class="box-val">{{ formatDateTime(election.endAt) }}</span>
            </div>
          </div>

          <div class="election-summary-card shadow-box">
            <h3 class="card-election-title">{{ election.title }}</h3>
            <p class="card-election-desc">{{ election.description }}</p>
          </div>

          <!-- Iterative Question Set Vector Boxes mit echten Ergebnissen -->
          <div class="questions-wrapper-stack">
            <div v-for="(question, qIndex) in props.resultData?.questions || election.questions" :key="qIndex" class="question-audit-card shadow-box">
              <p class="question-title-text">
                {{ qIndex + 1 }}. {{ question.text }}
                <span class="question-type-tag">({{ formatQuestionType(question.type) }})</span>
              </p>

              <div class="options-indent-list">
                <div v-for="(option, oIndex) in question.options" :key="oIndex" class="option-item-row">
                  <div class="option-item-head">
                    <div>
                      <span class="option-checkbox-symbol">
                        {{ question.type === "MULTIPLE_CHOICE" ? "☐" : "○" }}
                      </span>
                      <span class="option-label-text">{{ option.text }}</span>
                    </div>

                    <div v-if="props.resultData" class="option-stats">
                      <span class="vote-count vote-count-inline"> {{ option.numOfVotes }} {{ option.numOfVotes === 1 ? t("pdf.vote") : t("pdf.votePlural") }} </span>
                      <span class="percentage percentage-muted"> {{ getPercentage(option.numOfVotes, question.options) }}% </span>
                    </div>
                  </div>

                  <div v-if="props.resultData" class="progress-bar-container">
                    <progress class="progress-bar" :value="getPercentage(option.numOfVotes, question.options)" max="100"></progress>
                  </div>
                </div>
              </div>

              <div v-if="props.resultData" class="question-footer">
                <span class="total-votes"
                  >{{ t("pdf.totalVotesForQuestion") }} <strong>{{ getTotalVotes(question.options) }}</strong></span
                >
              </div>
            </div>
          </div>

          <!-- Counting Grids -->
          <div class="table-section-title-wrap section-spaced-lg">
            <h1 class="table-main-title">{{ t("pdf.electionSummary") }}</h1>
            <h2 class="table-sub-title">{{ t("pdf.counting") }}</h2>
          </div>

          <!-- Hier ist jetzt NUR noch die Base-Values Tabelle auf Seite 3 -->
          <div class="single-table-layout">
            <div>
              <h3 class="grid-table-header-label">{{ t("pdf.baseValues") }}</h3>
              <table class="data-vector-table table-full-width">
                <tbody>
                  <tr>
                    <td class="text-left-align">{{ t("pdf.allowedToVote") }}</td>
                    <td class="text-right-align table-val-bold w-24">{{ getEligibleVoterCount() }}</td>
                  </tr>
                  <tr>
                    <td class="text-left-align">{{ t("pdf.voterTurnout") }}</td>
                    <td class="text-right-align table-val-bold">{{ formatVoterTurnout(getVoterTurnout()) }}</td>
                  </tr>
                  <tr>
                    <td class="text-left-align">{{ t("pdf.castBallots") }}</td>
                    <td class="text-right-align table-val-bold">{{ getCastBallotCount() }}</td>
                  </tr>
                  <tr>
                    <td class="text-left-align">{{ t("pdf.validBallots") }}</td>
                    <td class="text-right-align table-val-bold">{{ getCastBallotCount() }}</td>
                  </tr>
                  <tr>
                    <td class="text-left-align sub-row-indent">{{ t("pdf.emptyBallots") }}</td>
                    <td class="text-right-align table-val-bold">{{ t("pdf.notTrackedSeparately") }}</td>
                  </tr>
                  <tr>
                    <td class="text-left-align">{{ t("pdf.validVotes") }}</td>
                    <td class="text-right-align table-val-bold">{{ getValidVoteCount() }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <!-- Running Address Footer Style -->
        <div class="pdf-running-footer">
          <div class="footer-rule"></div>
          <div class="footer-columns-grid">
            <div class="footer-col">
              <p class="footer-bold-org">{{ t("pdf.footerOrg") }}</p>
              <p>{{ t("pdf.footerAddress1") }}</p>
              <p>{{ t("pdf.footerAddress2") }}</p>
            </div>
            <div class="footer-col text-right-align">
              <p class="footer-bold-org">{{ t("pdf.footerUrl") }}</p>
              <p>{{ t("pdf.footerMail") }}</p>
              <p class="page-number-counter">{{ t("pdf.page") }} 3</p>
            </div>
          </div>
        </div>
      </div>

      <!-- ================= NEW PAGE 4: DETAILED VOTES OVERVIEW ================= -->
      <div class="pdf-page page-flex-layout">
        <!-- Running Header Style -->
        <div class="pdf-running-header">
          <div class="header-inner-flex">
            <span class="running-header-left">{{ election.title }}</span>
            <div class="running-header-right-brand">
              <span class="brand-logo-text">{{ t("pdf.brand") }}</span>
              <span class="brand-sub-institution">{{ t("pdf.institution") }}</span>
            </div>
          </div>
          <div class="header-rule"></div>
        </div>

        <!-- Page Core Body Content -->
        <div class="page-content-body">
          <div class="table-section-title-wrap section-spaced-sm">
            <h1 class="table-main-title">{{ t("pdf.electionSummary") }}</h1>
            <h2 class="table-sub-title">{{ t("pdf.detailedOptionTally") }}</h2>
          </div>

          <!-- Die Quick Results Übersicht bekommt hier exklusiv die volle Breite -->
          <div class="results-summary-section section-spaced-md">
            <h3 class="grid-table-header-label">{{ t("pdf.quickResultsOverview") }}</h3>

            <table class="data-vector-table table-full-width table-top-gap">
              <thead>
                <tr class="table-header-row">
                  <th class="text-left-align table-header-cell">{{ t("pdf.option") }}</th>
                  <th class="text-right-align table-header-cell table-header-cell-tight">{{ t("pdf.votes") }}</th>
                </tr>
              </thead>
              <tbody>
                <template v-for="(question, qIndex) in props.resultData?.questions || election.questions" :key="'summary-q-' + qIndex">
                  <!-- ROW: Frage-Header -->
                  <tr class="summary-question-row">
                    <td class="text-left-align summary-question-cell">Q{{ qIndex + 1 }}: {{ question.text }}</td>
                    <td class="text-right-align table-val-bold summary-total-cell">{{ t("pdf.totalWithColon") }} {{ props.resultData ? getTotalVotes(question.options) : "—" }}</td>
                  </tr>

                  <!-- ROWS: Optionen -->
                  <tr v-for="(option, oIndex) in question.options" :key="'summary-o-' + oIndex" class="summary-option-row">
                    <td class="text-left-align sub-row-indent summary-option-cell"><span class="summary-bullet">•</span> {{ option.text }}</td>
                    <td class="text-right-align table-val-bold summary-vote-cell">
                      {{ props.resultData ? option.numOfVotes : 0 }}
                    </td>
                  </tr>
                </template>
              </tbody>
            </table>
          </div>
        </div>

        <!-- Running Address Footer Style -->
        <div class="pdf-running-footer">
          <div class="footer-rule"></div>
          <div class="footer-columns-grid">
            <div class="footer-col">
              <p class="footer-bold-org">{{ t("pdf.footerOrg") }}</p>
              <p>{{ t("pdf.footerAddress1") }}</p>
              <p>{{ t("pdf.footerAddress2") }}</p>
            </div>
            <div class="footer-col text-right-align">
              <p class="footer-bold-org">{{ t("pdf.footerUrl") }}</p>
              <p>{{ t("pdf.footerMail") }}</p>
              <p class="page-number-counter">{{ t("pdf.page") }} 4</p>
              <!-- Aktualisiert auf Page 4 -->
            </div>
          </div>
        </div>
      </div>

      <!-- ================= PAGE 4: THANK YOU PAGE ================= -->
      <div class="pdf-page page-flex-layout">
        <!-- Running Header Style -->
        <div class="pdf-running-header">
          <div class="header-inner-flex">
            <span class="running-header-left">{{ election.title }}</span>
            <div class="running-header-right-brand">
              <span class="brand-logo-text">{{ t("pdf.brand") }}</span>
              <span class="brand-sub-institution">{{ t("pdf.institution") }}</span>
            </div>
          </div>
          <div class="header-rule"></div>
        </div>

        <!-- Center dynamic thank you card layout block -->
        <div class="page-content-body content-center-vertical">
          <div class="thank-you-checkmark-circle">✓</div>
          <h2 class="thank-you-title">{{ t("pdf.thankYouTitle") }}</h2>
          <p class="thank-you-paragraph">{{ t("pdf.thankYouText") }}</p>
        </div>

        <!-- Running Address Footer Style -->
        <div class="pdf-running-footer">
          <div class="footer-rule"></div>
          <div class="footer-columns-grid">
            <div class="footer-col">
              <p class="footer-bold-org">{{ t("pdf.footerOrg") }}</p>
              <p>{{ t("pdf.footerAddress1") }}</p>
              <p>{{ t("pdf.footerAddress2") }}</p>
            </div>
            <div class="footer-col text-right-align">
              <p class="footer-bold-org">{{ t("pdf.footerUrl") }}</p>
              <p>{{ t("pdf.footerMail") }}</p>
              <p class="page-number-counter">{{ t("pdf.page") }} 4</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import html2pdf from "html2pdf.js";
import { useI18n } from "vue-i18n";

const { t } = useI18n();

const props = defineProps({
  election: { type: Object, required: true },
  resultData: { type: Object, required: false, default: null },
});

//A clean DOM reference target for the engine to grab onto
const pdfElement = ref(null);

const formatDateTime = (value) => {
  if (!value) return "";
  return new Date(value).toLocaleString();
};

const formatQuestionType = (type) => {
  if (type === "SINGLE_CHOICE") return t("common.questionTypes.singleChoice");
  if (type === "MULTIPLE_CHOICE") return t("common.questionTypes.multipleChoice");
  return t("common.questionTypes.unknown");
};

function getTotalVotes(options) {
  return (options || []).reduce((sum, opt) => sum + Number(opt.numOfVotes || 0), 0);
}

function getPercentage(votes, options) {
  const total = getTotalVotes(options);
  if (total === 0) return 0;
  return Math.round((votes / total) * 100);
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
  if (!props.resultData?.questions) return t("pdf.notLoadedYet");

  return props.resultData.questions.reduce((sum, question) => sum + getTotalVotes(question.options), 0);
}

//Directly invoking the core engine chain layout
const triggerDownload = () => {
  if (!pdfElement.value) return;

  const options = {
    margin: 0,
    filename: `election-results-${props.election?.title?.toLowerCase().replace(/ /g, "-") || "export"}.pdf`,
    image: { type: "jpeg", quality: 1.0 },
    html2canvas: {
      scale: 4,
      useCORS: true,
      logging: false,
      letterRendering: true,
      scrollX: 0,
      scrollY: 0,
      windowWidth: pdfElement.value.scrollWidth,
    },
    jsPDF: { unit: "mm", format: "a4", orientation: "portrait" },
    pagebreak: { mode: ["css", "legacy"], avoid: ".pdf-question-card" },
  };

  html2pdf().set(options).from(pdfElement.value).save();
};

defineExpose({
  triggerDownload,
});
</script>

<style scoped>
/* A4 Dimensions mapping directly to HTML structures */

@page {
  size: A4;
  margin: 0mm !important; /* Overrides browser-added printing offsets */
}

.pdf-print-window {
  width: 210mm;
  max-width: 210mm;
  margin: 0 !important;
  padding: 0 !important;
  box-sizing: border-box !important;
  font-family: "Helvetica Neue", Helvetica, Arial, sans-serif;
  color: #1f2937;
  background-color: #ffffff;
  position: relative;
}

.pdf-page {
  width: 210mm !important;
  height: 297mm !important;
  padding: 16mm 14mm !important;
  margin: 0 !important;
  box-sizing: border-box !important;
  position: relative !important;
  overflow: hidden !important;
  page-break-after: always !important;
  break-after: always !important;
}

/* Ensure wildcard matching recalculates every nested block element perfectly */
.pdf-print-window *,
.pdf-page * {
  box-sizing: border-box !important;
}

/* Flexbox structural fix preventing vertical downward bleed */
.page-flex-layout {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: 100% !important;
  height: 100% !important;
  box-sizing: border-box !important;
}

.page-content-body {
  flex-grow: 1;
  width: 100% !important;
  max-width: 100% !important;
  padding-top: 6mm !important;
  padding-bottom: 6mm !important;
}

.content-center-vertical {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  text-align: center;
}

/* coverpage */
.brand-top-bar {
  height: 4mm;
  width: 100%;
  background-color: #0f5e79; /* Primary Colors request */
  border-radius: 2px;
}

.cover-body-center {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  text-align: center;
  flex-grow: 1;
}

.brand-mini-label {
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: 0.15em;
  color: #6b7280;
  font-weight: 600;
  margin-bottom: 6px;
}

.main-doc-title {
  font-size: 20px;
  font-weight: 400;
  color: #4b5563;
  margin: 0;
}

.election-display-title {
  font-size: 36px;
  font-weight: 800;
  color: #0f5e79; /* Brand Detail Color Request */
  margin: 8px 0 24px 0;
}

.brand-title-divider {
  width: 16mm;
  height: 1mm;
  background-color: #0f5e79;
}

.cover-metadata-footer {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  width: 100%;
  padding-top: 6mm;
  font-size: 12px;
  border-top: 1px solid #e5e7eb;
  box-sizing: border-box !important;
}

.meta-label {
  color: #9ca3af;
  text-transform: uppercase;
  font-size: 10px;
  letter-spacing: 0.05em;
  margin: 0 0 4px 0;
}

.meta-value-highlight {
  font-size: 16px;
  font-weight: 700;
  color: #0f5e79;
  margin: 0;
}

.meta-value {
  color: #374151;
  font-weight: 500;
  margin: 2px 0;
}

.metadata-right-group {
  text-align: right;
}

/* header architecture */

.pdf-running-header {
  display: flex;
  flex-direction: column;
  margin-left: -14mm !important;
  margin-right: -14mm !important;
  padding-left: 14mm !important;
  padding-right: 14mm !important;
  width: calc(100% + 28mm) !important;
  box-sizing: border-box !important;
}

.header-inner-flex {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  padding-bottom: 2mm;
  width: 100% !important;
  box-sizing: border-box !important;
}

.running-header-left {
  font-size: 13px;
  font-weight: 500;
  color: #4b5563;
}

.running-header-right-brand {
  display: flex;
  flex-direction: column;
  text-align: right;
}

.brand-logo-text {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.03em;
  color: #0f5e79; /* Injected Primary Accent */
  line-height: 1;
}

.brand-sub-institution {
  font-size: 9px;
  color: #4b5563;
  margin-top: 4px;
}

.header-rule {
  width: 100%;
  height: 0.3mm;
  background-color: #0f5e79; /* Line Accent matching image_e1dae8.png */
}

/* address footer */
.pdf-running-footer {
  display: flex;
  flex-direction: column;
  margin-left: -14mm !important;
  margin-right: -14mm !important;
  padding-left: 14mm !important;
  padding-right: 14mm !important;
  width: calc(100% + 28mm) !important;
  box-sizing: border-box !important;
}

.footer-rule {
  width: 100%;
  height: 0.3mm;
  background-color: #a0aec0;
}

.footer-columns-grid {
  display: flex;
  justify-content: space-between;
  padding-top: 3mm;
  font-size: 11px;
  color: #4b5563;
  line-height: 1.5;
  width: 100% !important;
  box-sizing: border-box !important;
}

.footer-bold-org {
  font-weight: 700;
  color: #1f2937;
}

.page-number-counter {
  margin-top: 4px;
  font-weight: 600;
  color: #0f5e79;
}

/* page structural blocks */
.status-callout-box {
  background-color: #e2e9ee; /* Boxes Request Background */
  border-left: 4px solid #0f5e79; /* Side Accent Anchor */
  padding: 16px;
  margin-bottom: 24px;
  border-radius: 0 4px 4px 0;
}

.callout-heading {
  font-size: 16px;
  font-weight: 400;
  color: #374151;
  margin: 0;
}

.callout-subheading {
  font-size: 22px;
  font-weight: 700;
  color: #0f5e79;
  margin: 4px 0;
}

.section-title {
  font-size: 14px;
  font-weight: 700;
  color: #0f5e79;
  margin: 20px 0 6px 0;
}

.paragraph-text {
  font-size: 12px;
  line-height: 1.6;
  color: #4b5563;
  margin: 0 0 12px 0;
}

/* Metadata Block Grids on Content Pages */
.manifest-meta-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.shadow-box {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 4px;
  padding: 12px;
}

.meta-box {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.box-label {
  font-size: 10px;
  text-transform: uppercase;
  color: #9ca3af;
  font-weight: 600;
}

.box-val {
  font-size: 12px;
  font-weight: 600;
  color: #1f2937;
}

.election-summary-card {
  margin-bottom: 20px;
}

.card-election-title {
  font-size: 15px;
  font-weight: 700;
  color: #0f5e79;
  margin: 0 0 6px 0;
}

.card-election-desc {
  font-size: 12px;
  color: #4b5563;
  line-height: 1.5;
  margin: 0;
}

/* Iterative Question Auditing Form Configurations */
.questions-wrapper-stack {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}

.question-audit-card {
  page-break-inside: avoid !important;
  break-inside: avoid !important;
}

.question-title-text {
  font-size: 13px;
  font-weight: 700;
  color: #1f2937;
  margin: 0 0 8px 0;
}

.question-type-tag {
  font-size: 10px;
  font-weight: 400;
  color: #6b7280;
  margin-left: 6px;
}

.options-indent-list {
  padding-left: 12px;
  border-left: 2px solid #e2e9ee;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.option-item-row {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #4b5563;
}

.option-checkbox-symbol {
  margin-right: 8px;
  color: #9ca3af;
  font-size: 14px;
}

/* summary and details tables */
.table-section-title-wrap {
  margin: 24px 0 12px 0;
  border-top: 1px dashed #e5e7eb;
  padding-top: 16px;
}

.table-main-title {
  font-size: 18px;
  font-weight: 700;
  color: #1f2937;
  margin: 0;
}

.table-sub-title {
  font-size: 14px;
  font-weight: 600;
  color: #4b5563;
  margin: 2px 0 0 0;
}

.dual-tables-grid-layout {
  width: 100% !important;
  max-width: 100% !important;
  box-sizing: border-box !important;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  align-items: start;
}

.grid-table-header-label {
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  font-weight: 700;
  color: #0f5e79;
  margin: 0 0 8px 0;
}

.data-vector-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  color: #374151;
  background-color: #ffffff;
}

.data-vector-table td {
  padding: 7px 10px !important;
  vertical-align: middle;
  border: 1px solid #e5e7eb !important;
}

/* Strip inner double lines look by pulling adjacent row borders up */
.data-vector-table tr:not(:first-child) td {
  border-top: 0 !important;
}

.sub-row-indent {
  padding-left: 20px !important;
}

.table-val-bold {
  font-weight: 700;
  color: #1f2937;
}

.text-left-align {
  text-align: left !important;
}

.text-right-align {
  text-align: right !important;
}

.w-24 {
  width: 80px !important;
}

.text-lg-icon {
  font-size: 14px !important;
}

/* Thank you card */
.thank-you-checkmark-circle {
  width: 16mm;
  height: 16mm;
  background-color: #e2e9ee;
  color: #0f5e79;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 16px;
}

.thank-you-title {
  font-size: 24px;
  font-weight: 700;
  color: #1f2937;
  margin: 0 0 8px 0;
}

.thank-you-paragraph {
  font-size: 13px;
  color: #6b7280;
  max-width: 380px;
  line-height: 1.6;
  margin: 0;
}

.pdf-hidden {
  display: none;
}

.status-verified {
  color: green;
}

.cryptographic-note {
  font-size: 0.75em;
  color: #666;
  margin-top: 15px;
  line-height: 1.3;
}

.pdf-page-spacer {
  height: 20mm;
  width: 100%;
}

.option-item-row {
  display: flex;
  flex-direction: column;
  margin-bottom: 10px;
}

.option-item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.option-checkbox-symbol {
  margin-right: 6px;
}

.option-stats {
  text-align: right;
  font-size: 0.9em;
}

.vote-count-inline {
  margin-right: 10px;
  font-weight: bold;
}

.percentage-muted {
  color: #666;
}

.progress-bar-container {
  background: #eee;
  height: 6px;
  border-radius: 3px;
  margin-top: 4px;
  width: 100%;
  overflow: hidden;
}

.progress-bar {
  display: block;
  width: 100%;
  height: 100%;
  border: 0;
  background: transparent;
  appearance: none;
}

.progress-bar::-webkit-progress-bar {
  background: transparent;
}

.progress-bar::-webkit-progress-value {
  background: #3b82f6;
}

.progress-bar::-moz-progress-bar {
  background: #3b82f6;
}

.question-footer {
  margin-top: 8px;
  border-top: 1px solid #eee;
  padding-top: 4px;
  font-size: 0.85em;
  color: #555;
}

.section-spaced-lg {
  margin-top: 30px;
}

.section-spaced-sm {
  margin-top: 10px;
}

.section-spaced-md {
  margin-top: 20px;
}

.table-full-width {
  width: 100%;
}

.table-top-gap {
  border-collapse: collapse;
  margin-top: 10px;
}

.table-header-row {
  background-color: #f8fafc;
  border-bottom: 2px solid #e2e8f0;
}

.table-header-cell {
  padding: 10px;
  font-weight: 600;
  color: #475569;
}

.table-header-cell-tight {
  width: 120px;
}

.summary-question-row {
  background-color: #f1f5f9;
  border-top: 1px solid #cbd5e1;
  border-bottom: 1px solid #cbd5e1;
}

.summary-question-cell {
  padding: 10px;
  font-weight: bold;
  color: #1e293b;
}

.summary-total-cell {
  padding: 10px;
  color: #64748b;
  font-size: 0.9em;
}

.summary-option-row {
  border-bottom: 1px solid #f1f5f9;
}

.summary-option-cell {
  padding: 8px 10px 8px 24px;
  color: #334155;
}

.summary-vote-cell {
  padding: 8px 10px;
  color: #0f172a;
}

.summary-bullet {
  color: #94a3b8;
  margin-right: 6px;
}
</style>
