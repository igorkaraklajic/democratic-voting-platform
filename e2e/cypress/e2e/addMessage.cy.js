context('VoteFlow app', () => {
    it('logs in and navigates to create election', () => {
        cy.visit('/');

        cy.contains('h1', 'Anmelden').should('be.visible');

        cy.get('#email').type('admin@voteflow.com');
        cy.get('#password').type('Admin123!');
        cy.contains('button', 'Anmelden').click();

        cy.contains('h1', 'Homepage').should('be.visible');

        cy.contains('button', 'Create Election').click();

        cy.url().should('include', '/create');
        cy.contains('h1', 'Create Election').should('be.visible');
    });
});
