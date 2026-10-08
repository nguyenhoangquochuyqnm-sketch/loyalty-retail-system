import {
  entityConfirmDeleteButtonSelector,
  entityCreateButtonSelector,
  entityCreateCancelButtonSelector,
  entityCreateSaveButtonSelector,
  entityDeleteButtonSelector,
  entityDetailsBackButtonSelector,
  entityDetailsButtonSelector,
  entityEditButtonSelector,
  entityTableSelector,
} from '../../support/entity';

describe('UserAccount e2e test', () => {
  const userAccountPageUrl = '/user-account';
  let username: string;
  let password: string;
  const userAccountSample = {
    email: 'Kelvin91@yahoo.com',
    passwordHash: 'executor swine meh',
    name: 'unless',
    role: 'CUSTOMER',
    status: 'ACTIVE',
    emailVerified: true,
    createdAt: '2023-12-26T00:00:24.471Z',
  };

  let userAccount;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/user-accounts+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/user-accounts').as('postEntityRequest');
    cy.intercept('DELETE', '/api/user-accounts/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (userAccount) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/user-accounts/${userAccount.id}`,
      }).then(() => {
        userAccount = undefined;
      });
    }
  });

  it('UserAccounts menu should load UserAccounts page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('user-account');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('UserAccount').should('exist');
    cy.location('pathname').should('eq', userAccountPageUrl);
  });

  describe('UserAccount page', () => {
    it('should have translated page title', () => {
      cy.visit(userAccountPageUrl);
      cy.getEntityHeading('UserAccount').should('not.contain', 'loyaltySystemApp.userAccount.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(userAccountPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create UserAccount page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${userAccountPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('UserAccount');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', userAccountPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/user-accounts',
          body: userAccountSample,
        }).then(({ body }) => {
          userAccount = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/user-accounts+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [userAccount],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(userAccountPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details UserAccount page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('userAccount');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', userAccountPageUrl);
      });

      it('edit button click should load edit UserAccount page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('UserAccount');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', userAccountPageUrl);
      });

      it('edit button click should load edit UserAccount page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('UserAccount');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', userAccountPageUrl);
      });

      it('last delete button click should delete instance of UserAccount', () => {
        cy.intercept('GET', '/api/user-accounts/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('userAccount').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', userAccountPageUrl);

        userAccount = undefined;
      });
    });
  });

  describe('new UserAccount page', () => {
    beforeEach(() => {
      cy.visit(userAccountPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('UserAccount');
    });

    it('should create an instance of UserAccount', () => {
      cy.get(`[data-cy="email"]`).type('Earlene_Mosciski@hotmail.com');
      cy.get(`[data-cy="email"]`).should('have.value', 'Earlene_Mosciski@hotmail.com');

      cy.get(`[data-cy="passwordHash"]`).type('briefly');
      cy.get(`[data-cy="passwordHash"]`).should('have.value', 'briefly');

      cy.get(`[data-cy="name"]`).type('idealistic although gulp');
      cy.get(`[data-cy="name"]`).should('have.value', 'idealistic although gulp');

      cy.get(`[data-cy="role"]`).select('STORE_MANAGER');

      cy.get(`[data-cy="status"]`).select('LOCKED');

      cy.get(`[data-cy="emailVerified"]`).should('not.be.checked');
      cy.get(`[data-cy="emailVerified"]`).click();
      cy.get(`[data-cy="emailVerified"]`).should('be.checked');

      cy.get(`[data-cy="createdAt"]`).type('2023-12-25T12:44');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-25T12:44');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        userAccount = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', userAccountPageUrl);
    });
  });
});
