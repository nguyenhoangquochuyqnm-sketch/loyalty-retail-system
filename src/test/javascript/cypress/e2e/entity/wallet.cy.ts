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

describe('Wallet e2e test', () => {
  const walletPageUrl = '/wallet';
  let username: string;
  let password: string;
  // const walletSample = {"balanceCache":22151,"updatedAt":"2023-12-25T16:18:40.744Z"};

  let wallet;
  // let member;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/members',
      body: {"qrCode":"drat","tierChangedAt":"2023-12-25T19:19:35.885Z","createdAt":"2023-12-25T12:16:20.722Z"},
    }).then(({ body }) => {
      member = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/wallets+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/wallets').as('postEntityRequest');
    cy.intercept('DELETE', '/api/wallets/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/members', {
      statusCode: 200,
      body: [member],
    });

  });
   */

  afterEach(() => {
    if (wallet) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/wallets/${wallet.id}`,
      }).then(() => {
        wallet = undefined;
      });
    }
  });

  /* Disabled due to incompatibility
  afterEach(() => {
    if (member) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/members/${member.id}`,
      }).then(() => {
        member = undefined;
      });
    }
  });
   */

  it('Wallets menu should load Wallets page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('wallet');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Wallet').should('exist');
    cy.location('pathname').should('eq', walletPageUrl);
  });

  describe('Wallet page', () => {
    it('should have translated page title', () => {
      cy.visit(walletPageUrl);
      cy.getEntityHeading('Wallet').should('not.contain', 'loyaltySystemApp.wallet.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(walletPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Wallet page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${walletPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Wallet');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', walletPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/wallets',
          body: {
            ...walletSample,
            member: member,
          },
        }).then(({ body }) => {
          wallet = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/wallets+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [wallet],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(walletPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(walletPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details Wallet page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('wallet');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', walletPageUrl);
      });

      it('edit button click should load edit Wallet page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Wallet');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', walletPageUrl);
      });

      it('edit button click should load edit Wallet page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Wallet');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', walletPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of Wallet', () => {
        cy.intercept('GET', '/api/wallets/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('wallet').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', walletPageUrl);

        wallet = undefined;
      });
    });
  });

  describe('new Wallet page', () => {
    beforeEach(() => {
      cy.visit(walletPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Wallet');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of Wallet', () => {
      cy.get(`[data-cy="balanceCache"]`).type('20354');
      cy.get(`[data-cy="balanceCache"]`).should('have.value', '20354');

      cy.get(`[data-cy="version"]`).type('17546');
      cy.get(`[data-cy="version"]`).should('have.value', '17546');

      cy.get(`[data-cy="updatedAt"]`).type('2023-12-25T22:59');
      cy.get(`[data-cy="updatedAt"]`).blur();
      cy.get(`[data-cy="updatedAt"]`).should('have.value', '2023-12-25T22:59');

      cy.get(`[data-cy="member"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        wallet = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', walletPageUrl);
    });
  });
});
