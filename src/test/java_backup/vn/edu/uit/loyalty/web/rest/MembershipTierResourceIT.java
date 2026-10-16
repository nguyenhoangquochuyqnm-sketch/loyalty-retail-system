package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.MembershipTierAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.service.mapper.MembershipTierMapper;

/**
 * Integration tests for the {@link MembershipTierResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class MembershipTierResourceIT {

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final Integer DEFAULT_RANK_ORDER = 1;
    private static final Integer UPDATED_RANK_ORDER = 2;
    private static final Integer SMALLER_RANK_ORDER = 1 - 1;

    private static final BigDecimal DEFAULT_THRESHOLD = new BigDecimal(1);
    private static final BigDecimal UPDATED_THRESHOLD = new BigDecimal(2);
    private static final BigDecimal SMALLER_THRESHOLD = new BigDecimal(1 - 1);

    private static final BigDecimal DEFAULT_POINT_MULTIPLIER = new BigDecimal(1);
    private static final BigDecimal UPDATED_POINT_MULTIPLIER = new BigDecimal(2);
    private static final BigDecimal SMALLER_POINT_MULTIPLIER = new BigDecimal(1 - 1);

    private static final Integer DEFAULT_EVALUATION_MONTHS = 1;
    private static final Integer UPDATED_EVALUATION_MONTHS = 2;
    private static final Integer SMALLER_EVALUATION_MONTHS = 1 - 1;

    private static final String DEFAULT_BENEFITS = "AAAAAAAAAA";
    private static final String UPDATED_BENEFITS = "BBBBBBBBBB";

    private static final Boolean DEFAULT_IS_ACTIVE = false;
    private static final Boolean UPDATED_IS_ACTIVE = true;

    private static final Long DEFAULT_VERSION = 1L;
    private static final Long UPDATED_VERSION = 2L;
    private static final Long SMALLER_VERSION = 1L - 1L;

    private static final String ENTITY_API_URL = "/api/membership-tiers";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private MembershipTierRepository membershipTierRepository;

    @Autowired
    private MembershipTierMapper membershipTierMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restMembershipTierMockMvc;

    private MembershipTier membershipTier;

    private MembershipTier insertedMembershipTier;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static MembershipTier createEntity() {
        return new MembershipTier()
            .name(DEFAULT_NAME)
            .rankOrder(DEFAULT_RANK_ORDER)
            .threshold(DEFAULT_THRESHOLD)
            .pointMultiplier(DEFAULT_POINT_MULTIPLIER)
            .evaluationMonths(DEFAULT_EVALUATION_MONTHS)
            .benefits(DEFAULT_BENEFITS)
            .isActive(DEFAULT_IS_ACTIVE)
            .version(DEFAULT_VERSION);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static MembershipTier createUpdatedEntity() {
        return new MembershipTier()
            .name(UPDATED_NAME)
            .rankOrder(UPDATED_RANK_ORDER)
            .threshold(UPDATED_THRESHOLD)
            .pointMultiplier(UPDATED_POINT_MULTIPLIER)
            .evaluationMonths(UPDATED_EVALUATION_MONTHS)
            .benefits(UPDATED_BENEFITS)
            .isActive(UPDATED_IS_ACTIVE)
            .version(UPDATED_VERSION);
    }

    @BeforeEach
    void initTest() {
        membershipTier = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedMembershipTier != null) {
            membershipTierRepository.delete(insertedMembershipTier);
            insertedMembershipTier = null;
        }
    }

    @Test
    @Transactional
    void createMembershipTier() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);
        var returnedMembershipTierDTO = om.readValue(
            restMembershipTierMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            MembershipTierDTO.class
        );

        // Validate the MembershipTier in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedMembershipTier = membershipTierMapper.toEntity(returnedMembershipTierDTO);
        assertMembershipTierUpdatableFieldsEquals(returnedMembershipTier, getPersistedMembershipTier(returnedMembershipTier));

        insertedMembershipTier = returnedMembershipTier;
    }

    @Test
    @Transactional
    void createMembershipTierWithExistingId() throws Exception {
        // Create the MembershipTier with an existing ID
        membershipTier.setId(1L);
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setName(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkRankOrderIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setRankOrder(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkThresholdIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setThreshold(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPointMultiplierIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setPointMultiplier(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkEvaluationMonthsIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setEvaluationMonths(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkIsActiveIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        membershipTier.setIsActive(null);

        // Create the MembershipTier, which fails.
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        restMembershipTierMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllMembershipTiers() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(membershipTier.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].rankOrder").value(hasItem(DEFAULT_RANK_ORDER)))
            .andExpect(jsonPath("$.[*].threshold").value(hasItem(sameNumber(DEFAULT_THRESHOLD))))
            .andExpect(jsonPath("$.[*].pointMultiplier").value(hasItem(sameNumber(DEFAULT_POINT_MULTIPLIER))))
            .andExpect(jsonPath("$.[*].evaluationMonths").value(hasItem(DEFAULT_EVALUATION_MONTHS)))
            .andExpect(jsonPath("$.[*].benefits").value(hasItem(DEFAULT_BENEFITS)))
            .andExpect(jsonPath("$.[*].isActive").value(hasItem(DEFAULT_IS_ACTIVE)))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));
    }

    @Test
    @Transactional
    void getMembershipTier() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get the membershipTier
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL_ID, membershipTier.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(membershipTier.getId().intValue()))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.rankOrder").value(DEFAULT_RANK_ORDER))
            .andExpect(jsonPath("$.threshold").value(sameNumber(DEFAULT_THRESHOLD)))
            .andExpect(jsonPath("$.pointMultiplier").value(sameNumber(DEFAULT_POINT_MULTIPLIER)))
            .andExpect(jsonPath("$.evaluationMonths").value(DEFAULT_EVALUATION_MONTHS))
            .andExpect(jsonPath("$.benefits").value(DEFAULT_BENEFITS))
            .andExpect(jsonPath("$.isActive").value(DEFAULT_IS_ACTIVE))
            .andExpect(jsonPath("$.version").value(DEFAULT_VERSION.intValue()));
    }

    @Test
    @Transactional
    void getMembershipTiersByIdFiltering() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        Long id = membershipTier.getId();

        defaultMembershipTierFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultMembershipTierFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultMembershipTierFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where name equals to
        defaultMembershipTierFiltering("name.equals=" + DEFAULT_NAME, "name.equals=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where name in
        defaultMembershipTierFiltering("name.in=" + DEFAULT_NAME + "," + UPDATED_NAME, "name.in=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where name is not null
        defaultMembershipTierFiltering("name.specified=true", "name.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByNameContainsSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where name contains
        defaultMembershipTierFiltering("name.contains=" + DEFAULT_NAME, "name.contains=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where name does not contain
        defaultMembershipTierFiltering("name.doesNotContain=" + UPDATED_NAME, "name.doesNotContain=" + DEFAULT_NAME);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder equals to
        defaultMembershipTierFiltering("rankOrder.equals=" + DEFAULT_RANK_ORDER, "rankOrder.equals=" + UPDATED_RANK_ORDER);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder in
        defaultMembershipTierFiltering(
            "rankOrder.in=" + DEFAULT_RANK_ORDER + "," + UPDATED_RANK_ORDER,
            "rankOrder.in=" + UPDATED_RANK_ORDER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder is not null
        defaultMembershipTierFiltering("rankOrder.specified=true", "rankOrder.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder is greater than or equal to
        defaultMembershipTierFiltering(
            "rankOrder.greaterThanOrEqual=" + DEFAULT_RANK_ORDER,
            "rankOrder.greaterThanOrEqual=" + UPDATED_RANK_ORDER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder is less than or equal to
        defaultMembershipTierFiltering(
            "rankOrder.lessThanOrEqual=" + DEFAULT_RANK_ORDER,
            "rankOrder.lessThanOrEqual=" + SMALLER_RANK_ORDER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder is less than
        defaultMembershipTierFiltering("rankOrder.lessThan=" + UPDATED_RANK_ORDER, "rankOrder.lessThan=" + DEFAULT_RANK_ORDER);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByRankOrderIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where rankOrder is greater than
        defaultMembershipTierFiltering("rankOrder.greaterThan=" + SMALLER_RANK_ORDER, "rankOrder.greaterThan=" + DEFAULT_RANK_ORDER);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold equals to
        defaultMembershipTierFiltering("threshold.equals=" + DEFAULT_THRESHOLD, "threshold.equals=" + UPDATED_THRESHOLD);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold in
        defaultMembershipTierFiltering("threshold.in=" + DEFAULT_THRESHOLD + "," + UPDATED_THRESHOLD, "threshold.in=" + UPDATED_THRESHOLD);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold is not null
        defaultMembershipTierFiltering("threshold.specified=true", "threshold.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold is greater than or equal to
        defaultMembershipTierFiltering(
            "threshold.greaterThanOrEqual=" + DEFAULT_THRESHOLD,
            "threshold.greaterThanOrEqual=" + UPDATED_THRESHOLD
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold is less than or equal to
        defaultMembershipTierFiltering("threshold.lessThanOrEqual=" + DEFAULT_THRESHOLD, "threshold.lessThanOrEqual=" + SMALLER_THRESHOLD);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold is less than
        defaultMembershipTierFiltering("threshold.lessThan=" + UPDATED_THRESHOLD, "threshold.lessThan=" + DEFAULT_THRESHOLD);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByThresholdIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where threshold is greater than
        defaultMembershipTierFiltering("threshold.greaterThan=" + SMALLER_THRESHOLD, "threshold.greaterThan=" + DEFAULT_THRESHOLD);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier equals to
        defaultMembershipTierFiltering(
            "pointMultiplier.equals=" + DEFAULT_POINT_MULTIPLIER,
            "pointMultiplier.equals=" + UPDATED_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier in
        defaultMembershipTierFiltering(
            "pointMultiplier.in=" + DEFAULT_POINT_MULTIPLIER + "," + UPDATED_POINT_MULTIPLIER,
            "pointMultiplier.in=" + UPDATED_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier is not null
        defaultMembershipTierFiltering("pointMultiplier.specified=true", "pointMultiplier.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier is greater than or equal to
        defaultMembershipTierFiltering(
            "pointMultiplier.greaterThanOrEqual=" + DEFAULT_POINT_MULTIPLIER,
            "pointMultiplier.greaterThanOrEqual=" + UPDATED_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier is less than or equal to
        defaultMembershipTierFiltering(
            "pointMultiplier.lessThanOrEqual=" + DEFAULT_POINT_MULTIPLIER,
            "pointMultiplier.lessThanOrEqual=" + SMALLER_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier is less than
        defaultMembershipTierFiltering(
            "pointMultiplier.lessThan=" + UPDATED_POINT_MULTIPLIER,
            "pointMultiplier.lessThan=" + DEFAULT_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByPointMultiplierIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where pointMultiplier is greater than
        defaultMembershipTierFiltering(
            "pointMultiplier.greaterThan=" + SMALLER_POINT_MULTIPLIER,
            "pointMultiplier.greaterThan=" + DEFAULT_POINT_MULTIPLIER
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths equals to
        defaultMembershipTierFiltering(
            "evaluationMonths.equals=" + DEFAULT_EVALUATION_MONTHS,
            "evaluationMonths.equals=" + UPDATED_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths in
        defaultMembershipTierFiltering(
            "evaluationMonths.in=" + DEFAULT_EVALUATION_MONTHS + "," + UPDATED_EVALUATION_MONTHS,
            "evaluationMonths.in=" + UPDATED_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths is not null
        defaultMembershipTierFiltering("evaluationMonths.specified=true", "evaluationMonths.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths is greater than or equal to
        defaultMembershipTierFiltering(
            "evaluationMonths.greaterThanOrEqual=" + DEFAULT_EVALUATION_MONTHS,
            "evaluationMonths.greaterThanOrEqual=" + UPDATED_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths is less than or equal to
        defaultMembershipTierFiltering(
            "evaluationMonths.lessThanOrEqual=" + DEFAULT_EVALUATION_MONTHS,
            "evaluationMonths.lessThanOrEqual=" + SMALLER_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths is less than
        defaultMembershipTierFiltering(
            "evaluationMonths.lessThan=" + UPDATED_EVALUATION_MONTHS,
            "evaluationMonths.lessThan=" + DEFAULT_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByEvaluationMonthsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where evaluationMonths is greater than
        defaultMembershipTierFiltering(
            "evaluationMonths.greaterThan=" + SMALLER_EVALUATION_MONTHS,
            "evaluationMonths.greaterThan=" + DEFAULT_EVALUATION_MONTHS
        );
    }

    @Test
    @Transactional
    void getAllMembershipTiersByBenefitsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where benefits equals to
        defaultMembershipTierFiltering("benefits.equals=" + DEFAULT_BENEFITS, "benefits.equals=" + UPDATED_BENEFITS);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByBenefitsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where benefits in
        defaultMembershipTierFiltering("benefits.in=" + DEFAULT_BENEFITS + "," + UPDATED_BENEFITS, "benefits.in=" + UPDATED_BENEFITS);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByBenefitsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where benefits is not null
        defaultMembershipTierFiltering("benefits.specified=true", "benefits.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByBenefitsContainsSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where benefits contains
        defaultMembershipTierFiltering("benefits.contains=" + DEFAULT_BENEFITS, "benefits.contains=" + UPDATED_BENEFITS);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByBenefitsNotContainsSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where benefits does not contain
        defaultMembershipTierFiltering("benefits.doesNotContain=" + UPDATED_BENEFITS, "benefits.doesNotContain=" + DEFAULT_BENEFITS);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByIsActiveIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where isActive equals to
        defaultMembershipTierFiltering("isActive.equals=" + DEFAULT_IS_ACTIVE, "isActive.equals=" + UPDATED_IS_ACTIVE);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByIsActiveIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where isActive in
        defaultMembershipTierFiltering("isActive.in=" + DEFAULT_IS_ACTIVE + "," + UPDATED_IS_ACTIVE, "isActive.in=" + UPDATED_IS_ACTIVE);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByIsActiveIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where isActive is not null
        defaultMembershipTierFiltering("isActive.specified=true", "isActive.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version equals to
        defaultMembershipTierFiltering("version.equals=" + DEFAULT_VERSION, "version.equals=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsInShouldWork() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version in
        defaultMembershipTierFiltering("version.in=" + DEFAULT_VERSION + "," + UPDATED_VERSION, "version.in=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version is not null
        defaultMembershipTierFiltering("version.specified=true", "version.specified=false");
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version is greater than or equal to
        defaultMembershipTierFiltering("version.greaterThanOrEqual=" + DEFAULT_VERSION, "version.greaterThanOrEqual=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version is less than or equal to
        defaultMembershipTierFiltering("version.lessThanOrEqual=" + DEFAULT_VERSION, "version.lessThanOrEqual=" + SMALLER_VERSION);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version is less than
        defaultMembershipTierFiltering("version.lessThan=" + UPDATED_VERSION, "version.lessThan=" + DEFAULT_VERSION);
    }

    @Test
    @Transactional
    void getAllMembershipTiersByVersionIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        // Get all the membershipTierList where version is greater than
        defaultMembershipTierFiltering("version.greaterThan=" + SMALLER_VERSION, "version.greaterThan=" + DEFAULT_VERSION);
    }

    private void defaultMembershipTierFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultMembershipTierShouldBeFound(shouldBeFound);
        defaultMembershipTierShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultMembershipTierShouldBeFound(String filter) throws Exception {
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(membershipTier.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].rankOrder").value(hasItem(DEFAULT_RANK_ORDER)))
            .andExpect(jsonPath("$.[*].threshold").value(hasItem(sameNumber(DEFAULT_THRESHOLD))))
            .andExpect(jsonPath("$.[*].pointMultiplier").value(hasItem(sameNumber(DEFAULT_POINT_MULTIPLIER))))
            .andExpect(jsonPath("$.[*].evaluationMonths").value(hasItem(DEFAULT_EVALUATION_MONTHS)))
            .andExpect(jsonPath("$.[*].benefits").value(hasItem(DEFAULT_BENEFITS)))
            .andExpect(jsonPath("$.[*].isActive").value(hasItem(DEFAULT_IS_ACTIVE)))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));

        // Check, that the count call also returns 1
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultMembershipTierShouldNotBeFound(String filter) throws Exception {
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restMembershipTierMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingMembershipTier() throws Exception {
        // Get the membershipTier
        restMembershipTierMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingMembershipTier() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the membershipTier
        MembershipTier updatedMembershipTier = membershipTierRepository.findById(membershipTier.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedMembershipTier are not directly saved in db
        em.detach(updatedMembershipTier);
        updatedMembershipTier
            .name(UPDATED_NAME)
            .rankOrder(UPDATED_RANK_ORDER)
            .threshold(UPDATED_THRESHOLD)
            .pointMultiplier(UPDATED_POINT_MULTIPLIER)
            .evaluationMonths(UPDATED_EVALUATION_MONTHS)
            .benefits(UPDATED_BENEFITS)
            .isActive(UPDATED_IS_ACTIVE)
            .version(UPDATED_VERSION);
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(updatedMembershipTier);

        restMembershipTierMockMvc
            .perform(
                put(ENTITY_API_URL_ID, membershipTierDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(membershipTierDTO))
            )
            .andExpect(status().isOk());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedMembershipTierToMatchAllProperties(updatedMembershipTier);
    }

    @Test
    @Transactional
    void putNonExistingMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(
                put(ENTITY_API_URL_ID, membershipTierDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(membershipTierDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(membershipTierDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateMembershipTierWithPatch() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the membershipTier using partial update
        MembershipTier partialUpdatedMembershipTier = new MembershipTier();
        partialUpdatedMembershipTier.setId(membershipTier.getId());

        partialUpdatedMembershipTier
            .rankOrder(UPDATED_RANK_ORDER)
            .threshold(UPDATED_THRESHOLD)
            .pointMultiplier(UPDATED_POINT_MULTIPLIER)
            .evaluationMonths(UPDATED_EVALUATION_MONTHS);

        restMembershipTierMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedMembershipTier.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedMembershipTier))
            )
            .andExpect(status().isOk());

        // Validate the MembershipTier in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertMembershipTierUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedMembershipTier, membershipTier),
            getPersistedMembershipTier(membershipTier)
        );
    }

    @Test
    @Transactional
    void fullUpdateMembershipTierWithPatch() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the membershipTier using partial update
        MembershipTier partialUpdatedMembershipTier = new MembershipTier();
        partialUpdatedMembershipTier.setId(membershipTier.getId());

        partialUpdatedMembershipTier
            .name(UPDATED_NAME)
            .rankOrder(UPDATED_RANK_ORDER)
            .threshold(UPDATED_THRESHOLD)
            .pointMultiplier(UPDATED_POINT_MULTIPLIER)
            .evaluationMonths(UPDATED_EVALUATION_MONTHS)
            .benefits(UPDATED_BENEFITS)
            .isActive(UPDATED_IS_ACTIVE)
            .version(UPDATED_VERSION);

        restMembershipTierMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedMembershipTier.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedMembershipTier))
            )
            .andExpect(status().isOk());

        // Validate the MembershipTier in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertMembershipTierUpdatableFieldsEquals(partialUpdatedMembershipTier, getPersistedMembershipTier(partialUpdatedMembershipTier));
    }

    @Test
    @Transactional
    void patchNonExistingMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, membershipTierDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(membershipTierDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(membershipTierDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamMembershipTier() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        membershipTier.setId(longCount.incrementAndGet());

        // Create the MembershipTier
        MembershipTierDTO membershipTierDTO = membershipTierMapper.toDto(membershipTier);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restMembershipTierMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(membershipTierDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the MembershipTier in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteMembershipTier() throws Exception {
        // Initialize the database
        insertedMembershipTier = membershipTierRepository.saveAndFlush(membershipTier);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the membershipTier
        restMembershipTierMockMvc
            .perform(delete(ENTITY_API_URL_ID, membershipTier.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return membershipTierRepository.count();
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

    protected MembershipTier getPersistedMembershipTier(MembershipTier membershipTier) {
        return membershipTierRepository.findById(membershipTier.getId()).orElseThrow();
    }

    protected void assertPersistedMembershipTierToMatchAllProperties(MembershipTier expectedMembershipTier) {
        assertMembershipTierAllPropertiesEquals(expectedMembershipTier, getPersistedMembershipTier(expectedMembershipTier));
    }

    protected void assertPersistedMembershipTierToMatchUpdatableProperties(MembershipTier expectedMembershipTier) {
        assertMembershipTierAllUpdatablePropertiesEquals(expectedMembershipTier, getPersistedMembershipTier(expectedMembershipTier));
    }
}
