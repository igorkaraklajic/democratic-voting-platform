const backendUrl = "http://localhost:8080";

const buildElectionPayload = (overrides = {}) => {
  const startAt = new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString();
  const endAt = new Date(Date.now() + 48 * 60 * 60 * 1000).toISOString();

  return {
    title: overrides.title ?? "Lifecycle Election",
    description: overrides.description ?? "Lifecycle description",
    startAt: overrides.startAt ?? startAt,
    endAt: overrides.endAt ?? endAt,
    questions: overrides.questions ?? [
      {
        text: "Which option should win?",
        type: "SINGLE_CHOICE",
        minChoices: 1,
        maxChoices: 1,
        options: [{ text: "Option A" }, { text: "Option B" }],
      },
    ],
    voters: overrides.voters ?? [{ email: "lifecycle-voter@example.com" }],
    customMail: overrides.customMail ?? "Please vote in this election.",
    publicKey: overrides.publicKey ?? "public-key",
    transfers: overrides.transfers ?? [],
  };
};

const registerAndLoginAndGetToken = () => {
  const ts = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
  const email = `e2e-creator-${ts}@example.com`;
  const password = "S@feM0on!Kite";

  cy.intercept("POST", "**/authentication/register").as("lcRegister");
  cy.visit("/register");
  cy.get("#register-heading").should("be.visible");
  cy.get("#email").type(email);
  cy.get("#username").type(`creator${ts}`.slice(0, 20));
  cy.get("#password").type(password);
  cy.get("#confirmPassword").type(password);
  cy.get("#register-submit").click();

  return cy.wait("@lcRegister", { timeout: 30000 }).then((intercept) => {
    const userId = intercept.response.body.id;
    return cy.getVerificationCode(userId).then((code) => {
      cy.get("#code").type(code);
      cy.get("#verification-submit").click();
      cy.get("#login-heading").should("be.visible");
      cy.get("#email").type(email);
      cy.get("#password").type(password);
      cy.get("#login-submit").click();
      cy.location("pathname", { timeout: 30000 }).should("eq", "/home");
      return cy.window().then((win) => {
        const token = win.localStorage.getItem("user_token");
        if (!token) throw new Error("Login did not store a token in localStorage.");
        return token;
      });
    });
  });
};

const createElection = (token, payload) => {
  return cy
    .request({
      method: "POST",
      url: `${backendUrl}/api/elections`,
      headers: {
        Authorization: `Bearer ${token}`,
      },
      body: payload,
    })
    .then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body).to.have.property("electionId");

      return response.body.electionId;
    });
};

describe("Election lifecycle", () => {
  it("creates, lists, edits, and persists an election", () => {
    const suffix = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const initialTitle = `Lifecycle Election ${suffix}`;
    const updatedTitle = `Lifecycle Election Updated ${suffix}`;
    const initialDescription = "Lifecycle description";
    const updatedDescription = "Lifecycle description Updated";
    const initialQuestion = "Which option should win?";
    const updatedQuestion = "Which updated option should win?";

    registerAndLoginAndGetToken().then((token) => {
      const createPayload = buildElectionPayload({
        title: initialTitle,
        description: initialDescription,
        voters: [{ email: `lifecycle-voter-${suffix}@example.com` }],
        customMail: "Please vote in this election.",
      });

      createElection(token, createPayload).then((electionId) => {
        cy.visit("/home");
        cy.get("#home-heading").should("be.visible");
        cy.contains(".election-card", initialTitle, { timeout: 30000 }).should("be.visible");

        cy.visit(`/createEdit/${electionId}`);
        cy.get("#create-election-heading").should("be.visible");

        // Verify initial values then update them in the same visit (avoids same-URL reload issues)
        cy.get("#title").should("have.value", initialTitle).clear().type(updatedTitle);
        cy.get("#description").should("have.value", initialDescription).clear().type(updatedDescription);
        cy.get("#q-text-0").should("have.value", initialQuestion).clear().type(updatedQuestion);
        cy.get(".option-row input").eq(0).should("have.value", "Option A").clear().type("Updated Option A");
        cy.get(".option-row input").eq(1).should("have.value", "Option B").clear().type("Updated Option B");
        cy.get("#custom-mail").clear().type("Please vote with the updated settings.");
        cy.contains("button", /update/i).click();

        // After saving, the app navigates to /review — confirm success then verify real backend data.
        cy.location("pathname", { timeout: 30000 }).should("include", "/review");

        // Verify the updated data
        cy.visit("/home");
        cy.contains(".election-card", updatedTitle, { timeout: 60000 }).should("be.visible");
        cy.contains(".election-card", initialTitle).should("not.exist");

        cy.visit(`/createEdit/${electionId}`);
        cy.get("#title").should("have.value", updatedTitle);
        cy.get("#description").should("have.value", updatedDescription);
        cy.get("#q-text-0").should("have.value", updatedQuestion);
        cy.get(".option-row input").eq(0).should("have.value", "Updated Option A");
        cy.get(".option-row input").eq(1).should("have.value", "Updated Option B");
        cy.contains(`lifecycle-voter-${suffix}@example.com`).should("be.visible");
        cy.get("#custom-mail").should("have.value", "Please vote with the updated settings.");
      });
    });
  });
});
