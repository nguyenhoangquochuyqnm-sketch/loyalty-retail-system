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

describe('Reward e2e test', () => {
  const rewardPageUrl = '/reward';
  let username: string;
  let password: string;
  const rewardSample = {
    name: 'knickers apostrophize qua',
    description: 'description',
    discountType: 'PERCENT',
    discountValue: 21166.21,
    pointsRequired: 31774,
    stockQuantity: 23156,
    validityDays: 9918,
    status: 'ACTIVE',
  };

  let reward;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/rewards+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/rewards').as('postEntityRequest');
    cy.intercept('DELETE', '/api/rewards/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (reward) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/rewards/${reward.id}`,
      }).then(() => {
        reward = undefined;
      });
    }
  });

  it('Rewards menu should load Rewards page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('reward');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Reward').should('exist');
    cy.location('pathname').should('eq', rewardPageUrl);
  });

  describe('Reward page', () => {
    it('should have translated page title', () => {
      cy.visit(rewardPageUrl);
      cy.getEntityHeading('Reward').should('not.contain', 'loyaltySystemApp.reward.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(rewardPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Reward page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${rewardPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Reward');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', rewardPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/rewards',
          body: rewardSample,
        }).then(({ body }) => {
          reward = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/rewards+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              headers: {
                link: '<http://localhost/api/rewards?page=0&size=20>; rel="last",<http://localhost/api/rewards?page=0&size=20>; rel="first"',
              },
              body: [reward],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(rewardPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details Reward page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('reward');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', rewardPageUrl);
      });

      it('edit button click should load edit Reward page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Reward');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', rewardPageUrl);
      });

      it('edit button click should load edit Reward page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Reward');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', rewardPageUrl);
      });

      it('last delete button click should delete instance of Reward', () => {
        cy.intercept('GET', '/api/rewards/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('reward').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', rewardPageUrl);

        reward = undefined;
      });
    });
  });

  describe('new Reward page', () => {
    beforeEach(() => {
      cy.visit(rewardPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Reward');
    });

    it('should create an instance of Reward', () => {
      cy.get(`[data-cy="name"]`).type('toward clamor');
      cy.get(`[data-cy="name"]`).should('have.value', 'toward clamor');

      cy.get(`[data-cy="description"]`).type('reward description');
      cy.get(`[data-cy="description"]`).should('have.value', 'reward description');

      cy.get(`[data-cy="discountType"]`).select('PERCENT');

      cy.get(`[data-cy="discountValue"]`).type('21114.93');
      cy.get(`[data-cy="discountValue"]`).should('have.value', '21114.93');

      cy.get(`[data-cy="minInvoiceAmount"]`).type('7389.89');
      cy.get(`[data-cy="minInvoiceAmount"]`).should('have.value', '7389.89');

      cy.get(`[data-cy="pointsRequired"]`).type('26571');
      cy.get(`[data-cy="pointsRequired"]`).should('have.value', '26571');

      cy.get(`[data-cy="stockQuantity"]`).type('32561');
      cy.get(`[data-cy="stockQuantity"]`).should('have.value', '32561');

      cy.get(`[data-cy="validityDays"]`).type('2014');
      cy.get(`[data-cy="validityDays"]`).should('have.value', '2014');

      cy.get(`[data-cy="status"]`).select('ACTIVE');

      cy.get(`[data-cy="version"]`).type('14278');
      cy.get(`[data-cy="version"]`).should('have.value', '14278');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        reward = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', rewardPageUrl);
    });
  });
});
