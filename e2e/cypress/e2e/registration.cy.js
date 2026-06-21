context("User Registration & Verification Flow", () => {
  const password = "S@feM0on!Kite";

  const createUser = (prefix) => {
    const suffix = `${Date.now()}${Math.floor(Math.random() * 1000)}`;

    return {
      email: `${prefix}-${suffix}@example.com`,
      username: `${prefix}${suffix}`.slice(0, 20),
    };
  };

  const fillRegistrationForm = (user) => {
    cy.get("#email").type(user.email);
    cy.get("#username").type(user.username);
    cy.get("#password").type(password);
    cy.get("#confirmPassword").type(password);
  };

  const registerAndCaptureUserId = (user) => {
    cy.intercept("POST", "**/authentication/register").as("registerRequest");
    cy.visit("/register");
    cy.get("#register-heading").should("be.visible");
    fillRegistrationForm(user);
    cy.get("#register-submit").click();
    return cy.wait("@registerRequest", { timeout: 30000 }).then((intercept) => {
      const userId = intercept.response.body.id;

      return cy
        .url({ timeout: 30000 })
        .should("include", "/code")
        .then(() => {
          return cy
            .get("#verification-heading", { timeout: 30000 })
            .should("be.visible")
            .then(() => userId);
        });
    });
  };

  beforeEach(() => {
    cy.clearCookies();
    cy.clearLocalStorage();
  });

  it("registers a new user and shows the verification page", () => {
    const user = createUser("reg");

    cy.visit("/register");
    cy.get("#register-heading").should("be.visible");
    fillRegistrationForm(user);
    cy.get("#register-submit").click();

    cy.url({ timeout: 30000 }).should("include", "/code");
    cy.get("#verification-heading", { timeout: 30000 }).should("be.visible");
    cy.get("#code").should("be.visible");
  });

  it("verifies a new account with the code from the test endpoint", () => {
    const user = createUser("verify");

    registerAndCaptureUserId(user).then((userId) => {
      cy.getVerificationCode(userId).then((code) => {
        cy.get("#code").type(code);
        cy.get("#verification-submit").click();

        cy.get("#login-heading").should("be.visible");
      });
    });
  });

  it("allows logging in after verification", () => {
    const user = createUser("login");

    registerAndCaptureUserId(user).then((userId) => {
      cy.getVerificationCode(userId).then((code) => {
        cy.get("#code").type(code);
        cy.get("#verification-submit").click();

        cy.get("#login-heading").should("be.visible");
        cy.get("#email").type(user.email);
        cy.get("#password").type(password);
        cy.get("#login-submit").click();

        cy.url().should("include", "/home");
        cy.get("#home-heading").should("be.visible");
      });
    });
  });

  it("shows an error when logging in before verification", () => {
    const user = createUser("unv");

    cy.visit("/register");
    fillRegistrationForm(user);
    cy.get("#register-submit").click();

    cy.get("#verification-heading", { timeout: 30000 }).should("be.visible");
    cy.visit("/");
    cy.get("#login-heading").should("be.visible");
    cy.get("#email").type(user.email);
    cy.get("#password").type(password);
    cy.get("#login-submit").click();

    cy.get("#login-error").should("be.visible");
  });

  it("shows validation errors for mismatched passwords", () => {
    const user = createUser("mismatch");

    cy.visit("/register");
    cy.get("#register-heading").should("be.visible");
    cy.get("#email").type(user.email);
    cy.get("#username").type(user.username);
    cy.get("#password").type(password);
    cy.get("#confirmPassword").type("DifferentPassword123!");

    cy.get("#register-submit").click();

    cy.get("#register-error").should("be.visible");
    cy.get("#register-heading").should("be.visible");
  });

  it("allows returning from the verification page to the login page", () => {
    const user = createUser("back");

    cy.visit("/register");
    fillRegistrationForm(user);
    cy.get("#register-submit").click();

    cy.get("#verification-back-link", { timeout: 30000 }).click();

    cy.get("#login-heading").should("be.visible");
  });
});
