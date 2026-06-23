const password = "S@feM0on!Kite";

//helper methods
const fillRegistrationForm = (user) => {
    cy.get("#email").type(user.email);
    cy.get("#username").type(user.username);
    cy.get("#password").type(password);
    cy.get("#confirmPassword").type(password);
};

const registerVerifyAndLogin = (user) => {
    cy.intercept("POST", "**/authentication/register").as("registerRequest");
    cy.visit("/register");
    cy.get("#register-heading").should("be.visible");

    fillRegistrationForm(user);
    cy.get("#register-submit").click();

    return cy.wait("@registerRequest", { timeout: 30000 }).then((intercept) => {
        const userId = intercept.response.body.id;

        return cy.url({ timeout: 30000 }).should("include", "/code").then(() => {
            return cy.get("#verification-heading", { timeout: 30000 }).should("be.visible").then(() => {

                return cy.getVerificationCode(userId).then((code) => {
                    cy.get("#code").type(code);
                    cy.get("#verification-submit").click();

                    cy.get("#login-heading", { timeout: 30000 }).should("be.visible");
                    cy.get("#email").type(user.email);
                    cy.get("#password").type(password);
                    cy.get("#login-submit").click();

                    cy.url({ timeout: 30000 }).should("include", "/home");
                    cy.get("#home-heading").should("be.visible");

                    // Extract token for backend requests
                    return cy.window().then((win) => {
                        const token = win.localStorage.getItem("user_token"); // Adjust key if your app uses a different one
                        if (!token) throw new Error("Token not found in localStorage");
                        return token;
                    });
                });
            });
        });
    });
};

const buildElectionPayload = (overrides = {}) => {
    const startAt = new Date(Date.now() + 3 * 1000).toISOString();
    const endAt = new Date(Date.now() + 48 * 60 * 60 * 1000).toISOString();

    return {
        title: overrides.title ?? "Real E2E Voting Test",
        description: overrides.description ?? "Testing actual backend communication",
        startAt: overrides.startAt ?? startAt,
        endAt: overrides.endAt ?? endAt,
        questions: overrides.questions ?? [
            {
                text: "Select a President",
                type: "SINGLE_CHOICE",
                minChoices: 1,
                maxChoices: 1,
                options: [{ text: "Alice" }, { text: "Bob" }, { text: "ABSTAIN" }],
            },
            {
                text: "Select Committee Members",
                type: "MULTIPLE_CHOICE",
                minChoices: 1,
                maxChoices: 2,
                options: [{ text: "Charlie" }, { text: "Diana" }, { text: "Eve" }, { text: "ABSTAIN" }],
            },
        ],
        voters: overrides.voters ?? [{ email: "e2e-voter@example.com" }],
        customMail: overrides.customMail ?? "You are invited to vote.",
        publicKey: overrides.publicKey ?? "12345678901234567890",
        transfers: overrides.transfers ?? [],
    };
};

const createElection = (token, payload) => {
    const url = Cypress.env("VITE_BACKEND_URL") || "http://localhost:8080";
    const authHeader = token.startsWith("Bearer ") ? token : `Bearer ${token}`;
    return cy.request({
        method: "POST",
        url: `${url}/api/elections`,
        headers: { Authorization: authHeader },
        body: payload,
    }).then((response) => {
        expect([200, 201]).to.include(response.status);
        return response.body.electionId;
    });
};

// test the voting process (registration + creation + voting)
describe("Voting Process", () => {
    beforeEach(() => {
        cy.clearCookies();
        cy.clearLocalStorage();
    });

    it("loads a real election, processes real cryptography, and submits the ballot successfully", () => {
        const voterEmail = `voter-${Date.now()}@example.com`;

        cy.registerAndLoginAndGetToken().then((token) => {
            const payload = buildElectionPayload({
                title: `Live Voting ${Date.now()}`,
                voters: [{ email: voterEmail }],
            });

            createElection(token, payload).then((electionId) => {

                cy.wait(12000);

                cy.getVoterFingerprint(voterEmail, electionId).then((fingerprint) => {
                    cy.clearLocalStorage();
                    cy.clearCookies();

                    cy.intercept("POST", "**/voter/validate").as("realValidate");
                    cy.intercept("POST", "**/voter/vote").as("realVote");

                    cy.visit(`/verify?fingerprint=${fingerprint}`);

                    cy.get("body", { timeout: 10000 }).should("be.visible");

                    cy.wait("@realValidate", { timeout: 15000 }).its("response.statusCode").should("eq", 200);

                    cy.contains("label", "Alice").click();
                    cy.contains("label", "Charlie").click();
                    cy.contains("label", "Diana").click();
                    cy.get("button[type='submit']").click();

                    cy.wait("@realVote", { timeout: 15000 }).its("response.statusCode").should("eq", 200);
                    cy.location("pathname", { timeout: 10000 }).should("eq", "/thank-you");
                });
            });
        });
    });
});