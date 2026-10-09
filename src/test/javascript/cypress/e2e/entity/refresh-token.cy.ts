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

describe('RefreshToken e2e test', () => {
  const refreshTokenPageUrl = '/refresh-token';
  let username: string;
  let password: string;
  const refreshTokenSample = { tokenHash: 'er', expiresAt: '2023-12-25T16:17:26.777Z' };

  let refreshToken;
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
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/user-accounts',
      body: {
        email: 'Homer.Rice64@hotmail.com',
        passwordHash: 'remand',
        name: 'aw swing',
        role: 'ADMIN',
        status: 'ACTIVE',
        emailVerified: true,
        createdAt: '2023-12-25T11:15:12.965Z',
      },
    }).then(({ body }) => {
      userAccount = body;
    });
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/refresh-tokens+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/refresh-tokens').as('postEntityRequest');
    cy.intercept('DELETE', '/api/refresh-tokens/*').as('deleteEntityRequest');
  });

  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/user-accounts', {
      statusCode: 200,
      body: [userAccount],
    });
  });

  afterEach(() => {
    if (refreshToken) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/refresh-tokens/${refreshToken.id}`,
      }).then(() => {
        refreshToken = undefined;
      });
    }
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

  it('RefreshTokens menu should load RefreshTokens page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('refresh-token');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('RefreshToken').should('exist');
    cy.location('pathname').should('eq', refreshTokenPageUrl);
  });

  describe('RefreshToken page', () => {
    it('should have translated page title', () => {
      cy.visit(refreshTokenPageUrl);
      cy.getEntityHeading('RefreshToken').should('not.contain', 'loyaltySystemApp.refreshToken.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(refreshTokenPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create RefreshToken page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${refreshTokenPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('RefreshToken');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', refreshTokenPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/refresh-tokens',
          body: {
            ...refreshTokenSample,
            user: userAccount,
          },
        }).then(({ body }) => {
          refreshToken = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/refresh-tokens+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [refreshToken],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(refreshTokenPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details RefreshToken page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('refreshToken');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', refreshTokenPageUrl);
      });

      it('edit button click should load edit RefreshToken page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('RefreshToken');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', refreshTokenPageUrl);
      });

      it('edit button click should load edit RefreshToken page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('RefreshToken');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', refreshTokenPageUrl);
      });

      it('last delete button click should delete instance of RefreshToken', () => {
        cy.intercept('GET', '/api/refresh-tokens/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('refreshToken').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', refreshTokenPageUrl);

        refreshToken = undefined;
      });
    });
  });

  describe('new RefreshToken page', () => {
    beforeEach(() => {
      cy.visit(refreshTokenPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('RefreshToken');
    });

    it('should create an instance of RefreshToken', () => {
      cy.get(`[data-cy="tokenHash"]`).type('part defendant');
      cy.get(`[data-cy="tokenHash"]`).should('have.value', 'part defendant');

      cy.get(`[data-cy="expiresAt"]`).type('2023-12-26T01:42');
      cy.get(`[data-cy="expiresAt"]`).blur();
      cy.get(`[data-cy="expiresAt"]`).should('have.value', '2023-12-26T01:42');

      cy.get(`[data-cy="revokedAt"]`).type('2023-12-26T00:44');
      cy.get(`[data-cy="revokedAt"]`).blur();
      cy.get(`[data-cy="revokedAt"]`).should('have.value', '2023-12-26T00:44');

      cy.get(`[data-cy="user"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        refreshToken = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', refreshTokenPageUrl);
    });
  });
});
