package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.RewardAsserts.*;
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
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.service.dto.RewardDTO;
import vn.edu.uit.loyalty.service.mapper.RewardMapper;

/**
 * Integration tests for the {@link RewardResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class RewardResourceIT {

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final String DEFAULT_DESCRIPTION = "AAAAAAAAAA";
    private static final String UPDATED_DESCRIPTION = "BBBBBBBBBB";

    private static final DiscountType DEFAULT_DISCOUNT_TYPE = DiscountType.PERCENT;
    private static final DiscountType UPDATED_DISCOUNT_TYPE = DiscountType.FIXED;

    private static final BigDecimal DEFAULT_DISCOUNT_VALUE = new BigDecimal(1);
    private static final BigDecimal UPDATED_DISCOUNT_VALUE = new BigDecimal(2);
    private static final BigDecimal SMALLER_DISCOUNT_VALUE = new BigDecimal(1 - 1);

    private static final BigDecimal DEFAULT_MIN_INVOICE_AMOUNT = new BigDecimal(1);
    private static final BigDecimal UPDATED_MIN_INVOICE_AMOUNT = new BigDecimal(2);
    private static final BigDecimal SMALLER_MIN_INVOICE_AMOUNT = new BigDecimal(1 - 1);

    private static final Integer DEFAULT_POINTS_REQUIRED = 1;
    private static final Integer UPDATED_POINTS_REQUIRED = 2;
    private static final Integer SMALLER_POINTS_REQUIRED = 1 - 1;

    private static final Integer DEFAULT_STOCK_QUANTITY = 1;
    private static final Integer UPDATED_STOCK_QUANTITY = 2;
    private static final Integer SMALLER_STOCK_QUANTITY = 1 - 1;

    private static final Integer DEFAULT_VALIDITY_DAYS = 1;
    private static final Integer UPDATED_VALIDITY_DAYS = 2;
    private static final Integer SMALLER_VALIDITY_DAYS = 1 - 1;

    private static final RewardStatus DEFAULT_STATUS = RewardStatus.ACTIVE;
    private static final RewardStatus UPDATED_STATUS = RewardStatus.INACTIVE;

    private static final Long DEFAULT_VERSION = 1L;
    private static final Long UPDATED_VERSION = 2L;
    private static final Long SMALLER_VERSION = 1L - 1L;

    private static final String ENTITY_API_URL = "/api/rewards";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private RewardMapper rewardMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restRewardMockMvc;

    private Reward reward;

    private Reward insertedReward;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Reward createEntity() {
        return new Reward()
            .name(DEFAULT_NAME)
            .description(DEFAULT_DESCRIPTION)
            .discountType(DEFAULT_DISCOUNT_TYPE)
            .discountValue(DEFAULT_DISCOUNT_VALUE)
            .minInvoiceAmount(DEFAULT_MIN_INVOICE_AMOUNT)
            .pointsRequired(DEFAULT_POINTS_REQUIRED)
            .stockQuantity(DEFAULT_STOCK_QUANTITY)
            .validityDays(DEFAULT_VALIDITY_DAYS)
            .status(DEFAULT_STATUS)
            .version(DEFAULT_VERSION);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Reward createUpdatedEntity() {
        return new Reward()
            .name(UPDATED_NAME)
            .description(UPDATED_DESCRIPTION)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .pointsRequired(UPDATED_POINTS_REQUIRED)
            .stockQuantity(UPDATED_STOCK_QUANTITY)
            .validityDays(UPDATED_VALIDITY_DAYS)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);
    }

    @BeforeEach
    void initTest() {
        reward = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedReward != null) {
            rewardRepository.delete(insertedReward);
            insertedReward = null;
        }
    }

    @Test
    @Transactional
    void createReward() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);
        var returnedRewardDTO = om.readValue(
            restRewardMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            RewardDTO.class
        );

        // Validate the Reward in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedReward = rewardMapper.toEntity(returnedRewardDTO);
        assertRewardUpdatableFieldsEquals(returnedReward, getPersistedReward(returnedReward));

        insertedReward = returnedReward;
    }

    @Test
    @Transactional
    void createRewardWithExistingId() throws Exception {
        // Create the Reward with an existing ID
        reward.setId(1L);
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setName(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkDiscountTypeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setDiscountType(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkDiscountValueIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setDiscountValue(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPointsRequiredIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setPointsRequired(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStockQuantityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setStockQuantity(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkValidityDaysIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setValidityDays(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStatusIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        reward.setStatus(null);

        // Create the Reward, which fails.
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        restRewardMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllRewards() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList
        restRewardMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(reward.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].description").value(hasItem(DEFAULT_DESCRIPTION)))
            .andExpect(jsonPath("$.[*].discountType").value(hasItem(DEFAULT_DISCOUNT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].discountValue").value(hasItem(sameNumber(DEFAULT_DISCOUNT_VALUE))))
            .andExpect(jsonPath("$.[*].minInvoiceAmount").value(hasItem(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT))))
            .andExpect(jsonPath("$.[*].pointsRequired").value(hasItem(DEFAULT_POINTS_REQUIRED)))
            .andExpect(jsonPath("$.[*].stockQuantity").value(hasItem(DEFAULT_STOCK_QUANTITY)))
            .andExpect(jsonPath("$.[*].validityDays").value(hasItem(DEFAULT_VALIDITY_DAYS)))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));
    }

    @Test
    @Transactional
    void getReward() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get the reward
        restRewardMockMvc
            .perform(get(ENTITY_API_URL_ID, reward.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(reward.getId().intValue()))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.description").value(DEFAULT_DESCRIPTION))
            .andExpect(jsonPath("$.discountType").value(DEFAULT_DISCOUNT_TYPE.toString()))
            .andExpect(jsonPath("$.discountValue").value(sameNumber(DEFAULT_DISCOUNT_VALUE)))
            .andExpect(jsonPath("$.minInvoiceAmount").value(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT)))
            .andExpect(jsonPath("$.pointsRequired").value(DEFAULT_POINTS_REQUIRED))
            .andExpect(jsonPath("$.stockQuantity").value(DEFAULT_STOCK_QUANTITY))
            .andExpect(jsonPath("$.validityDays").value(DEFAULT_VALIDITY_DAYS))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.toString()))
            .andExpect(jsonPath("$.version").value(DEFAULT_VERSION.intValue()));
    }

    @Test
    @Transactional
    void getRewardsByIdFiltering() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        Long id = reward.getId();

        defaultRewardFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultRewardFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultRewardFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllRewardsByNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where name equals to
        defaultRewardFiltering("name.equals=" + DEFAULT_NAME, "name.equals=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllRewardsByNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where name in
        defaultRewardFiltering("name.in=" + DEFAULT_NAME + "," + UPDATED_NAME, "name.in=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllRewardsByNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where name is not null
        defaultRewardFiltering("name.specified=true", "name.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByNameContainsSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where name contains
        defaultRewardFiltering("name.contains=" + DEFAULT_NAME, "name.contains=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllRewardsByNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where name does not contain
        defaultRewardFiltering("name.doesNotContain=" + UPDATED_NAME, "name.doesNotContain=" + DEFAULT_NAME);
    }

    @Test
    @Transactional
    void getAllRewardsByDescriptionIsEqualToSomething() throws Exception {
        defaultRewardFiltering("description.equals=" + DEFAULT_DESCRIPTION, "description.equals=" + UPDATED_DESCRIPTION);
    }

    @Test
    @Transactional
    void getAllRewardsByDescriptionIsInShouldWork() throws Exception {
        defaultRewardFiltering(
            "description.in=" + DEFAULT_DESCRIPTION + "," + UPDATED_DESCRIPTION,
            "description.in=" + UPDATED_DESCRIPTION
        );
    }

    @Test
    @Transactional
    void getAllRewardsByDescriptionIsNullOrNotNull() throws Exception {
        defaultRewardFiltering("description.specified=true", "description.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByDescriptionContainsSomething() throws Exception {
        defaultRewardFiltering("description.contains=" + DEFAULT_DESCRIPTION, "description.contains=" + UPDATED_DESCRIPTION);
    }

    @Test
    @Transactional
    void getAllRewardsByDescriptionNotContainsSomething() throws Exception {
        defaultRewardFiltering("description.doesNotContain=" + UPDATED_DESCRIPTION, "description.doesNotContain=" + DEFAULT_DESCRIPTION);
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountTypeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountType equals to
        defaultRewardFiltering("discountType.equals=" + DEFAULT_DISCOUNT_TYPE, "discountType.equals=" + UPDATED_DISCOUNT_TYPE);
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountTypeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountType in
        defaultRewardFiltering(
            "discountType.in=" + DEFAULT_DISCOUNT_TYPE + "," + UPDATED_DISCOUNT_TYPE,
            "discountType.in=" + UPDATED_DISCOUNT_TYPE
        );
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountTypeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountType is not null
        defaultRewardFiltering("discountType.specified=true", "discountType.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue equals to
        defaultRewardFiltering("discountValue.equals=" + DEFAULT_DISCOUNT_VALUE, "discountValue.equals=" + UPDATED_DISCOUNT_VALUE);
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue in
        defaultRewardFiltering(
            "discountValue.in=" + DEFAULT_DISCOUNT_VALUE + "," + UPDATED_DISCOUNT_VALUE,
            "discountValue.in=" + UPDATED_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue is not null
        defaultRewardFiltering("discountValue.specified=true", "discountValue.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue is greater than or equal to
        defaultRewardFiltering(
            "discountValue.greaterThanOrEqual=" + DEFAULT_DISCOUNT_VALUE,
            "discountValue.greaterThanOrEqual=" + UPDATED_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue is less than or equal to
        defaultRewardFiltering(
            "discountValue.lessThanOrEqual=" + DEFAULT_DISCOUNT_VALUE,
            "discountValue.lessThanOrEqual=" + SMALLER_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue is less than
        defaultRewardFiltering("discountValue.lessThan=" + UPDATED_DISCOUNT_VALUE, "discountValue.lessThan=" + DEFAULT_DISCOUNT_VALUE);
    }

    @Test
    @Transactional
    void getAllRewardsByDiscountValueIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where discountValue is greater than
        defaultRewardFiltering(
            "discountValue.greaterThan=" + SMALLER_DISCOUNT_VALUE,
            "discountValue.greaterThan=" + DEFAULT_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount equals to
        defaultRewardFiltering(
            "minInvoiceAmount.equals=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.equals=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount in
        defaultRewardFiltering(
            "minInvoiceAmount.in=" + DEFAULT_MIN_INVOICE_AMOUNT + "," + UPDATED_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.in=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount is not null
        defaultRewardFiltering("minInvoiceAmount.specified=true", "minInvoiceAmount.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount is greater than or equal to
        defaultRewardFiltering(
            "minInvoiceAmount.greaterThanOrEqual=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.greaterThanOrEqual=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount is less than or equal to
        defaultRewardFiltering(
            "minInvoiceAmount.lessThanOrEqual=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.lessThanOrEqual=" + SMALLER_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount is less than
        defaultRewardFiltering(
            "minInvoiceAmount.lessThan=" + UPDATED_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.lessThan=" + DEFAULT_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByMinInvoiceAmountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where minInvoiceAmount is greater than
        defaultRewardFiltering(
            "minInvoiceAmount.greaterThan=" + SMALLER_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.greaterThan=" + DEFAULT_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired equals to
        defaultRewardFiltering("pointsRequired.equals=" + DEFAULT_POINTS_REQUIRED, "pointsRequired.equals=" + UPDATED_POINTS_REQUIRED);
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired in
        defaultRewardFiltering(
            "pointsRequired.in=" + DEFAULT_POINTS_REQUIRED + "," + UPDATED_POINTS_REQUIRED,
            "pointsRequired.in=" + UPDATED_POINTS_REQUIRED
        );
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired is not null
        defaultRewardFiltering("pointsRequired.specified=true", "pointsRequired.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired is greater than or equal to
        defaultRewardFiltering(
            "pointsRequired.greaterThanOrEqual=" + DEFAULT_POINTS_REQUIRED,
            "pointsRequired.greaterThanOrEqual=" + UPDATED_POINTS_REQUIRED
        );
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired is less than or equal to
        defaultRewardFiltering(
            "pointsRequired.lessThanOrEqual=" + DEFAULT_POINTS_REQUIRED,
            "pointsRequired.lessThanOrEqual=" + SMALLER_POINTS_REQUIRED
        );
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired is less than
        defaultRewardFiltering("pointsRequired.lessThan=" + UPDATED_POINTS_REQUIRED, "pointsRequired.lessThan=" + DEFAULT_POINTS_REQUIRED);
    }

    @Test
    @Transactional
    void getAllRewardsByPointsRequiredIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where pointsRequired is greater than
        defaultRewardFiltering(
            "pointsRequired.greaterThan=" + SMALLER_POINTS_REQUIRED,
            "pointsRequired.greaterThan=" + DEFAULT_POINTS_REQUIRED
        );
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity equals to
        defaultRewardFiltering("stockQuantity.equals=" + DEFAULT_STOCK_QUANTITY, "stockQuantity.equals=" + UPDATED_STOCK_QUANTITY);
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity in
        defaultRewardFiltering(
            "stockQuantity.in=" + DEFAULT_STOCK_QUANTITY + "," + UPDATED_STOCK_QUANTITY,
            "stockQuantity.in=" + UPDATED_STOCK_QUANTITY
        );
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity is not null
        defaultRewardFiltering("stockQuantity.specified=true", "stockQuantity.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity is greater than or equal to
        defaultRewardFiltering(
            "stockQuantity.greaterThanOrEqual=" + DEFAULT_STOCK_QUANTITY,
            "stockQuantity.greaterThanOrEqual=" + UPDATED_STOCK_QUANTITY
        );
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity is less than or equal to
        defaultRewardFiltering(
            "stockQuantity.lessThanOrEqual=" + DEFAULT_STOCK_QUANTITY,
            "stockQuantity.lessThanOrEqual=" + SMALLER_STOCK_QUANTITY
        );
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity is less than
        defaultRewardFiltering("stockQuantity.lessThan=" + UPDATED_STOCK_QUANTITY, "stockQuantity.lessThan=" + DEFAULT_STOCK_QUANTITY);
    }

    @Test
    @Transactional
    void getAllRewardsByStockQuantityIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where stockQuantity is greater than
        defaultRewardFiltering(
            "stockQuantity.greaterThan=" + SMALLER_STOCK_QUANTITY,
            "stockQuantity.greaterThan=" + DEFAULT_STOCK_QUANTITY
        );
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays equals to
        defaultRewardFiltering("validityDays.equals=" + DEFAULT_VALIDITY_DAYS, "validityDays.equals=" + UPDATED_VALIDITY_DAYS);
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays in
        defaultRewardFiltering(
            "validityDays.in=" + DEFAULT_VALIDITY_DAYS + "," + UPDATED_VALIDITY_DAYS,
            "validityDays.in=" + UPDATED_VALIDITY_DAYS
        );
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays is not null
        defaultRewardFiltering("validityDays.specified=true", "validityDays.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays is greater than or equal to
        defaultRewardFiltering(
            "validityDays.greaterThanOrEqual=" + DEFAULT_VALIDITY_DAYS,
            "validityDays.greaterThanOrEqual=" + UPDATED_VALIDITY_DAYS
        );
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays is less than or equal to
        defaultRewardFiltering(
            "validityDays.lessThanOrEqual=" + DEFAULT_VALIDITY_DAYS,
            "validityDays.lessThanOrEqual=" + SMALLER_VALIDITY_DAYS
        );
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays is less than
        defaultRewardFiltering("validityDays.lessThan=" + UPDATED_VALIDITY_DAYS, "validityDays.lessThan=" + DEFAULT_VALIDITY_DAYS);
    }

    @Test
    @Transactional
    void getAllRewardsByValidityDaysIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where validityDays is greater than
        defaultRewardFiltering("validityDays.greaterThan=" + SMALLER_VALIDITY_DAYS, "validityDays.greaterThan=" + DEFAULT_VALIDITY_DAYS);
    }

    @Test
    @Transactional
    void getAllRewardsByStatusIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where status equals to
        defaultRewardFiltering("status.equals=" + DEFAULT_STATUS, "status.equals=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllRewardsByStatusIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where status in
        defaultRewardFiltering("status.in=" + DEFAULT_STATUS + "," + UPDATED_STATUS, "status.in=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllRewardsByStatusIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where status is not null
        defaultRewardFiltering("status.specified=true", "status.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version equals to
        defaultRewardFiltering("version.equals=" + DEFAULT_VERSION, "version.equals=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsInShouldWork() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version in
        defaultRewardFiltering("version.in=" + DEFAULT_VERSION + "," + UPDATED_VERSION, "version.in=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version is not null
        defaultRewardFiltering("version.specified=true", "version.specified=false");
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version is greater than or equal to
        defaultRewardFiltering("version.greaterThanOrEqual=" + DEFAULT_VERSION, "version.greaterThanOrEqual=" + UPDATED_VERSION);
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version is less than or equal to
        defaultRewardFiltering("version.lessThanOrEqual=" + DEFAULT_VERSION, "version.lessThanOrEqual=" + SMALLER_VERSION);
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version is less than
        defaultRewardFiltering("version.lessThan=" + UPDATED_VERSION, "version.lessThan=" + DEFAULT_VERSION);
    }

    @Test
    @Transactional
    void getAllRewardsByVersionIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        // Get all the rewardList where version is greater than
        defaultRewardFiltering("version.greaterThan=" + SMALLER_VERSION, "version.greaterThan=" + DEFAULT_VERSION);
    }

    private void defaultRewardFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultRewardShouldBeFound(shouldBeFound);
        defaultRewardShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultRewardShouldBeFound(String filter) throws Exception {
        restRewardMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(reward.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].description").value(hasItem(DEFAULT_DESCRIPTION)))
            .andExpect(jsonPath("$.[*].discountType").value(hasItem(DEFAULT_DISCOUNT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].discountValue").value(hasItem(sameNumber(DEFAULT_DISCOUNT_VALUE))))
            .andExpect(jsonPath("$.[*].minInvoiceAmount").value(hasItem(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT))))
            .andExpect(jsonPath("$.[*].pointsRequired").value(hasItem(DEFAULT_POINTS_REQUIRED)))
            .andExpect(jsonPath("$.[*].stockQuantity").value(hasItem(DEFAULT_STOCK_QUANTITY)))
            .andExpect(jsonPath("$.[*].validityDays").value(hasItem(DEFAULT_VALIDITY_DAYS)))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION.intValue())));

        // Check, that the count call also returns 1
        restRewardMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultRewardShouldNotBeFound(String filter) throws Exception {
        restRewardMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restRewardMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingReward() throws Exception {
        // Get the reward
        restRewardMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingReward() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the reward
        Reward updatedReward = rewardRepository.findById(reward.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedReward are not directly saved in db
        em.detach(updatedReward);
        updatedReward
            .name(UPDATED_NAME)
            .description(UPDATED_DESCRIPTION)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .pointsRequired(UPDATED_POINTS_REQUIRED)
            .stockQuantity(UPDATED_STOCK_QUANTITY)
            .validityDays(UPDATED_VALIDITY_DAYS)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);
        RewardDTO rewardDTO = rewardMapper.toDto(updatedReward);

        restRewardMockMvc
            .perform(
                put(ENTITY_API_URL_ID, rewardDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO))
            )
            .andExpect(status().isOk());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedRewardToMatchAllProperties(updatedReward);
    }

    @Test
    @Transactional
    void putNonExistingReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(
                put(ENTITY_API_URL_ID, rewardDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(rewardDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateRewardWithPatch() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the reward using partial update
        Reward partialUpdatedReward = new Reward();
        partialUpdatedReward.setId(reward.getId());

        partialUpdatedReward
            .name(UPDATED_NAME)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .pointsRequired(UPDATED_POINTS_REQUIRED)
            .stockQuantity(UPDATED_STOCK_QUANTITY)
            .validityDays(UPDATED_VALIDITY_DAYS)
            .version(UPDATED_VERSION);

        restRewardMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedReward.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedReward))
            )
            .andExpect(status().isOk());

        // Validate the Reward in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRewardUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedReward, reward), getPersistedReward(reward));
    }

    @Test
    @Transactional
    void fullUpdateRewardWithPatch() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the reward using partial update
        Reward partialUpdatedReward = new Reward();
        partialUpdatedReward.setId(reward.getId());

        partialUpdatedReward
            .name(UPDATED_NAME)
            .description(UPDATED_DESCRIPTION)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .pointsRequired(UPDATED_POINTS_REQUIRED)
            .stockQuantity(UPDATED_STOCK_QUANTITY)
            .validityDays(UPDATED_VALIDITY_DAYS)
            .status(UPDATED_STATUS)
            .version(UPDATED_VERSION);

        restRewardMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedReward.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedReward))
            )
            .andExpect(status().isOk());

        // Validate the Reward in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRewardUpdatableFieldsEquals(partialUpdatedReward, getPersistedReward(partialUpdatedReward));
    }

    @Test
    @Transactional
    void patchNonExistingReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, rewardDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(rewardDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(rewardDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamReward() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        reward.setId(longCount.incrementAndGet());

        // Create the Reward
        RewardDTO rewardDTO = rewardMapper.toDto(reward);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRewardMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(rewardDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Reward in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteReward() throws Exception {
        // Initialize the database
        insertedReward = rewardRepository.saveAndFlush(reward);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the reward
        restRewardMockMvc
            .perform(delete(ENTITY_API_URL_ID, reward.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return rewardRepository.count();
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

    protected Reward getPersistedReward(Reward reward) {
        return rewardRepository.findById(reward.getId()).orElseThrow();
    }

    protected void assertPersistedRewardToMatchAllProperties(Reward expectedReward) {
        assertRewardAllPropertiesEquals(expectedReward, getPersistedReward(expectedReward));
    }

    protected void assertPersistedRewardToMatchUpdatableProperties(Reward expectedReward) {
        assertRewardAllUpdatablePropertiesEquals(expectedReward, getPersistedReward(expectedReward));
    }
}
