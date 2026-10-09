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

describe('SystemConfig e2e test', () => {
  const systemConfigPageUrl = '/system-config';
  let username: string;
  let password: string;
  const systemConfigSample = { configKey: 'fork', configValue: 'sandy why however', updatedAt: '2023-12-25T13:42:45.979Z' };

  let systemConfig;

  before(() => {
    cy.credentials().then(credentials => {
      ({ username, password } = credentials);
    });
  });

  beforeEach(() => {
    cy.login(username, password);
  });

  beforeEach(() => {
    cy.intercept('GET', '/api/system-configs+(?*|)').as('entitiesRequest');
    cy.intercept('POST', '/api/system-configs').as('postEntityRequest');
    cy.intercept('DELETE', '/api/system-configs/*').as('deleteEntityRequest');
  });

  afterEach(() => {
    if (systemConfig) {
      cy.authenticatedRequest({
        method: 'DELETE',
        url: `/api/system-configs/${systemConfig.id}`,
      }).then(() => {
        systemConfig = undefined;
      });
    }
  });

  it('SystemConfigs menu should load SystemConfigs page', () => {
    cy.visit('/');
    cy.clickOnEntityMenuItem('system-config');
    cy.wait('@entitiesRequest').then(({ response }) => {
      if (response?.body.length === 0) {
        cy.get(entityTableSelector).should('not.exist');
      } else {
        cy.get(entityTableSelector).should('exist');
      }
    });
    cy.getEntityHeading('SystemConfig').should('exist');
    cy.location('pathname').should('eq', systemConfigPageUrl);
  });

  describe('SystemConfig page', () => {
    it('should have translated page title', () => {
      cy.visit(systemConfigPageUrl);
      cy.getEntityHeading('SystemConfig').should('not.contain', 'loyaltySystemApp.systemConfig.home.title');
    });

    describe('create button click', () => {
      beforeEach(() => {
        cy.visit(systemConfigPageUrl);
        cy.wait('@entitiesRequest');
      });

      it('should load create SystemConfig page', () => {
        cy.get(entityCreateButtonSelector).click();
        cy.location('pathname').should('eq', `${systemConfigPageUrl}/new`);
        cy.getEntityCreateUpdateHeading('SystemConfig');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', systemConfigPageUrl);
      });
    });

    describe('with existing value', () => {
      beforeEach(() => {
        cy.authenticatedRequest({
          method: 'POST',
          url: '/api/system-configs',
          body: systemConfigSample,
        }).then(({ body }) => {
          systemConfig = body;

          cy.intercept(
            {
              method: 'GET',
              url: '/api/system-configs+(?*|)',
              times: 1,
            },
            {
              statusCode: 200,
              body: [systemConfig],
            },
          ).as('entitiesRequestInternal');
        });

        cy.visit(systemConfigPageUrl);

        cy.wait('@entitiesRequestInternal');
      });

      it('detail button click should load details SystemConfig page', () => {
        cy.get(entityDetailsButtonSelector).first().click();
        cy.getEntityDetailsHeading('systemConfig');
        cy.get(entityDetailsBackButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', systemConfigPageUrl);
      });

      it('edit button click should load edit SystemConfig page and go back', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('SystemConfig');
        cy.get(entityCreateSaveButtonSelector).should('exist');
        cy.get(entityCreateCancelButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', systemConfigPageUrl);
      });

      it('edit button click should load edit SystemConfig page and save', () => {
        cy.get(entityEditButtonSelector).first().click();
        cy.getEntityCreateUpdateHeading('SystemConfig');
        cy.get(entityCreateSaveButtonSelector).click();
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', systemConfigPageUrl);
      });

      it('last delete button click should delete instance of SystemConfig', () => {
        cy.intercept('GET', '/api/system-configs/*').as('dialogDeleteRequest');
        cy.get(entityDeleteButtonSelector).last().click();
        cy.wait('@dialogDeleteRequest');
        cy.getEntityDeleteDialogHeading('systemConfig').should('exist');
        cy.get(entityConfirmDeleteButtonSelector).click();
        cy.wait('@deleteEntityRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(204);
        });
        cy.wait('@entitiesRequest').then(({ response }) => {
          expect(response?.statusCode).to.equal(200);
        });
        cy.location('pathname').should('eq', systemConfigPageUrl);

        systemConfig = undefined;
      });
    });
  });

  describe('new SystemConfig page', () => {
    beforeEach(() => {
      cy.visit(systemConfigPageUrl);
      cy.get(entityCreateButtonSelector).click();
      cy.getEntityCreateUpdateHeading('SystemConfig');
    });

    it('should create an instance of SystemConfig', () => {
      cy.get(`[data-cy="configKey"]`).type('whose if');
      cy.get(`[data-cy="configKey"]`).should('have.value', 'whose if');

      cy.get(`[data-cy="configValue"]`).type('exacerbate pish amongst');
      cy.get(`[data-cy="configValue"]`).should('have.value', 'exacerbate pish amongst');

      cy.get(`[data-cy="updatedAt"]`).type('2023-12-26T04:14');
      cy.get(`[data-cy="updatedAt"]`).blur();
      cy.get(`[data-cy="updatedAt"]`).should('have.value', '2023-12-26T04:14');

      cy.get(entityCreateSaveButtonSelector).click();

      cy.wait('@postEntityRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(201);
        systemConfig = response.body;
      });
      cy.wait('@entitiesRequest').then(({ response }) => {
        expect(response?.statusCode).to.equal(200);
      });
      cy.location('pathname').should('eq', systemConfigPageUrl);
    });
  });
});
