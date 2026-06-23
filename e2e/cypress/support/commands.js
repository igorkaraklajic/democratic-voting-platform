Cypress.Commands.add("loginAdmin", () => {
  cy.fixture("settings").then((settings) => {
    cy.visit(settings.baseUrl);
    cy.contains("a", "Login").click();
    cy.get('input[name="username"]').type(settings.adminUser);
    cy.get('input[name="password"]').type(settings.adminPw);
    cy.contains("button", "Login").click();
  });
});

Cypress.Commands.add("createMessage", (msg) => {
  cy.fixture("settings").then((settings) => {
    cy.contains("a", "Message");
    cy.contains("button", "Add message").click();
    cy.get('input[name="title"]').type("title" + msg);
    cy.get('textarea[name="summary"]').type("summary" + msg);
    cy.get('textarea[name="text"]').type("text" + msg);
    cy.get('button[id="add-msg"]').click();
    cy.get('button[id="close-modal-btn"]').click();

    cy.contains("a", "Message").click();
    cy.contains("title" + msg).should("be.visible");
    cy.contains("summary" + msg).should("be.visible");
  });
});

/**
 * Custom command to register a new user
 * Usage: cy.registerUser('test@example.com', 'testuser', 'SecurePass123!')
 * Returns the registration response containing the user ID
 */
Cypress.Commands.add("registerUser", (email, username, password) => {
  cy.visit("/register");

  cy.get("#register-heading").should("be.visible");
  cy.get("#email").type(email);
  cy.get("#username").type(username);
  cy.get("#password").type(password);
  cy.get("#confirmPassword").type(password);

  cy.get("#register-submit").click();

  // After successful registration, user should be redirected to verification code page
  cy.url({ timeout: 30000 }).should("include", "/code");
  cy.get("#verification-heading", { timeout: 30000 }).should("be.visible");
});

/**
 * Custom command to verify an account with verification code
 * Usage: cy.verifyAccount(verificationCode)
 */
Cypress.Commands.add("verifyAccount", (code) => {
  cy.get("#code").type(code);
  cy.get("#verification-submit").click();

  // The app redirects back to login after verification because the user is not logged in yet
  cy.url().should("include", "/");
  cy.get("#login-heading").should("be.visible");
});

/**
 * Custom command to retrieve the verification code from the backend test endpoint
 * This requires a test-only backend endpoint: GET /api/v1/test/verification-code/{userId}
 *
 * @param {number} userId - The ID of the user
 * @returns {Cypress.Chainable<string>} The verification code
 */
Cypress.Commands.add("getVoterFingerprint", (email, electionId) => {
  const backendUrl = Cypress.env("VITE_BACKEND_URL") || "http://localhost:8080";

  return cy
      .request({
        method: "GET",
        url: `${backendUrl}/api/v1/test/fingerprint`,
        qs: { email: email, electionId: electionId }, // Sends as query parameters
        failOnStatusCode: false,
      })
      .then((response) => {
        if (response.status === 200 && response.body.fingerprint) {
          return response.body.fingerprint;
        } else {
          cy.log("Backend Error Body:", JSON.stringify(response.body));
          throw new Error(
              `Failed to retrieve fingerprint for ${email}. Backend returned status: ${response.status}. Check backend logs for NPE.`
          );
        }
      });
});

Cypress.Commands.add("getVerificationCode", (userId) => {
  const url = Cypress.env("VITE_BACKEND_URL") || "http://localhost:8080";
  return cy.request(`${url}/api/v1/test/verification-code/${userId}`)
      .then((response) => {
        expect(response.status).to.eq(200);
        return response.body.code;
      });
});

Cypress.Commands.add("registerAndLoginAndGetToken", () => {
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
});