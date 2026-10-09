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

describe('MembershipTier e2e test', () => {
  const membershipTierPageUrl = '/membership-tier';
  let username: string;
  let password: string;
  const membershipTierSample = {
    name: 'forenenst reassuringly',
    rankOrder: 23479,
    threshold: 15325.47,
    pointMultiplier: 16670.91,
    evaluationMonths: 1975,
    isActive: false,
  };

  let membershipTier;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/membership-tiers+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/membership-tiers').as('postEntityRequest');
    cy.intercept('DELETE', '/api/membership-tiers/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (membershipTier) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/membership-tiers/${membershipTier.id}`,
      }).then(() => {
        membershipTier = undefined;
      });
    }
  });

  it('MembershipTiers menu should load MembershipTiers page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('membership-tier');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('MembershipTier').should('exist');
    cy.location('pathname').should('eq', membershipTierPageUrl);
  });

  describe('MembershipTier page', () => {
    it('should have translated page title', () => {
      cy.visit(membershipTierPageUrl);
      cy.getEntityHeading('MembershipTier').should('not.contain', 'loyaltySystemApp.membershipTier.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(membershipTierPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create MembershipTier page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${membershipTierPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('MembershipTier');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', membershipTierPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/membership-tiers',
          body: membershipTierSample,
        }).then(({ body }) => {
          membershipTier = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/membership-tiers+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [membershipTier],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(membershipTierPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details MembershipTier page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('membershipTier');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', membershipTierPageUrl);
      });

      it('edit button click should load edit MembershipTier page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('MembershipTier');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', membershipTierPageUrl);
      });

      it('edit button click should load edit MembershipTier page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('MembershipTier');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', membershipTierPageUrl);
      });

      it('last delete button click should delete instance of MembershipTier', () => {
        cy.intercept('GET', '/api/membership-tiers/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('membershipTier').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', membershipTierPageUrl);

        membershipTier = undefined;
      });
    });
  });

  describe('new MembershipTier page', () => {
    beforeEach(() => {
      cy.visit(membershipTierPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('MembershipTier');
    });

    it('should create an instance of MembershipTier', () => {
      cy.get(`[data-cy="name"]`).type('unused');
      cy.get(`[data-cy="name"]`).should('have.value', 'unused');

      cy.get(`[data-cy="rankOrder"]`).type('24466');
      cy.get(`[data-cy="rankOrder"]`).should('have.value', '24466');

      cy.get(`[data-cy="threshold"]`).type('19523.79');
      cy.get(`[data-cy="threshold"]`).should('have.value', '19523.79');

      cy.get(`[data-cy="pointMultiplier"]`).type('25468.08');
      cy.get(`[data-cy="pointMultiplier"]`).should('have.value', '25468.08');

      cy.get(`[data-cy="evaluationMonths"]`).type('23845');
      cy.get(`[data-cy="evaluationMonths"]`).should('have.value', '23845');

      cy.get(`[data-cy="benefits"]`).type('apud ick lest');
      cy.get(`[data-cy="benefits"]`).should('have.value', 'apud ick lest');

      cy.get(`[data-cy="isActive"]`).should('not.be.checked');
      cy.get(`[data-cy="isActive"]`).click();
      cy.get(`[data-cy="isActive"]`).should('be.checked');

      cy.get(`[data-cy="version"]`).type('27569');
      cy.get(`[data-cy="version"]`).should('have.value', '27569');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        membershipTier = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', membershipTierPageUrl);
    });
  });
});
