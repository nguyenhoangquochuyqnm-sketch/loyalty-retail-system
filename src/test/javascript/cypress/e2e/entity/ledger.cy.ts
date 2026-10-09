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

describe('Ledger e2e test', () => {
  const ledgerPageUrl = '/ledger';
  let username: string;
  let password: string;
  // const ledgerSample = {"entryType":"EARN","pointsDelta":10678,"createdAt":"2023-12-25T07:27:01.637Z"};

  let ledger;
  // let wallet;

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
      url: '/api/wallets',
      body: {"balanceCache":23246,"version":20693,"updatedAt":"2023-12-26T04:07:50.977Z"},
    }).then(({ body }) => {
      wallet = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/ledgers+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/ledgers').as('postEntityRequest');
    cy.intercept('DELETE', '/api/ledgers/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/wallets', {
      statusCode: 200,
      body: [wallet],
    });

    cy.intercept('GET', '/api/invoices', {
      statusCode: 200,
      body: [],
    });

    cy.intercept('GET', '/api/vouchers', {
      statusCode: 200,
      body: [],
    });

    cy.intercept('GET', '/api/ledgers', {
      statusCode: 200,
      body: [],
    });

  });
   */

  afterEach(() => {
    if (ledger) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/ledgers/${ledger.id}`,
      }).then(() => {
        ledger = undefined;
      });
    }
  });

  /* Disabled due to incompatibility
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
   */

  it('Ledgers menu should load Ledgers page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('ledger');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Ledger').should('exist');
    cy.location('pathname').should('eq', ledgerPageUrl);
  });

  describe('Ledger page', () => {
    it('should have translated page title', () => {
      cy.visit(ledgerPageUrl);
      cy.getEntityHeading('Ledger').should('not.contain', 'loyaltySystemApp.ledger.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(ledgerPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Ledger page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${ledgerPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Ledger');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/ledgers',
          body: {
            ...ledgerSample,
            wallet: wallet,
          },
        }).then(({ body }) => {
          ledger = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/ledgers+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              headers: {
                link: '<http://localhost/api/ledgers?page=0&size=20>; rel="last",<http://localhost/api/ledgers?page=0&size=20>; rel="first"',
              },
              body: [ledger],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(ledgerPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(ledgerPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details Ledger page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('ledger');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerPageUrl);
      });

      it('edit button click should load edit Ledger page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Ledger');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerPageUrl);
      });

      it('edit button click should load edit Ledger page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Ledger');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of Ledger', () => {
        cy.intercept('GET', '/api/ledgers/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('ledger').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerPageUrl);

        ledger = undefined;
      });
    });
  });

  describe('new Ledger page', () => {
    beforeEach(() => {
      cy.visit(ledgerPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Ledger');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of Ledger', () => {
      cy.get(`[data-cy="entryType"]`).select('EARN');

      cy.get(`[data-cy="pointsDelta"]`).type('31818');
      cy.get(`[data-cy="pointsDelta"]`).should('have.value', '31818');

      cy.get(`[data-cy="expiresAt"]`).type('2023-12-25T19:06');
      cy.get(`[data-cy="expiresAt"]`).blur();
      cy.get(`[data-cy="expiresAt"]`).should('have.value', '2023-12-25T19:06');

      cy.get(`[data-cy="createdAt"]`).type('2023-12-26T02:53');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-26T02:53');

      cy.get(`[data-cy="wallet"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        ledger = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', ledgerPageUrl);
    });
  });
});
