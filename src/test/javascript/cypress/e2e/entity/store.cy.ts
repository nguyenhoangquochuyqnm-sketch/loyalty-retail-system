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

describe('Store e2e test', () => {
  const storePageUrl = '/store';
  let username: string;
  let password: string;
  const storeSample = { name: 'shaft quash for', status: 'ACTIVE', createdAt: '2023-12-25T21:00:11.724Z' };

  let store;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/stores+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/stores').as('postEntityRequest');
    cy.intercept('DELETE', '/api/stores/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (store) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/stores/${store.id}`,
      }).then(() => {
        store = undefined;
      });
    }
  });

  it('Stores menu should load Stores page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('store');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Store').should('exist');
    cy.location('pathname').should('eq', storePageUrl);
  });

  describe('Store page', () => {
    it('should have translated page title', () => {
      cy.visit(storePageUrl);
      cy.getEntityHeading('Store').should('not.contain', 'loyaltySystemApp.store.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(storePageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Store page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${storePageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Store');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', storePageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/stores',
          body: storeSample,
        }).then(({ body }) => {
          store = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/stores+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [store],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(storePageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details Store page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('store');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', storePageUrl);
      });

      it('edit button click should load edit Store page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Store');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', storePageUrl);
      });

      it('edit button click should load edit Store page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Store');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', storePageUrl);
      });

      it('last delete button click should delete instance of Store', () => {
        cy.intercept('GET', '/api/stores/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('store').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', storePageUrl);

        store = undefined;
      });
    });
  });

  describe('new Store page', () => {
    beforeEach(() => {
      cy.visit(storePageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Store');
    });

    it('should create an instance of Store', () => {
      cy.get(`[data-cy="name"]`).type('throughout blond');
      cy.get(`[data-cy="name"]`).should('have.value', 'throughout blond');

      cy.get(`[data-cy="address"]`).type('accompany about');
      cy.get(`[data-cy="address"]`).should('have.value', 'accompany about');

      cy.get(`[data-cy="phone"]`).type('1-395-831-4331 x569');
      cy.get(`[data-cy="phone"]`).should('have.value', '1-395-831-4331 x569');

      cy.get(`[data-cy="status"]`).select('INACTIVE');

      cy.get(`[data-cy="createdAt"]`).type('2023-12-25T16:14');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-25T16:14');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        store = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', storePageUrl);
    });
  });
});
