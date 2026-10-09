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

describe('Voucher e2e test', () => {
  const voucherPageUrl = '/voucher';
  let username: string;
  let password: string;
  // const voucherSample = {"code":"b7806188-ec91-4181-b4f2-dd3d293d0f91","discountType":"FIXED","discountValue":3304.41,"status":"EXPIRED","issuedAt":"2023-12-25T08:11:51.380Z","expiryDate":"2023-12-25T22:45:27.697Z"};

  let voucher;
  // let reward;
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
      url: '/api/rewards',
      body: {"name":"derby and powerfully","discountType":"PERCENT","discountValue":30173.46,"minInvoiceAmount":5012.43,"pointsRequired":6945,"stockQuantity":20140,"validityDays":29517,"status":"INACTIVE","version":26409},
    }).then(({ body }) => {
      reward = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/members',
      body: {"qrCode":"always violin","tierChangedAt":"2023-12-26T03:35:23.879Z","createdAt":"2023-12-25T07:25:23.193Z"},
    }).then(({ body }) => {
      member = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/vouchers+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/vouchers').as('postEntityRequest');
    cy.intercept('DELETE', '/api/vouchers/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/rewards', {
      statusCode: 200,
      body: [reward],
    });

    cy.intercept('GET', '/api/members', {
      statusCode: 200,
      body: [member],
    });

    cy.intercept('GET', '/api/invoices', {
      statusCode: 200,
      body: [],
    });

    cy.intercept('GET', '/api/user-accounts', {
      statusCode: 200,
      body: [],
    });

  });
   */

  afterEach(() => {
    if (voucher) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/vouchers/${voucher.id}`,
      }).then(() => {
        voucher = undefined;
      });
    }
  });

  /* Disabled due to incompatibility
  afterEach(() => {
    if (reward) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/rewards/${reward.id}`,
      }).then(() => {
        reward = undefined;
      });
    }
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

  it('Vouchers menu should load Vouchers page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('voucher');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Voucher').should('exist');
    cy.location('pathname').should('eq', voucherPageUrl);
  });

  describe('Voucher page', () => {
    it('should have translated page title', () => {
      cy.visit(voucherPageUrl);
      cy.getEntityHeading('Voucher').should('not.contain', 'loyaltySystemApp.voucher.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(voucherPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Voucher page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${voucherPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Voucher');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', voucherPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/vouchers',
          body: {
            ...voucherSample,
            reward: reward,
            member: member,
          },
        }).then(({ body }) => {
          voucher = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/vouchers+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              headers: {
                link: '<http://localhost/api/vouchers?page=0&size=20>; rel="last",<http://localhost/api/vouchers?page=0&size=20>; rel="first"',
              },
              body: [voucher],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(voucherPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(voucherPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details Voucher page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('voucher');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', voucherPageUrl);
      });

      it('edit button click should load edit Voucher page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Voucher');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', voucherPageUrl);
      });

      it('edit button click should load edit Voucher page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Voucher');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', voucherPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of Voucher', () => {
        cy.intercept('GET', '/api/vouchers/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('voucher').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', voucherPageUrl);

        voucher = undefined;
      });
    });
  });

  describe('new Voucher page', () => {
    beforeEach(() => {
      cy.visit(voucherPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Voucher');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of Voucher', () => {
      cy.get(`[data-cy="code"]`).type('8eb39b51-77dd-4bf1-af1a-49e47a308fd0');
      cy.get(`[data-cy="code"]`).invoke('val').should('match', new RegExp('8eb39b51-77dd-4bf1-af1a-49e47a308fd0'));

      cy.get(`[data-cy="discountType"]`).select('FIXED');

      cy.get(`[data-cy="discountValue"]`).type('9476.44');
      cy.get(`[data-cy="discountValue"]`).should('have.value', '9476.44');

      cy.get(`[data-cy="minInvoiceAmount"]`).type('30638.06');
      cy.get(`[data-cy="minInvoiceAmount"]`).should('have.value', '30638.06');

      cy.get(`[data-cy="status"]`).select('EXPIRED');

      cy.get(`[data-cy="issuedAt"]`).type('2023-12-26T04:16');
      cy.get(`[data-cy="issuedAt"]`).blur();
      cy.get(`[data-cy="issuedAt"]`).should('have.value', '2023-12-26T04:16');

      cy.get(`[data-cy="expiryDate"]`).type('2023-12-25T20:52');
      cy.get(`[data-cy="expiryDate"]`).blur();
      cy.get(`[data-cy="expiryDate"]`).should('have.value', '2023-12-25T20:52');

      cy.get(`[data-cy="idempotencyKey"]`).type('consequently');
      cy.get(`[data-cy="idempotencyKey"]`).should('have.value', 'consequently');

      cy.get(`[data-cy="lockedAt"]`).type('2023-12-25T15:48');
      cy.get(`[data-cy="lockedAt"]`).blur();
      cy.get(`[data-cy="lockedAt"]`).should('have.value', '2023-12-25T15:48');

      cy.get(`[data-cy="lockExpiresAt"]`).type('2023-12-25T07:06');
      cy.get(`[data-cy="lockExpiresAt"]`).blur();
      cy.get(`[data-cy="lockExpiresAt"]`).should('have.value', '2023-12-25T07:06');

      cy.get(`[data-cy="usedAt"]`).type('2023-12-25T20:18');
      cy.get(`[data-cy="usedAt"]`).blur();
      cy.get(`[data-cy="usedAt"]`).should('have.value', '2023-12-25T20:18');

      cy.get(`[data-cy="reward"]`).select(1);
      cy.get(`[data-cy="member"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        voucher = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', voucherPageUrl);
    });
  });
});
