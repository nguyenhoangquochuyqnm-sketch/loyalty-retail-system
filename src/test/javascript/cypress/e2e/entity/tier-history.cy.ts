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

describe('TierHistory e2e test', () => {
  const tierHistoryPageUrl = '/tier-history';
  let username: string;
  let password: string;
  // const tierHistorySample = {"reason":"UPGRADE","periodSpending":14468.55,"changedAt":"2023-12-26T04:36:17.894Z"};

  let tierHistory;
  // let member;
  // let membershipTier;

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
      body: {"qrCode":"scotch minus","tierChangedAt":"2023-12-26T00:27:23.258Z","createdAt":"2023-12-25T20:31:56.855Z"},
    }).then(({ body }) => {
      member = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/membership-tiers',
      body: {"name":"judgementally beneath whoever","rankOrder":6674,"threshold":84.13,"pointMultiplier":32657.75,"evaluationMonths":24785,"benefits":"boohoo er","isActive":true,"version":23889},
    }).then(({ body }) => {
      membershipTier = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/tier-histories+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/tier-histories').as('postEntityRequest');
    cy.intercept('DELETE', '/api/tier-histories/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/members', {
      statusCode: 200,
      body: [member],
    });

    cy.intercept('GET', '/api/membership-tiers', {
      statusCode: 200,
      body: [membershipTier],
    });

  });
   */

  afterEach(() => {
    if (tierHistory) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/tier-histories/${tierHistory.id}`,
      }).then(() => {
        tierHistory = undefined;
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
    if (membershipTier) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/membership-tiers/${membershipTier.id}`,
      }).then(() => {
        membershipTier = undefined;
      });
    }
  });
   */

  it('TierHistories menu should load TierHistories page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('tier-history');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('TierHistory').should('exist');
    cy.location('pathname').should('eq', tierHistoryPageUrl);
  });

  describe('TierHistory page', () => {
    it('should have translated page title', () => {
      cy.visit(tierHistoryPageUrl);
      cy.getEntityHeading('TierHistory').should('not.contain', 'loyaltySystemApp.tierHistory.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(tierHistoryPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create TierHistory page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${tierHistoryPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('TierHistory');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', tierHistoryPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/tier-histories',
          body: {
            ...tierHistorySample,
            member: member,
            toTier: membershipTier,
          },
        }).then(({ body }) => {
          tierHistory = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/tier-histories+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [tierHistory],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(tierHistoryPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(tierHistoryPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details TierHistory page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('tierHistory');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', tierHistoryPageUrl);
      });

      it('edit button click should load edit TierHistory page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('TierHistory');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', tierHistoryPageUrl);
      });

      it('edit button click should load edit TierHistory page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('TierHistory');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', tierHistoryPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of TierHistory', () => {
        cy.intercept('GET', '/api/tier-histories/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('tierHistory').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', tierHistoryPageUrl);

        tierHistory = undefined;
      });
    });
  });

  describe('new TierHistory page', () => {
    beforeEach(() => {
      cy.visit(tierHistoryPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('TierHistory');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of TierHistory', () => {
      cy.get(`[data-cy="reason"]`).select('UPGRADE');

      cy.get(`[data-cy="periodSpending"]`).type('21548.66');
      cy.get(`[data-cy="periodSpending"]`).should('have.value', '21548.66');

      cy.get(`[data-cy="changedAt"]`).type('2023-12-25T10:51');
      cy.get(`[data-cy="changedAt"]`).blur();
      cy.get(`[data-cy="changedAt"]`).should('have.value', '2023-12-25T10:51');

      cy.get(`[data-cy="member"]`).select(1);
      cy.get(`[data-cy="toTier"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        tierHistory = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', tierHistoryPageUrl);
    });
  });
});
