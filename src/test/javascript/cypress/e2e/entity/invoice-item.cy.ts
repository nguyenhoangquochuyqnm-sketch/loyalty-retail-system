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

describe('InvoiceItem e2e test', () => {
  const invoiceItemPageUrl = '/invoice-item';
  let username: string;
  let password: string;
  // const invoiceItemSample = {"productName":"upliftingly impostor","categoryName":"elver","unitPrice":26928.2,"quantity":27708,"lineTotal":31112.96};

  let invoiceItem;
  // let invoice;
  // let product;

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
      url: '/api/invoices',
      body: {"invoiceNo":"representation","status":"CANCELLED","grossTotal":15520.49,"discountAmount":18598.59,"total":5362.63,"multiplierSnapshot":30441.25,"createdAt":"2023-12-25T15:21:28.314Z","paidAt":"2023-12-26T03:06:41.035Z"},
    }).then(({ body }) => {
      invoice = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/products',
      body: {"code":"thunderbolt configuration furthermore","name":"helpless shanghai boohoo","price":27922.23,"status":"ACTIVE"},
    }).then(({ body }) => {
      product = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/invoice-items+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/invoice-items').as('postEntityRequest');
    cy.intercept('DELETE', '/api/invoice-items/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/invoices', {
      statusCode: 200,
      body: [invoice],
    });

    cy.intercept('GET', '/api/products', {
      statusCode: 200,
      body: [product],
    });

  });
   */

  afterEach(() => {
    if (invoiceItem) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/invoice-items/${invoiceItem.id}`,
      }).then(() => {
        invoiceItem = undefined;
      });
    }
  });

  /* Disabled due to incompatibility
  afterEach(() => {
    if (invoice) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/invoices/${invoice.id}`,
      }).then(() => {
        invoice = undefined;
      });
    }
    if (product) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/products/${product.id}`,
      }).then(() => {
        product = undefined;
      });
    }
  });
   */

  it('InvoiceItems menu should load InvoiceItems page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('invoice-item');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('InvoiceItem').should('exist');
    cy.location('pathname').should('eq', invoiceItemPageUrl);
  });

  describe('InvoiceItem page', () => {
    it('should have translated page title', () => {
      cy.visit(invoiceItemPageUrl);
      cy.getEntityHeading('InvoiceItem').should('not.contain', 'loyaltySystemApp.invoiceItem.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(invoiceItemPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create InvoiceItem page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${invoiceItemPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('InvoiceItem');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceItemPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/invoice-items',
          body: {
            ...invoiceItemSample,
            invoice: invoice,
            product: product,
          },
        }).then(({ body }) => {
          invoiceItem = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/invoice-items+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [invoiceItem],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(invoiceItemPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(invoiceItemPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details InvoiceItem page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('invoiceItem');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceItemPageUrl);
      });

      it('edit button click should load edit InvoiceItem page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('InvoiceItem');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceItemPageUrl);
      });

      it('edit button click should load edit InvoiceItem page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('InvoiceItem');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceItemPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of InvoiceItem', () => {
        cy.intercept('GET', '/api/invoice-items/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('invoiceItem').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceItemPageUrl);

        invoiceItem = undefined;
      });
    });
  });

  describe('new InvoiceItem page', () => {
    beforeEach(() => {
      cy.visit(invoiceItemPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('InvoiceItem');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of InvoiceItem', () => {
      cy.get(`[data-cy="productName"]`).type('faraway hospitalization');
      cy.get(`[data-cy="productName"]`).should('have.value', 'faraway hospitalization');

      cy.get(`[data-cy="categoryName"]`).type('arrange');
      cy.get(`[data-cy="categoryName"]`).should('have.value', 'arrange');

      cy.get(`[data-cy="unitPrice"]`).type('28153.22');
      cy.get(`[data-cy="unitPrice"]`).should('have.value', '28153.22');

      cy.get(`[data-cy="quantity"]`).type('4590');
      cy.get(`[data-cy="quantity"]`).should('have.value', '4590');

      cy.get(`[data-cy="lineTotal"]`).type('8400.56');
      cy.get(`[data-cy="lineTotal"]`).should('have.value', '8400.56');

      cy.get(`[data-cy="invoice"]`).select(1);
      cy.get(`[data-cy="product"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        invoiceItem = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', invoiceItemPageUrl);
    });
  });
});
