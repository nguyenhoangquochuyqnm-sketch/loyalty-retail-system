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

describe('Invoice e2e test', () => {
  const invoicePageUrl = '/invoice';
  let username: string;
  let password: string;
  // const invoiceSample = {"invoiceNo":"fruitful","status":"PAID","grossTotal":4409.74,"total":27457.82,"createdAt":"2023-12-25T12:20:25.076Z"};

  let invoice;
  // let member;
  // let store;
  // let userAccount;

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
      body: {"qrCode":"ick proud closed","tierChangedAt":"2023-12-25T11:55:52.350Z","createdAt":"2023-12-26T03:42:54.646Z"},
    }).then(({ body }) => {
      member = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/stores',
      body: {"name":"likewise massive excepting","address":"scenario matter","phone":"(625) 902-4721","status":"ACTIVE","createdAt":"2023-12-25T08:31:27.413Z"},
    }).then(({ body }) => {
      store = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/user-accounts',
      body: {"email":"Telly_Kub@hotmail.com","passwordHash":"save phooey electric","name":"strictly amend","role":"STORE_MANAGER","status":"LOCKED","emailVerified":true,"createdAt":"2023-12-25T10:37:45.995Z"},
    }).then(({ body }) => {
      userAccount = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/invoices+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/invoices').as('postEntityRequest');
    cy.intercept('DELETE', '/api/invoices/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/members', {
      statusCode: 200,
      body: [member],
    });

    cy.intercept('GET', '/api/stores', {
      statusCode: 200,
      body: [store],
    });

    cy.intercept('GET', '/api/user-accounts', {
      statusCode: 200,
      body: [userAccount],
    });

  });
   */

  afterEach(() => {
    if (invoice) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/invoices/${invoice.id}`,
      }).then(() => {
        invoice = undefined;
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
    if (store) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/stores/${store.id}`,
      }).then(() => {
        store = undefined;
      });
    }
    if (userAccount) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/user-accounts/${userAccount.id}`,
      }).then(() => {
        userAccount = undefined;
      });
    }
  });
   */

  it('Invoices menu should load Invoices page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('invoice');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('Invoice').should('exist');
    cy.location('pathname').should('eq', invoicePageUrl);
  });

  describe('Invoice page', () => {
    it('should have translated page title', () => {
      cy.visit(invoicePageUrl);
      cy.getEntityHeading('Invoice').should('not.contain', 'loyaltySystemApp.invoice.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(invoicePageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create Invoice page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${invoicePageUrl}/new`);
        cy.getEntityCreateUpdateHeading('Invoice');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoicePageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/invoices',
          body: {
            ...invoiceSample,
            member: member,
            store: store,
            cashier: userAccount,
          },
        }).then(({ body }) => {
          invoice = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/invoices+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              headers: {
                link: '<http://localhost/api/invoices?page=0&size=20>; rel="last",<http://localhost/api/invoices?page=0&size=20>; rel="first"',
              },
              body: [invoice],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(invoicePageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(invoicePageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details Invoice page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('invoice');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoicePageUrl);
      });

      it('edit button click should load edit Invoice page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Invoice');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoicePageUrl);
      });

      it('edit button click should load edit Invoice page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('Invoice');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoicePageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of Invoice', () => {
        cy.intercept('GET', '/api/invoices/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('invoice').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoicePageUrl);

        invoice = undefined;
      });
    });
  });

  describe('new Invoice page', () => {
    beforeEach(() => {
      cy.visit(invoicePageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('Invoice');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of Invoice', () => {
      cy.get(`[data-cy="invoiceNo"]`).type('pike own muddy');
      cy.get(`[data-cy="invoiceNo"]`).should('have.value', 'pike own muddy');

      cy.get(`[data-cy="status"]`).select('CANCELLED');

      cy.get(`[data-cy="grossTotal"]`).type('31758.33');
      cy.get(`[data-cy="grossTotal"]`).should('have.value', '31758.33');

      cy.get(`[data-cy="discountAmount"]`).type('6242.47');
      cy.get(`[data-cy="discountAmount"]`).should('have.value', '6242.47');

      cy.get(`[data-cy="total"]`).type('4871.52');
      cy.get(`[data-cy="total"]`).should('have.value', '4871.52');

      cy.get(`[data-cy="multiplierSnapshot"]`).type('12250.71');
      cy.get(`[data-cy="multiplierSnapshot"]`).should('have.value', '12250.71');

      cy.get(`[data-cy="createdAt"]`).type('2023-12-25T08:53');
      cy.get(`[data-cy="createdAt"]`).blur();
      cy.get(`[data-cy="createdAt"]`).should('have.value', '2023-12-25T08:53');

      cy.get(`[data-cy="paidAt"]`).type('2023-12-25T13:22');
      cy.get(`[data-cy="paidAt"]`).blur();
      cy.get(`[data-cy="paidAt"]`).should('have.value', '2023-12-25T13:22');

      cy.get(`[data-cy="member"]`).select(1);
      cy.get(`[data-cy="store"]`).select(1);
      cy.get(`[data-cy="cashier"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        invoice = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', invoicePageUrl);
    });
  });
});
