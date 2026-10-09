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

describe('IdempotencyKey e2e test', () => {
  const idempotencyKeyPageUrl = '/idempotency-key';
  let username: string;
  let password: string;
  // const idempotencyKeySample = {"idKey":"upwardly mostly","createdAt":"2023-12-26T01:01:01.407Z","expiresAt":"2023-12-26T04:51:52.590Z"};

  let idempotencyKey;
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
      body: {"qrCode":"blah splurge","tierChangedAt":"2023-12-25T15:35:34.480Z","createdAt":"2023-12-25T15:01:05.317Z"},
    }).then(({ body }) => {
      member = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/idempotency-keys+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/idempotency-keys').as('postEntityRequest');
    cy.intercept('DELETE', '/api/idempotency-keys/*').as('deleteEntityRequest');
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
    if (idempotencyKey) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/idempotency-keys/${idempotencyKey.id}`,
      }).then(() => {
        idempotencyKey = undefined;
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

  it('IdempotencyKeys menu should load IdempotencyKeys page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('idempotency-key');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('IdempotencyKey').should('exist');
    cy.location('pathname').should('eq', idempotencyKeyPageUrl);
  });

  describe('IdempotencyKey page', () => {
    it('should have translated page title', () => {
      cy.visit(idempotencyKeyPageUrl);
      cy.getEntityHeading('IdempotencyKey').should('not.contain', 'loyaltySystemApp.idempotencyKey.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(idempotencyKeyPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create IdempotencyKey page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${idempotencyKeyPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('IdempotencyKey');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', idempotencyKeyPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/idempotency-keys',
          body: {
            ...idempotencyKeySample,
            member: member,
          },
        }).then(({ body }) => {
          idempotencyKey = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/idempotency-keys+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [idempotencyKey],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(idempotencyKeyPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(idempotencyKeyPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details IdempotencyKey page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('idempotencyKey');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', idempotencyKeyPageUrl);
      });

      it('edit button click should load edit IdempotencyKey page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('IdempotencyKey');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', idempotencyKeyPageUrl);
      });

      it('edit button click should load edit IdempotencyKey page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('IdempotencyKey');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', idempotencyKeyPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of IdempotencyKey', () => {
        cy.intercept('GET', '/api/idempotency-keys/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('idempotencyKey').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', idempotencyKeyPageUrl);

        idempotencyKey = undefined;
      });
    });
  });

  describe('new IdempotencyKey page', () => {
    beforeEach(() => {
      cy.visit(idempotencyKeyPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('IdempotencyKey');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of IdempotencyKey', () => {
      cy.get(`[data-cy="idKey"]`).type('outside duh');
      cy.get(`[data-cy="idKey"]`).should('have.value', 'outside duh');

      cy.get(`[data-cy="responseSnapshot"]`).type('../fake-data/blob/hipster.txt');
      cy.get(`[data-cy="responseSnapshot"]`).invoke('val').should('match', new RegExp('../fake-data/blob/hipster.txt'));

      cy.get(`[data-cy="createdAt"]`).type('2023-12-25T16:02');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-25T16:02');

      cy.get(`[data-cy="expiresAt"]`).type('2023-12-26T03:33');
      cy.get(`[data-cy="expiresAt"]`).blur();
      cy.get(`[data-cy="expiresAt"]`).should('have.value', '2023-12-26T03:33');

      cy.get(`[data-cy="member"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        idempotencyKey = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', idempotencyKeyPageUrl);
    });
  });
});
