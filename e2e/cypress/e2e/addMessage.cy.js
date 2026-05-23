context('VoteFlow app', () => {
    it('logs in and navigates to create election', () => {
        cy.visit('/');

        cy.contains('h1', 'Sign in').should('be.visible');

        cy.get('#email').type('admin@email.com');
        cy.get('#password').type('VoteFlow9!Safe');
        cy.contains('button', 'Sign in').click();

        cy.contains('h1', 'Homepage').should('be.visible');

        cy.contains('a', 'Create Election').first().click();

        cy.url().should('include', '/create');
        cy.contains('h1', 'Create Election').should('be.visible');
    });
});
