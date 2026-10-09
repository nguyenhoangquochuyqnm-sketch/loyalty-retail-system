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

describe('LedgerAllocation e2e test', () => {
  const ledgerAllocationPageUrl = '/ledger-allocation';
  let username: string;
  let password: string;
  const ledgerAllocationSample = { points: 12144 };

  let ledgerAllocation;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/ledger-allocations+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/ledger-allocations').as('postEntityRequest');
    cy.intercept('DELETE', '/api/ledger-allocations/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (ledgerAllocation) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/ledger-allocations/${ledgerAllocation.id}`,
      }).then(() => {
        ledgerAllocation = undefined;
      });
    }
  });

  it('LedgerAllocations menu should load LedgerAllocations page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('ledger-allocation');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('LedgerAllocation').should('exist');
    cy.location('pathname').should('eq', ledgerAllocationPageUrl);
  });

  describe('LedgerAllocation page', () => {
    it('should have translated page title', () => {
      cy.visit(ledgerAllocationPageUrl);
      cy.getEntityHeading('LedgerAllocation').should('not.contain', 'loyaltySystemApp.ledgerAllocation.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(ledgerAllocationPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create LedgerAllocation page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${ledgerAllocationPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('LedgerAllocation');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerAllocationPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/ledger-allocations',
          body: ledgerAllocationSample,
        }).then(({ body }) => {
          ledgerAllocation = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/ledger-allocations+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [ledgerAllocation],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(ledgerAllocationPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details LedgerAllocation page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('ledgerAllocation');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerAllocationPageUrl);
      });

      it('edit button click should load edit LedgerAllocation page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('LedgerAllocation');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerAllocationPageUrl);
      });

      it('edit button click should load edit LedgerAllocation page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('LedgerAllocation');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerAllocationPageUrl);
      });

      it('last delete button click should delete instance of LedgerAllocation', () => {
        cy.intercept('GET', '/api/ledger-allocations/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('ledgerAllocation').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', ledgerAllocationPageUrl);

        ledgerAllocation = undefined;
      });
    });
  });

  describe('new LedgerAllocation page', () => {
    beforeEach(() => {
      cy.visit(ledgerAllocationPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('LedgerAllocation');
    });

    it('should create an instance of LedgerAllocation', () => {
      cy.get(`[data-cy="points"]`).type('2356');
      cy.get(`[data-cy="points"]`).should('have.value', '2356');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        ledgerAllocation = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', ledgerAllocationPageUrl);
    });
  });
});
