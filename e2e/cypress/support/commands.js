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
Cypress.Commands.add("getVerificationCode", (userId) => {
  return cy
    .request({
      method: "GET",
      url: `http://localhost:8080/api/v1/test/verification-code/${userId}`,
      failOnStatusCode: false,
    })
    .then((response) => {
      if (response.status === 200 && response.body.code) {
        return response.body.code;
      } else {
        throw new Error(`Failed to retrieve verification code for user ${userId}`);
      }
    });
});
