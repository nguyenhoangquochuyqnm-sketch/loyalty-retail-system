package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.InvoiceRuleHitAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.InvoiceRuleHitService;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceRuleHitMapper;

/**
 * Integration tests for the {@link InvoiceRuleHitResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class InvoiceRuleHitResourceIT {

    private static final BigDecimal DEFAULT_MATCHED_AMOUNT = new BigDecimal(1);
    private static final BigDecimal UPDATED_MATCHED_AMOUNT = new BigDecimal(2);
    private static final BigDecimal SMALLER_MATCHED_AMOUNT = new BigDecimal(1 - 1);

    private static final BigDecimal DEFAULT_RAW_POINTS = new BigDecimal(1);
    private static final BigDecimal UPDATED_RAW_POINTS = new BigDecimal(2);
    private static final BigDecimal SMALLER_RAW_POINTS = new BigDecimal(1 - 1);

    private static final String ENTITY_API_URL = "/api/invoice-rule-hits";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private InvoiceRuleHitRepository invoiceRuleHitRepository;

    @Mock
    private InvoiceRuleHitRepository invoiceRuleHitRepositoryMock;

    @Autowired
    private InvoiceRuleHitMapper invoiceRuleHitMapper;

    @Mock
    private InvoiceRuleHitService invoiceRuleHitServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restInvoiceRuleHitMockMvc;

    private InvoiceRuleHit invoiceRuleHit;

    private InvoiceRuleHit insertedInvoiceRuleHit;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InvoiceRuleHit createEntity(EntityManager em) {
        InvoiceRuleHit invoiceRuleHit = new InvoiceRuleHit().matchedAmount(DEFAULT_MATCHED_AMOUNT).rawPoints(DEFAULT_RAW_POINTS);
        // Add required entity
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoice = InvoiceResourceIT.createEntity(em);
            em.persist(invoice);
            em.flush();
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        invoiceRuleHit.setInvoice(invoice);
        // Add required entity
        EarningRule earningRule;
        if (TestUtil.findAll(em, EarningRule.class).isEmpty()) {
            earningRule = EarningRuleResourceIT.createEntity();
            em.persist(earningRule);
            em.flush();
        } else {
            earningRule = TestUtil.findAll(em, EarningRule.class).getFirst();
        }
        invoiceRuleHit.setRule(earningRule);
        return invoiceRuleHit;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InvoiceRuleHit createUpdatedEntity(EntityManager em) {
        InvoiceRuleHit updatedInvoiceRuleHit = new InvoiceRuleHit().matchedAmount(UPDATED_MATCHED_AMOUNT).rawPoints(UPDATED_RAW_POINTS);
        // Add required entity
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoice = InvoiceResourceIT.createUpdatedEntity(em);
            em.persist(invoice);
            em.flush();
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        updatedInvoiceRuleHit.setInvoice(invoice);
        // Add required entity
        EarningRule earningRule;
        if (TestUtil.findAll(em, EarningRule.class).isEmpty()) {
            earningRule = EarningRuleResourceIT.createUpdatedEntity();
            em.persist(earningRule);
            em.flush();
        } else {
            earningRule = TestUtil.findAll(em, EarningRule.class).getFirst();
        }
        updatedInvoiceRuleHit.setRule(earningRule);
        return updatedInvoiceRuleHit;
    }

    @BeforeEach
    void initTest() {
        invoiceRuleHit = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedInvoiceRuleHit != null) {
            invoiceRuleHitRepository.delete(insertedInvoiceRuleHit);
            insertedInvoiceRuleHit = null;
        }
    }

    @Test
    @Transactional
    void createInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);
        var returnedInvoiceRuleHitDTO = om.readValue(
            restInvoiceRuleHitMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceRuleHitDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            InvoiceRuleHitDTO.class
        );

        // Validate the InvoiceRuleHit in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedInvoiceRuleHit = invoiceRuleHitMapper.toEntity(returnedInvoiceRuleHitDTO);
        assertInvoiceRuleHitUpdatableFieldsEquals(returnedInvoiceRuleHit, getPersistedInvoiceRuleHit(returnedInvoiceRuleHit));

        insertedInvoiceRuleHit = returnedInvoiceRuleHit;
    }

    @Test
    @Transactional
    void createInvoiceRuleHitWithExistingId() throws Exception {
        // Create the InvoiceRuleHit with an existing ID
        invoiceRuleHit.setId(1L);
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restInvoiceRuleHitMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceRuleHitDTO)))
            .andExpect(status().isBadRequest());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkMatchedAmountIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceRuleHit.setMatchedAmount(null);

        // Create the InvoiceRuleHit, which fails.
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        restInvoiceRuleHitMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceRuleHitDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkRawPointsIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceRuleHit.setRawPoints(null);

        // Create the InvoiceRuleHit, which fails.
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        restInvoiceRuleHitMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceRuleHitDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHits() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(invoiceRuleHit.getId().intValue())))
            .andExpect(jsonPath("$.[*].matchedAmount").value(hasItem(sameNumber(DEFAULT_MATCHED_AMOUNT))))
            .andExpect(jsonPath("$.[*].rawPoints").value(hasItem(sameNumber(DEFAULT_RAW_POINTS))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllInvoiceRuleHitsWithEagerRelationshipsIsEnabled() throws Exception {
        when(invoiceRuleHitServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restInvoiceRuleHitMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(invoiceRuleHitServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllInvoiceRuleHitsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(invoiceRuleHitServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restInvoiceRuleHitMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(invoiceRuleHitRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getInvoiceRuleHit() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get the invoiceRuleHit
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL_ID, invoiceRuleHit.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(invoiceRuleHit.getId().intValue()))
            .andExpect(jsonPath("$.matchedAmount").value(sameNumber(DEFAULT_MATCHED_AMOUNT)))
            .andExpect(jsonPath("$.rawPoints").value(sameNumber(DEFAULT_RAW_POINTS)));
    }

    @Test
    @Transactional
    void getInvoiceRuleHitsByIdFiltering() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        Long id = invoiceRuleHit.getId();

        defaultInvoiceRuleHitFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultInvoiceRuleHitFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultInvoiceRuleHitFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount equals to
        defaultInvoiceRuleHitFiltering("matchedAmount.equals=" + DEFAULT_MATCHED_AMOUNT, "matchedAmount.equals=" + UPDATED_MATCHED_AMOUNT);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount in
        defaultInvoiceRuleHitFiltering(
            "matchedAmount.in=" + DEFAULT_MATCHED_AMOUNT + "," + UPDATED_MATCHED_AMOUNT,
            "matchedAmount.in=" + UPDATED_MATCHED_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount is not null
        defaultInvoiceRuleHitFiltering("matchedAmount.specified=true", "matchedAmount.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount is greater than or equal to
        defaultInvoiceRuleHitFiltering(
            "matchedAmount.greaterThanOrEqual=" + DEFAULT_MATCHED_AMOUNT,
            "matchedAmount.greaterThanOrEqual=" + UPDATED_MATCHED_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount is less than or equal to
        defaultInvoiceRuleHitFiltering(
            "matchedAmount.lessThanOrEqual=" + DEFAULT_MATCHED_AMOUNT,
            "matchedAmount.lessThanOrEqual=" + SMALLER_MATCHED_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount is less than
        defaultInvoiceRuleHitFiltering(
            "matchedAmount.lessThan=" + UPDATED_MATCHED_AMOUNT,
            "matchedAmount.lessThan=" + DEFAULT_MATCHED_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByMatchedAmountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where matchedAmount is greater than
        defaultInvoiceRuleHitFiltering(
            "matchedAmount.greaterThan=" + SMALLER_MATCHED_AMOUNT,
            "matchedAmount.greaterThan=" + DEFAULT_MATCHED_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints equals to
        defaultInvoiceRuleHitFiltering("rawPoints.equals=" + DEFAULT_RAW_POINTS, "rawPoints.equals=" + UPDATED_RAW_POINTS);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints in
        defaultInvoiceRuleHitFiltering(
            "rawPoints.in=" + DEFAULT_RAW_POINTS + "," + UPDATED_RAW_POINTS,
            "rawPoints.in=" + UPDATED_RAW_POINTS
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints is not null
        defaultInvoiceRuleHitFiltering("rawPoints.specified=true", "rawPoints.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints is greater than or equal to
        defaultInvoiceRuleHitFiltering(
            "rawPoints.greaterThanOrEqual=" + DEFAULT_RAW_POINTS,
            "rawPoints.greaterThanOrEqual=" + UPDATED_RAW_POINTS
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints is less than or equal to
        defaultInvoiceRuleHitFiltering(
            "rawPoints.lessThanOrEqual=" + DEFAULT_RAW_POINTS,
            "rawPoints.lessThanOrEqual=" + SMALLER_RAW_POINTS
        );
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints is less than
        defaultInvoiceRuleHitFiltering("rawPoints.lessThan=" + UPDATED_RAW_POINTS, "rawPoints.lessThan=" + DEFAULT_RAW_POINTS);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRawPointsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        // Get all the invoiceRuleHitList where rawPoints is greater than
        defaultInvoiceRuleHitFiltering("rawPoints.greaterThan=" + SMALLER_RAW_POINTS, "rawPoints.greaterThan=" + DEFAULT_RAW_POINTS);
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByInvoiceIsEqualToSomething() throws Exception {
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);
            invoice = InvoiceResourceIT.createEntity(em);
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        em.persist(invoice);
        em.flush();
        invoiceRuleHit.setInvoice(invoice);
        invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);
        Long invoiceId = invoice.getId();
        // Get all the invoiceRuleHitList where invoice equals to invoiceId
        defaultInvoiceRuleHitShouldBeFound("invoiceId.equals=" + invoiceId);

        // Get all the invoiceRuleHitList where invoice equals to (invoiceId + 1)
        defaultInvoiceRuleHitShouldNotBeFound("invoiceId.equals=" + (invoiceId + 1));
    }

    @Test
    @Transactional
    void getAllInvoiceRuleHitsByRuleIsEqualToSomething() throws Exception {
        EarningRule rule;
        if (TestUtil.findAll(em, EarningRule.class).isEmpty()) {
            invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);
            rule = EarningRuleResourceIT.createEntity();
        } else {
            rule = TestUtil.findAll(em, EarningRule.class).getFirst();
        }
        em.persist(rule);
        em.flush();
        invoiceRuleHit.setRule(rule);
        invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);
        Long ruleId = rule.getId();
        // Get all the invoiceRuleHitList where rule equals to ruleId
        defaultInvoiceRuleHitShouldBeFound("ruleId.equals=" + ruleId);

        // Get all the invoiceRuleHitList where rule equals to (ruleId + 1)
        defaultInvoiceRuleHitShouldNotBeFound("ruleId.equals=" + (ruleId + 1));
    }

    private void defaultInvoiceRuleHitFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultInvoiceRuleHitShouldBeFound(shouldBeFound);
        defaultInvoiceRuleHitShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultInvoiceRuleHitShouldBeFound(String filter) throws Exception {
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(invoiceRuleHit.getId().intValue())))
            .andExpect(jsonPath("$.[*].matchedAmount").value(hasItem(sameNumber(DEFAULT_MATCHED_AMOUNT))))
            .andExpect(jsonPath("$.[*].rawPoints").value(hasItem(sameNumber(DEFAULT_RAW_POINTS))));

        // Check, that the count call also returns 1
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultInvoiceRuleHitShouldNotBeFound(String filter) throws Exception {
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restInvoiceRuleHitMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingInvoiceRuleHit() throws Exception {
        // Get the invoiceRuleHit
        restInvoiceRuleHitMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingInvoiceRuleHit() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceRuleHit
        InvoiceRuleHit updatedInvoiceRuleHit = invoiceRuleHitRepository.findById(invoiceRuleHit.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedInvoiceRuleHit are not directly saved in db
        em.detach(updatedInvoiceRuleHit);
        updatedInvoiceRuleHit.matchedAmount(UPDATED_MATCHED_AMOUNT).rawPoints(UPDATED_RAW_POINTS);
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(updatedInvoiceRuleHit);

        restInvoiceRuleHitMockMvc
            .perform(
                put(ENTITY_API_URL_ID, invoiceRuleHitDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceRuleHitDTO))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedInvoiceRuleHitToMatchAllProperties(updatedInvoiceRuleHit);
    }

    @Test
    @Transactional
    void putNonExistingInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(
                put(ENTITY_API_URL_ID, invoiceRuleHitDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceRuleHitDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceRuleHitDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceRuleHitDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateInvoiceRuleHitWithPatch() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceRuleHit using partial update
        InvoiceRuleHit partialUpdatedInvoiceRuleHit = new InvoiceRuleHit();
        partialUpdatedInvoiceRuleHit.setId(invoiceRuleHit.getId());

        restInvoiceRuleHitMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInvoiceRuleHit.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInvoiceRuleHit))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceRuleHit in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInvoiceRuleHitUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedInvoiceRuleHit, invoiceRuleHit),
            getPersistedInvoiceRuleHit(invoiceRuleHit)
        );
    }

    @Test
    @Transactional
    void fullUpdateInvoiceRuleHitWithPatch() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceRuleHit using partial update
        InvoiceRuleHit partialUpdatedInvoiceRuleHit = new InvoiceRuleHit();
        partialUpdatedInvoiceRuleHit.setId(invoiceRuleHit.getId());

        partialUpdatedInvoiceRuleHit.matchedAmount(UPDATED_MATCHED_AMOUNT).rawPoints(UPDATED_RAW_POINTS);

        restInvoiceRuleHitMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInvoiceRuleHit.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInvoiceRuleHit))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceRuleHit in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInvoiceRuleHitUpdatableFieldsEquals(partialUpdatedInvoiceRuleHit, getPersistedInvoiceRuleHit(partialUpdatedInvoiceRuleHit));
    }

    @Test
    @Transactional
    void patchNonExistingInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, invoiceRuleHitDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(invoiceRuleHitDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(invoiceRuleHitDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamInvoiceRuleHit() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceRuleHit.setId(longCount.incrementAndGet());

        // Create the InvoiceRuleHit
        InvoiceRuleHitDTO invoiceRuleHitDTO = invoiceRuleHitMapper.toDto(invoiceRuleHit);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceRuleHitMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(invoiceRuleHitDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InvoiceRuleHit in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteInvoiceRuleHit() throws Exception {
        // Initialize the database
        insertedInvoiceRuleHit = invoiceRuleHitRepository.saveAndFlush(invoiceRuleHit);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the invoiceRuleHit
        restInvoiceRuleHitMockMvc
            .perform(delete(ENTITY_API_URL_ID, invoiceRuleHit.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return invoiceRuleHitRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected InvoiceRuleHit getPersistedInvoiceRuleHit(InvoiceRuleHit invoiceRuleHit) {
        return invoiceRuleHitRepository.findById(invoiceRuleHit.getId()).orElseThrow();
    }

    protected void assertPersistedInvoiceRuleHitToMatchAllProperties(InvoiceRuleHit expectedInvoiceRuleHit) {
        assertInvoiceRuleHitAllPropertiesEquals(expectedInvoiceRuleHit, getPersistedInvoiceRuleHit(expectedInvoiceRuleHit));
    }

    protected void assertPersistedInvoiceRuleHitToMatchUpdatableProperties(InvoiceRuleHit expectedInvoiceRuleHit) {
        assertInvoiceRuleHitAllUpdatablePropertiesEquals(expectedInvoiceRuleHit, getPersistedInvoiceRuleHit(expectedInvoiceRuleHit));
    }
}
