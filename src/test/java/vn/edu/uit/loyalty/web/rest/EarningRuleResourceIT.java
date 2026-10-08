package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.EarningRuleAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.service.EarningRuleService;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.mapper.EarningRuleMapper;

/**
 * Integration tests for the {@link EarningRuleResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class EarningRuleResourceIT {

    private static final DateTimeFormatter LOCAL_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final BigDecimal DEFAULT_AMOUNT_PER_POINT = new BigDecimal(1);
    private static final BigDecimal UPDATED_AMOUNT_PER_POINT = new BigDecimal(2);
    private static final BigDecimal SMALLER_AMOUNT_PER_POINT = new BigDecimal(1 - 1);

    private static final LocalTime DEFAULT_TIME_FROM = LocalTime.NOON;
    private static final LocalTime UPDATED_TIME_FROM = LocalTime.MAX.withNano(0);

    private static final LocalTime DEFAULT_TIME_TO = LocalTime.NOON;
    private static final LocalTime UPDATED_TIME_TO = LocalTime.MAX.withNano(0);

    private static final LocalDate DEFAULT_VALID_FROM = LocalDate.ofEpochDay(0L);
    private static final LocalDate UPDATED_VALID_FROM = LocalDate.parse("2023-12-26");
    private static final LocalDate SMALLER_VALID_FROM = LocalDate.ofEpochDay(-1L);

    private static final LocalDate DEFAULT_VALID_TO = LocalDate.ofEpochDay(0L);
    private static final LocalDate UPDATED_VALID_TO = LocalDate.parse("2023-12-26");
    private static final LocalDate SMALLER_VALID_TO = LocalDate.ofEpochDay(-1L);

    private static final RuleStatus DEFAULT_STATUS = RuleStatus.ACTIVE;
    private static final RuleStatus UPDATED_STATUS = RuleStatus.INACTIVE;

    private static final Long DEFAULT_VERSION = 1L;
    private static final Long UPDATED_VERSION = 2L;
    private static final Long SMALLER_VERSION = 1L - 1L;

    private static final String ENTITY_API_URL = "/api/earning-rules";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private EarningRuleRepository earningRuleRepository;

    @Mock
    private EarningRuleRepository earningRuleRepositoryMock;

    @Autowired
    private EarningRuleMapper earningRuleMapper;

    @Mock
    private EarningRuleService earningRuleServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restEarningRuleMockMvc;

    private EarningRule earningRule;

    private EarningRule insertedEarningRule;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static EarningRule createEntity() {
        return new EarningRule()
            .name(DEFAULT_NAME)
            .amountPerPoint(DEFAULT_AMOUNT_PER_POINT)
            .timeFrom(DEFAULT_TIME_FROM)
            .timeTo(DEFAULT_TIME_TO)
            .validFrom(DEFAULT_VALID_FROM)
            .validTo(DEFAULT_VALID_TO)
            .status(DEFAULT_STATUS)
            .version(DEFAULT_VERSION);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static EarningRule createUpdatedEntity() {
        return new EarningRule()
            .name(UPDATED_NAME)
            .amountPerPoint(UPDATED_AMOUNT_PER_POINT)
            .timeFrom(UPDATED_TIME_FROM)
            .timeTo(UPDATED_TIME_TO)
            .validFrom(UPDATED_VALID_FROM)
            .validTo(UPDATED_VALID_TO)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);
    }

    @BeforeEach
    void initTest() {
        earningRule = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedEarningRule != null) {
            earningRuleRepository.delete(insertedEarningRule);
            insertedEarningRule = null;
        }
    }

    @Test
    @Transactional
    void createEarningRule() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);
        var returnedEarningRuleDTO = om.readValue(
            restEarningRuleMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            EarningRuleDTO.class
        );

        // Validate the EarningRule in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedEarningRule = earningRuleMapper.toEntity(returnedEarningRuleDTO);
        assertEarningRuleUpdatableFieldsEquals(returnedEarningRule, getPersistedEarningRule(returnedEarningRule));

        insertedEarningRule = returnedEarningRule;
    }

    @Test
    @Transactional
    void createEarningRuleWithExistingId() throws Exception {
        // Create the EarningRule with an existing ID
        earningRule.setId(1L);
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restEarningRuleMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isBadRequest());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        earningRule.setName(null);

        // Create the EarningRule, which fails.
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        restEarningRuleMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkAmountPerPointIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        earningRule.setAmountPerPoint(null);

        // Create the EarningRule, which fails.
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        restEarningRuleMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStatusIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        earningRule.setStatus(null);

        // Create the EarningRule, which fails.
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        restEarningRuleMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllEarningRules() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(earningRule.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].amountPerPoint").value(hasItem(sameNumber(DEFAULT_AMOUNT_PER_POINT))))
            .andExpect(jsonPath("$.[*].timeFrom").value(hasItem(DEFAULT_TIME_FROM.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].timeTo").value(hasItem(DEFAULT_TIME_TO.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].validFrom").value(hasItem(DEFAULT_VALID_FROM.toString())))
            .andExpect(jsonPath("$.[*].validTo").value(hasItem(DEFAULT_VALID_TO.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllEarningRulesWithEagerRelationshipsIsEnabled() throws Exception {
        when(earningRuleServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restEarningRuleMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(earningRuleServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllEarningRulesWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(earningRuleServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restEarningRuleMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(earningRuleRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getEarningRule() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get the earningRule
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL_ID, earningRule.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(earningRule.getId().intValue()))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.amountPerPoint").value(sameNumber(DEFAULT_AMOUNT_PER_POINT)))
            .andExpect(jsonPath("$.timeFrom").value(DEFAULT_TIME_FROM.format(LOCAL_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.timeTo").value(DEFAULT_TIME_TO.format(LOCAL_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.validFrom").value(DEFAULT_VALID_FROM.toString()))
            .andExpect(jsonPath("$.validTo").value(DEFAULT_VALID_TO.toString()))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.toString()))
            .andExpect(jsonPath("$.version").value(DEFAULT_VERSION.intValue()));
    }

    @Test
    @Transactional
    void getEarningRulesByIdFiltering() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        Long id = earningRule.getId();

        defaultEarningRuleFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultEarningRuleFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultEarningRuleFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllEarningRulesByNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where name equals to
        defaultEarningRuleFiltering("name.equals=" + DEFAULT_NAME, "name.equals=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllEarningRulesByNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where name in
        defaultEarningRuleFiltering("name.in=" + DEFAULT_NAME + "," + UPDATED_NAME, "name.in=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllEarningRulesByNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where name is not null
        defaultEarningRuleFiltering("name.specified=true", "name.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByNameContainsSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where name contains
        defaultEarningRuleFiltering("name.contains=" + DEFAULT_NAME, "name.contains=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllEarningRulesByNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where name does not contain
        defaultEarningRuleFiltering("name.doesNotContain=" + UPDATED_NAME, "name.doesNotContain=" + DEFAULT_NAME);
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint equals to
        defaultEarningRuleFiltering(
            "amountPerPoint.equals=" + DEFAULT_AMOUNT_PER_POINT,
            "amountPerPoint.equals=" + UPDATED_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint in
        defaultEarningRuleFiltering(
            "amountPerPoint.in=" + DEFAULT_AMOUNT_PER_POINT + "," + UPDATED_AMOUNT_PER_POINT,
            "amountPerPoint.in=" + UPDATED_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint is not null
        defaultEarningRuleFiltering("amountPerPoint.specified=true", "amountPerPoint.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint is greater than or equal to
        defaultEarningRuleFiltering(
            "amountPerPoint.greaterThanOrEqual=" + DEFAULT_AMOUNT_PER_POINT,
            "amountPerPoint.greaterThanOrEqual=" + UPDATED_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint is less than or equal to
        defaultEarningRuleFiltering(
            "amountPerPoint.lessThanOrEqual=" + DEFAULT_AMOUNT_PER_POINT,
            "amountPerPoint.lessThanOrEqual=" + SMALLER_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint is less than
        defaultEarningRuleFiltering(
            "amountPerPoint.lessThan=" + UPDATED_AMOUNT_PER_POINT,
            "amountPerPoint.lessThan=" + DEFAULT_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByAmountPerPointIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where amountPerPoint is greater than
        defaultEarningRuleFiltering(
            "amountPerPoint.greaterThan=" + SMALLER_AMOUNT_PER_POINT,
            "amountPerPoint.greaterThan=" + DEFAULT_AMOUNT_PER_POINT
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeFromIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeFrom equals to
        defaultEarningRuleFiltering("timeFrom.equals=" + DEFAULT_TIME_FROM, "timeFrom.equals=" + UPDATED_TIME_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeFromIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeFrom in
        defaultEarningRuleFiltering("timeFrom.in=" + DEFAULT_TIME_FROM + "," + UPDATED_TIME_FROM, "timeFrom.in=" + UPDATED_TIME_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeFromIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeFrom is not null
        defaultEarningRuleFiltering("timeFrom.specified=true", "timeFrom.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeToIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeTo equals to
        defaultEarningRuleFiltering("timeTo.equals=" + DEFAULT_TIME_TO, "timeTo.equals=" + UPDATED_TIME_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeToIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeTo in
        defaultEarningRuleFiltering("timeTo.in=" + DEFAULT_TIME_TO + "," + UPDATED_TIME_TO, "timeTo.in=" + UPDATED_TIME_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByTimeToIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where timeTo is not null
        defaultEarningRuleFiltering("timeTo.specified=true", "timeTo.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom equals to
        defaultEarningRuleFiltering("validFrom.equals=" + DEFAULT_VALID_FROM, "validFrom.equals=" + UPDATED_VALID_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom in
        defaultEarningRuleFiltering("validFrom.in=" + DEFAULT_VALID_FROM + "," + UPDATED_VALID_FROM, "validFrom.in=" + UPDATED_VALID_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom is not null
        defaultEarningRuleFiltering("validFrom.specified=true", "validFrom.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom is greater than or equal to
        defaultEarningRuleFiltering(
            "validFrom.greaterThanOrEqual=" + DEFAULT_VALID_FROM,
            "validFrom.greaterThanOrEqual=" + UPDATED_VALID_FROM
        );
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom is less than or equal to
        defaultEarningRuleFiltering("validFrom.lessThanOrEqual=" + DEFAULT_VALID_FROM, "validFrom.lessThanOrEqual=" + SMALLER_VALID_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom is less than
        defaultEarningRuleFiltering("validFrom.lessThan=" + UPDATED_VALID_FROM, "validFrom.lessThan=" + DEFAULT_VALID_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidFromIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validFrom is greater than
        defaultEarningRuleFiltering("validFrom.greaterThan=" + SMALLER_VALID_FROM, "validFrom.greaterThan=" + DEFAULT_VALID_FROM);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo equals to
        defaultEarningRuleFiltering("validTo.equals=" + DEFAULT_VALID_TO, "validTo.equals=" + UPDATED_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo in
        defaultEarningRuleFiltering("validTo.in=" + DEFAULT_VALID_TO + "," + UPDATED_VALID_TO, "validTo.in=" + UPDATED_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo is not null
        defaultEarningRuleFiltering("validTo.specified=true", "validTo.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo is greater than or equal to
        defaultEarningRuleFiltering("validTo.greaterThanOrEqual=" + DEFAULT_VALID_TO, "validTo.greaterThanOrEqual=" + UPDATED_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo is less than or equal to
        defaultEarningRuleFiltering("validTo.lessThanOrEqual=" + DEFAULT_VALID_TO, "validTo.lessThanOrEqual=" + SMALLER_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo is less than
        defaultEarningRuleFiltering("validTo.lessThan=" + UPDATED_VALID_TO, "validTo.lessThan=" + DEFAULT_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByValidToIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where validTo is greater than
        defaultEarningRuleFiltering("validTo.greaterThan=" + SMALLER_VALID_TO, "validTo.greaterThan=" + DEFAULT_VALID_TO);
    }

    @Test
    @Transactional
    void getAllEarningRulesByStatusIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where status equals to
        defaultEarningRuleFiltering("status.equals=" + DEFAULT_STATUS, "status.equals=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllEarningRulesByStatusIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where status in
        defaultEarningRuleFiltering("status.in=" + DEFAULT_STATUS + "," + UPDATED_STATUS, "status.in=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllEarningRulesByStatusIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where status is not null
        defaultEarningRuleFiltering("status.specified=true", "status.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version equals to
        defaultEarningRuleFiltering("version.equals=" + DEFAULT_VERSION, "version.equals=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsInShouldWork() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version in
        defaultEarningRuleFiltering("version.in=" + DEFAULT_VERSION + "," + UPDATED_VERSION, "version.in=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version is not null
        defaultEarningRuleFiltering("version.specified=true", "version.specified=false");
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version is greater than or equal to
        defaultEarningRuleFiltering("version.greaterThanOrEqual=" + DEFAULT_VERSION, "version.greaterThanOrEqual=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version is less than or equal to
        defaultEarningRuleFiltering("version.lessThanOrEqual=" + DEFAULT_VERSION, "version.lessThanOrEqual=" + SMALLER_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version is less than
        defaultEarningRuleFiltering("version.lessThan=" + UPDATED_VERSION, "version.lessThan=" + DEFAULT_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByVersionIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        // Get all the earningRuleList where version is greater than
        defaultEarningRuleFiltering("version.greaterThan=" + SMALLER_VERSION, "version.greaterThan=" + DEFAULT_VERSION);
    }

    @Test
    @Transactional
    void getAllEarningRulesByCategoryIsEqualToSomething() throws Exception {
        ProductCategory category;
        if (TestUtil.findAll(em, ProductCategory.class).isEmpty()) {
            earningRuleRepository.saveAndFlush(earningRule);
            category = ProductCategoryResourceIT.createEntity();
        } else {
            category = TestUtil.findAll(em, ProductCategory.class).getFirst();
        }
        em.persist(category);
        em.flush();
        earningRule.setCategory(category);
        earningRuleRepository.saveAndFlush(earningRule);
        Long categoryId = category.getId();
        // Get all the earningRuleList where category equals to categoryId
        defaultEarningRuleShouldBeFound("categoryId.equals=" + categoryId);

        // Get all the earningRuleList where category equals to (categoryId + 1)
        defaultEarningRuleShouldNotBeFound("categoryId.equals=" + (categoryId + 1));
    }

    private void defaultEarningRuleFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultEarningRuleShouldBeFound(shouldBeFound);
        defaultEarningRuleShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultEarningRuleShouldBeFound(String filter) throws Exception {
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(earningRule.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].amountPerPoint").value(hasItem(sameNumber(DEFAULT_AMOUNT_PER_POINT))))
            .andExpect(jsonPath("$.[*].timeFrom").value(hasItem(DEFAULT_TIME_FROM.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].timeTo").value(hasItem(DEFAULT_TIME_TO.format(LOCAL_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].validFrom").value(hasItem(DEFAULT_VALID_FROM.toString())))
            .andExpect(jsonPath("$.[*].validTo").value(hasItem(DEFAULT_VALID_TO.toString())))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));

        // Check, that the count call also returns 1
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultEarningRuleShouldNotBeFound(String filter) throws Exception {
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restEarningRuleMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingEarningRule() throws Exception {
        // Get the earningRule
        restEarningRuleMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingEarningRule() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the earningRule
        EarningRule updatedEarningRule = earningRuleRepository.findById(earningRule.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedEarningRule are not directly saved in db
        em.detach(updatedEarningRule);
        updatedEarningRule
            .name(UPDATED_NAME)
            .amountPerPoint(UPDATED_AMOUNT_PER_POINT)
            .timeFrom(UPDATED_TIME_FROM)
            .timeTo(UPDATED_TIME_TO)
            .validFrom(UPDATED_VALID_FROM)
            .validTo(UPDATED_VALID_TO)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(updatedEarningRule);

        restEarningRuleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, earningRuleDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(earningRuleDTO))
            )
            .andExpect(status().isOk());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedEarningRuleToMatchAllProperties(updatedEarningRule);
    }

    @Test
    @Transactional
    void putNonExistingEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, earningRuleDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(earningRuleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(earningRuleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateEarningRuleWithPatch() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the earningRule using partial update
        EarningRule partialUpdatedEarningRule = new EarningRule();
        partialUpdatedEarningRule.setId(earningRule.getId());

        partialUpdatedEarningRule
            .amountPerPoint(UPDATED_AMOUNT_PER_POINT)
            .validFrom(UPDATED_VALID_FROM)
            .validTo(UPDATED_VALID_TO)
            .status(UPDATED_STATUS);

        restEarningRuleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedEarningRule.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedEarningRule))
            )
            .andExpect(status().isOk());

        // Validate the EarningRule in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertEarningRuleUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedEarningRule, earningRule),
            getPersistedEarningRule(earningRule)
        );
    }

    @Test
    @Transactional
    void fullUpdateEarningRuleWithPatch() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the earningRule using partial update
        EarningRule partialUpdatedEarningRule = new EarningRule();
        partialUpdatedEarningRule.setId(earningRule.getId());

        partialUpdatedEarningRule
            .name(UPDATED_NAME)
            .amountPerPoint(UPDATED_AMOUNT_PER_POINT)
            .timeFrom(UPDATED_TIME_FROM)
            .timeTo(UPDATED_TIME_TO)
            .validFrom(UPDATED_VALID_FROM)
            .validTo(UPDATED_VALID_TO)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);

        restEarningRuleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedEarningRule.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedEarningRule))
            )
            .andExpect(status().isOk());

        // Validate the EarningRule in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertEarningRuleUpdatableFieldsEquals(partialUpdatedEarningRule, getPersistedEarningRule(partialUpdatedEarningRule));
    }

    @Test
    @Transactional
    void patchNonExistingEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, earningRuleDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(earningRuleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(earningRuleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamEarningRule() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        earningRule.setId(longCount.incrementAndGet());

        // Create the EarningRule
        EarningRuleDTO earningRuleDTO = earningRuleMapper.toDto(earningRule);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restEarningRuleMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(earningRuleDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the EarningRule in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteEarningRule() throws Exception {
        // Initialize the database
        insertedEarningRule = earningRuleRepository.saveAndFlush(earningRule);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the earningRule
        restEarningRuleMockMvc
            .perform(delete(ENTITY_API_URL_ID, earningRule.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return earningRuleRepository.count();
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

    protected EarningRule getPersistedEarningRule(EarningRule earningRule) {
        return earningRuleRepository.findById(earningRule.getId()).orElseThrow();
    }

    protected void assertPersistedEarningRuleToMatchAllProperties(EarningRule expectedEarningRule) {
        assertEarningRuleAllPropertiesEquals(expectedEarningRule, getPersistedEarningRule(expectedEarningRule));
    }

    protected void assertPersistedEarningRuleToMatchUpdatableProperties(EarningRule expectedEarningRule) {
        assertEarningRuleAllUpdatablePropertiesEquals(expectedEarningRule, getPersistedEarningRule(expectedEarningRule));
    }
}
