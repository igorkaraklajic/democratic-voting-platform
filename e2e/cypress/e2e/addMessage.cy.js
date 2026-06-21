context("VoteFlow app", () => {
  it("logs in and navigates to create election", () => {
    const password = "S@feM0on!Kite";
    const suffix = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = {
      email: `add-message-${suffix}@example.com`,
      username: `addmessage${suffix}`.slice(0, 20),
    };

    cy.visit("/");

    cy.get("#login-heading").should("be.visible");

    cy.intercept("POST", "**/authentication/register").as("registerRequest");
    cy.get("#login-register-link").click();
    cy.get("#register-heading").should("be.visible");
    cy.get("#email").type(user.email);
    cy.get("#username").type(user.username);
    cy.get("#password").type(password);
    cy.get("#confirmPassword").type(password);
    cy.get("#register-submit").click();

    cy.wait("@registerRequest", { timeout: 30000 }).then((intercept) => {
      const userId = intercept.response.body.id;

      cy.url({ timeout: 30000 }).should("include", "/code");
      cy.get("#verification-heading", { timeout: 30000 }).should("be.visible");

      cy.getVerificationCode(userId).then((code) => {
        cy.get("#code").type(code);
        cy.get("#verification-submit").click();

        cy.get("#login-heading").should("be.visible");
        cy.get("#email").type(user.email);
        cy.get("#password").type(password);
        cy.get("#login-submit").click();
      });
    });

    cy.location("pathname").should("eq", "/home");

    cy.get("#home-create-election-link").should("be.visible").click();

    cy.location("pathname").should("include", "/createEdit");
    cy.get("#create-election-heading").should("be.visible");
  });
});
