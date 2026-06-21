const backendUrl = "http://localhost:8080";

const buildElectionPayload = (overrides = {}) => {
  const startAt = new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString();
  const endAt = new Date(Date.now() + 48 * 60 * 60 * 1000).toISOString();

  return {
    title: overrides.title ?? "Delete Test Election",
    description: overrides.description ?? "To be deleted",
    startAt: overrides.startAt ?? startAt,
    endAt: overrides.endAt ?? endAt,
    questions: overrides.questions ?? [
      {
        text: "Delete me?",
        type: "SINGLE_CHOICE",
        minChoices: 1,
        maxChoices: 1,
        options: [{ text: "Yes" }, { text: "No" }],
      },
    ],
    voters: overrides.voters ?? [{ email: "delete-voter@example.com" }],
    customMail: overrides.customMail ?? "You are invited to vote.",
    publicKey: overrides.publicKey ?? "public-key",
    transfers: overrides.transfers ?? [],
  };
};

const registerAndLoginAndGetToken = () => {
  const ts = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
  const email = `e2e-delete-${ts}@example.com`;
  const password = "S@feM0on!Kite";

  cy.intercept("POST", "**/authentication/register").as("delRegister");
  cy.visit("/register");
  cy.get("#register-heading").should("be.visible");
  cy.get("#email").type(email);
  cy.get("#username").type(`deluser${ts}`.slice(0, 20));
  cy.get("#password").type(password);
  cy.get("#confirmPassword").type(password);
  cy.get("#register-submit").click();

  return cy.wait("@delRegister", { timeout: 30000 }).then((intercept) => {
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
      headers: { Authorization: `Bearer ${token}` },
      body: payload,
    })
    .then((response) => {
      expect([200, 201]).to.include(response.status);
      expect(response.body).to.have.property("electionId");
      return response.body.electionId;
    });
};

describe("Delete election", () => {
  it("deletes a scheduled election and removes it from the home list", () => {
    const suffix = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const title = `Delete Me ${suffix}`;

    registerAndLoginAndGetToken().then((token) => {
      const payload = buildElectionPayload({
        title,
        voters: [{ email: `delete-voter-${suffix}@example.com` }],
      });

      createElection(token, payload).then((electionId) => {
        // Verify the election appears in the home list before deleting
        cy.visit("/home");
        cy.get("#home-heading").should("be.visible");
        cy.contains(".election-card", title, { timeout: 30000 }).should("be.visible");

        // Navigate to the review page and delete
        cy.visit(`/review/${electionId}`);
        cy.on("window:confirm", () => true);
        cy.contains("button", "Delete").click();

        // App navigates to /Home after deletion
        cy.location("pathname", { timeout: 10000 }).should("match", /\/[Hh]ome/);

        // The deleted election must not appear in the list
        cy.get("#home-heading").should("be.visible");
        cy.contains(".election-card", title).should("not.exist");
      });
    });
  });
});
