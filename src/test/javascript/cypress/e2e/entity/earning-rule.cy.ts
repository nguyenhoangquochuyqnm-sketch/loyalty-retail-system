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

describe('EarningRule e2e test', () => {
  const earningRulePageUrl = '/earning-rule';
  let username: string;
  let password: string;
  const earningRuleSample = { name: 'neatly', amountPerPoint: 25541.84, status: 'INACTIVE' };

  let earningRule;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/earning-rules+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/earning-rules').as('postEntityRequest');
    cy.intercept('DELETE', '/api/earning-rules/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (earningRule) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/earning-rules/${earningRule.id}`,
      }).then(() => {
        earningRule = undefined;
      });
    }
  });

  it('EarningRules menu should load EarningRules page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('earning-rule');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('EarningRule').should('exist');
    cy.location('pathname').should('eq', earningRulePageUrl);
  });

  describe('EarningRule page', () => {
    it('should have translated page title', () => {
      cy.visit(earningRulePageUrl);
      cy.getEntityHeading('EarningRule').should('not.contain', 'loyaltySystemApp.earningRule.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(earningRulePageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create EarningRule page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${earningRulePageUrl}/new`);
        cy.getEntityCreateUpdateHeading('EarningRule');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', earningRulePageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/earning-rules',
          body: earningRuleSample,
        }).then(({ body }) => {
          earningRule = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/earning-rules+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              headers: {
                link: '<http://localhost/api/earning-rules?page=0&size=20>; rel="last",<http://localhost/api/earning-rules?page=0&size=20>; rel="first"',
              },
              body: [earningRule],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(earningRulePageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details EarningRule page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('earningRule');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', earningRulePageUrl);
      });

      it('edit button click should load edit EarningRule page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('EarningRule');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', earningRulePageUrl);
      });

      it('edit button click should load edit EarningRule page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('EarningRule');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', earningRulePageUrl);
      });

      it('last delete button click should delete instance of EarningRule', () => {
        cy.intercept('GET', '/api/earning-rules/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('earningRule').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', earningRulePageUrl);

        earningRule = undefined;
      });
    });
  });

  describe('new EarningRule page', () => {
    beforeEach(() => {
      cy.visit(earningRulePageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('EarningRule');
    });

    it('should create an instance of EarningRule', () => {
      cy.get(`[data-cy="name"]`).type('question pish yuck');
      cy.get(`[data-cy="name"]`).should('have.value', 'question pish yuck');

      cy.get(`[data-cy="amountPerPoint"]`).type('23158.89');
      cy.get(`[data-cy="amountPerPoint"]`).should('have.value', '23158.89');

      cy.get(`[data-cy="timeFrom"]`).type('06:48:00');
      cy.get(`[data-cy="timeFrom"]`).invoke('val').should('match', new RegExp('06:48:00'));

      cy.get(`[data-cy="timeTo"]`).type('01:41:00');
      cy.get(`[data-cy="timeTo"]`).invoke('val').should('match', new RegExp('01:41:00'));

      cy.get(`[data-cy="validFrom"]`).type('2023-12-25');
      cy.get(`[data-cy="validFrom"]`).blur();
      cy.get(`[data-cy="validFrom"]`).should('have.value', '2023-12-25');

      cy.get(`[data-cy="validTo"]`).type('2023-12-26');
      cy.get(`[data-cy="validTo"]`).blur();
      cy.get(`[data-cy="validTo"]`).should('have.value', '2023-12-26');

      cy.get(`[data-cy="status"]`).select('INACTIVE');

      cy.get(`[data-cy="version"]`).type('11646');
      cy.get(`[data-cy="version"]`).should('have.value', '11646');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        earningRule = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', earningRulePageUrl);
    });
  });
});
