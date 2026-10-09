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

describe('InvoiceRuleHit e2e test', () => {
  const invoiceRuleHitPageUrl = '/invoice-rule-hit';
  let username: string;
  let password: string;
  // const invoiceRuleHitSample = {"matchedAmount":32002.92,"rawPoints":10956.95};

  let invoiceRuleHit;
  // let invoice;
  // let earningRule;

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
      body: {"invoiceNo":"incidentally furthermore","status":"DRAFT","grossTotal":31865.4,"discountAmount":6410.35,"total":31763.51,"multiplierSnapshot":25247.71,"createdAt":"2023-12-25T08:54:02.257Z","paidAt":"2023-12-26T04:39:09.490Z"},
    }).then(({ body }) => {
      invoice = body;
    });
    // create an instance at the required relationship entity:
    cy.authenticatedRequest({
      method: 'POST',
      url: '/api/earning-rules',
      body: {"name":"pace nor","amountPerPoint":9594.27,"timeFrom":"04:27:00","timeTo":"10:29:00","validFrom":"2023-12-25","validTo":"2023-12-25","status":"INACTIVE","version":89},
    }).then(({ body }) => {
      earningRule = body;
    });
  });
   */

  beforeEach(() => {
    cy.intercept('GET', '/api/invoice-rule-hits+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/invoice-rule-hits').as('postEntityRequest');
    cy.intercept('DELETE', '/api/invoice-rule-hits/*').as('deleteEntityRequest');
  });

  /* Disabled due to incompatibility
  beforeEach(() => {
    // Simulate relationships api for better performance and reproducibility.
    cy.intercept('GET', '/api/invoices', {
      statusCode: 200,
      body: [invoice],
    });

    cy.intercept('GET', '/api/earning-rules', {
      statusCode: 200,
      body: [earningRule],
    });

  });
   */

  afterEach(() => {
    if (invoiceRuleHit) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/invoice-rule-hits/${invoiceRuleHit.id}`,
      }).then(() => {
        invoiceRuleHit = undefined;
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
    if (earningRule) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/earning-rules/${earningRule.id}`,
      }).then(() => {
        earningRule = undefined;
      });
    }
  });
   */

  it('InvoiceRuleHits menu should load InvoiceRuleHits page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('invoice-rule-hit');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('InvoiceRuleHit').should('exist');
    cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
  });

  describe('InvoiceRuleHit page', () => {
    it('should have translated page title', () => {
      cy.visit(invoiceRuleHitPageUrl);
      cy.getEntityHeading('InvoiceRuleHit').should('not.contain', 'loyaltySystemApp.invoiceRuleHit.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(invoiceRuleHitPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create InvoiceRuleHit page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${invoiceRuleHitPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('InvoiceRuleHit');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
      });
    });

    describe('with existing value', () => {
      /* Disabled due to incompatibility
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/invoice-rule-hits',
          body: {
            ...invoiceRuleHitSample,
            invoice: invoice,
            rule: earningRule,
          },
        }).then(({ body }) => {
          invoiceRuleHit = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/invoice-rule-hits+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [invoiceRuleHit],
            }
          ).as('entitiesRequestInternal');
        });

        cy.visit(invoiceRuleHitPageUrl);

        cy.wait('@entitiesRequestInternal');
      });
       */

      beforeEach(function () {
        cy.visit(invoiceRuleHitPageUrl);

        cy.wait('@entitiesRequest').then(({ response }) => {
          if (response?.body.length === 0) {
            this.skip();
          }
        });
      });

      it('detail button click should load details InvoiceRuleHit page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('invoiceRuleHit');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
      });

      it('edit button click should load edit InvoiceRuleHit page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('InvoiceRuleHit');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
      });

      it('edit button click should load edit InvoiceRuleHit page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('InvoiceRuleHit');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
      });

      // Reason: cannot create a required entity with relationship with required relationships.
      it.skip('last delete button click should delete instance of InvoiceRuleHit', () => {
        cy.intercept('GET', '/api/invoice-rule-hits/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('invoiceRuleHit').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', invoiceRuleHitPageUrl);

        invoiceRuleHit = undefined;
      });
    });
  });

  describe('new InvoiceRuleHit page', () => {
    beforeEach(() => {
      cy.visit(invoiceRuleHitPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('InvoiceRuleHit');
    });

    // Reason: cannot create a required entity with relationship with required relationships.
    it.skip('should create an instance of InvoiceRuleHit', () => {
      cy.get(`[data-cy="matchedAmount"]`).type('15292.05');
      cy.get(`[data-cy="matchedAmount"]`).should('have.value', '15292.05');

      cy.get(`[data-cy="rawPoints"]`).type('4594.04');
      cy.get(`[data-cy="rawPoints"]`).should('have.value', '4594.04');

      cy.get(`[data-cy="invoice"]`).select(1);
      cy.get(`[data-cy="rule"]`).select(1);

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        invoiceRuleHit = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', invoiceRuleHitPageUrl);
    });
  });
});
