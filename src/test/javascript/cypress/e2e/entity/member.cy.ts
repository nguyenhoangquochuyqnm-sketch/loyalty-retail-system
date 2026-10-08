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

describe('Member e2e test', () => {
  const memberPageUrl = '/member';
  let username: string;
  let password: string;
  const memberSample = { qrCode: 'yowza', createdAt: '2023-12-25T07:55:20.427Z' };

  let member;
  let userAccount;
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
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/user-accounts',
      body: {
        email: 'Eloy_Gusikowski98@hotmail.com',
        passwordHash: 'consequently but',
        name: 'however nutritious up',
        role: 'STORE_MANAGER',
        status: 'ACTIVE',
        emailVerified: true,
        createdAt: '2023-12-25T09:42:07.107Z',
      },
    }).then(({ body }) => {
      userAccount = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/membership-tiers',
      body: {
        name: 'yum up up',
        rankOrder: 2382,
        threshold: 31253.66,
        pointMultiplier: 29053.57,
        evaluationMonths: 10920,
        benefits: 'if hose chilly',
        isActive: false,
        version: 29669,
      },
    }).then(({ body }) => {
      membershipTier = body;
    });
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/members+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/members').as('postEntityRequest');
    cy.intercept('DELETE', '/api/members/*').as('deleteEntityRequest');
  });

  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/user-accounts', {
      statusCode: 200,
      body: [userAccount],
    });

    cy.intercept('GET', '/api/membership-tiers', {
      statusCode: 200,
      body: [membershipTier],
    });

    cy.intercept('GET', '/api/wallets', {
      statusCode: 200,
      body: [],
    });
  });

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

  afterEach(() => {
    if (userAccount) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/user-accounts/${userAccount.id}`,
      }).then(() => {
        userAccount = undefined;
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

  it('Members menu should load Members page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('member');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Member').should('exist');
    cy.location('pathname').should('eq', memberPageUrl);
  });

  describe('Member page', () => {
    it('should have translated page title', () => {
      cy.visit(memberPageUrl);
      cy.getEntityHeading('Member').should('not.contain', 'loyaltySystemApp.member.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(memberPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Member page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${memberPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Member');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', memberPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/members',
          body: {
            ...memberSample,
            user: userAccount,
            tier: membershipTier,
          },
        }).then(({ body }) => {
          member = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/members+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [member],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(memberPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details Member page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('member');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', memberPageUrl);
      });

      it('edit button click should load edit Member page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Member');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', memberPageUrl);
      });

      it('edit button click should load edit Member page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Member');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', memberPageUrl);
      });

      it('last delete button click should delete instance of Member', () => {
        cy.intercept('GET', '/api/members/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('member').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', memberPageUrl);

        member = undefined;
      });
    });
  });

  describe('new Member page', () => {
    beforeEach(() => {
      cy.visit(memberPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Member');
    });

    it('should create an instance of Member', () => {
      cy.get(`[data-cy="qrCode"]`).type('deform');
      cy.get(`[data-cy="qrCode"]`).should('have.value', 'deform');

      cy.get(`[data-cy="tierChangedAt"]`).type('2023-12-25T18:08');
      cy.get(`[data-cy="tierChangedAt"]`).blur();
      cy.get(`[data-cy="tierChangedAt"]`).should('have.value', '2023-12-25T18:08');

      cy.get(`[data-cy="createdAt"]`).type('2023-12-25T13:59');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-25T13:59');

      cy.get(`[data-cy="user"]`).select(1);
      cy.get(`[data-cy="tier"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        member = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', memberPageUrl);
    });
  });
});
