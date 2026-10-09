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

describe('OtpVerification e2e test', () => {
  const otpVerificationPageUrl = '/otp-verification';
  let username: string;
  let password: string;
  const otpVerificationSample = {
    email: 'Curtis_Feil@yahoo.com',
    name: 'diligent charm separately',
    passwordHash: 'save incidentally',
    otpHash: 'stiffen',
    attempts: 23985,
    expiresAt: '2023-12-25T08:47:30.647Z',
  };

  let otpVerification;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/otp-verifications+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/otp-verifications').as('postEntityRequest');
    cy.intercept('DELETE', '/api/otp-verifications/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (otpVerification) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/otp-verifications/${otpVerification.id}`,
      }).then(() => {
        otpVerification = undefined;
      });
    }
  });

  it('OtpVerifications menu should load OtpVerifications page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('otp-verification');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('OtpVerification').should('exist');
    cy.location('pathname').should('eq', otpVerificationPageUrl);
  });

  describe('OtpVerification page', () => {
    it('should have translated page title', () => {
      cy.visit(otpVerificationPageUrl);
      cy.getEntityHeading('OtpVerification').should('not.contain', 'loyaltySystemApp.otpVerification.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(otpVerificationPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create OtpVerification page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${otpVerificationPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('OtpVerification');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', otpVerificationPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/otp-verifications',
          body: otpVerificationSample,
        }).then(({ body }) => {
          otpVerification = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/otp-verifications+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [otpVerification],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(otpVerificationPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details OtpVerification page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('otpVerification');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', otpVerificationPageUrl);
      });

      it('edit button click should load edit OtpVerification page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('OtpVerification');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', otpVerificationPageUrl);
      });

      it('edit button click should load edit OtpVerification page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('OtpVerification');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', otpVerificationPageUrl);
      });

      it('last delete button click should delete instance of OtpVerification', () => {
        cy.intercept('GET', '/api/otp-verifications/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('otpVerification').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', otpVerificationPageUrl);

        otpVerification = undefined;
      });
    });
  });

  describe('new OtpVerification page', () => {
    beforeEach(() => {
      cy.visit(otpVerificationPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('OtpVerification');
    });

    it('should create an instance of OtpVerification', () => {
      cy.get(`[data-cy="email"]`).type('Nick.Wunsch9@hotmail.com');
      cy.get(`[data-cy="email"]`).should('have.value', 'Nick.Wunsch9@hotmail.com');

      cy.get(`[data-cy="name"]`).type('aha');
      cy.get(`[data-cy="name"]`).should('have.value', 'aha');

      cy.get(`[data-cy="passwordHash"]`).type('millet till');
      cy.get(`[data-cy="passwordHash"]`).should('have.value', 'millet till');

      cy.get(`[data-cy="otpHash"]`).type('jacket incidentally considering');
      cy.get(`[data-cy="otpHash"]`).should('have.value', 'jacket incidentally considering');

      cy.get(`[data-cy="attempts"]`).type('15860');
      cy.get(`[data-cy="attempts"]`).should('have.value', '15860');

      cy.get(`[data-cy="expiresAt"]`).type('2023-12-25T22:31');
      cy.get(`[data-cy="expiresAt"]`).blur();
      cy.get(`[data-cy="expiresAt"]`).should('have.value', '2023-12-25T22:31');

      cy.get(`[data-cy="consumedAt"]`).type('2023-12-25T06:42');
      cy.get(`[data-cy="consumedAt"]`).blur();
      cy.get(`[data-cy="consumedAt"]`).should('have.value', '2023-12-25T06:42');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        otpVerification = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', otpVerificationPageUrl);
    });
  });
});
