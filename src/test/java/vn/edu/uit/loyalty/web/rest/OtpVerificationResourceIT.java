package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.OtpVerificationAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;

import jakarta.persistence.EntityManager;
import java.time.Instant;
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
import vn.edu.uit.loyalty.domain.OtpVerification;
import vn.edu.uit.loyalty.repository.OtpVerificationRepository;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;
import vn.edu.uit.loyalty.service.mapper.OtpVerificationMapper;

/**
 * Integration tests for the {@link OtpVerificationResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class OtpVerificationResourceIT {

    private static final String DEFAULT_EMAIL = "AAAAAAAAAA";
    private static final String UPDATED_EMAIL = "BBBBBBBBBB";

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final String DEFAULT_PASSWORD_HASH = "AAAAAAAAAA";
    private static final String UPDATED_PASSWORD_HASH = "BBBBBBBBBB";

    private static final String DEFAULT_OTP_HASH = "AAAAAAAAAA";
    private static final String UPDATED_OTP_HASH = "BBBBBBBBBB";

    private static final Integer DEFAULT_ATTEMPTS = 1;
    private static final Integer UPDATED_ATTEMPTS = 2;
    private static final Integer SMALLER_ATTEMPTS = 1 - 1;

    private static final Instant DEFAULT_EXPIRES_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_EXPIRES_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_CONSUMED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CONSUMED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/otp-verifications";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private OtpVerificationRepository otpVerificationRepository;

    @Autowired
    private OtpVerificationMapper otpVerificationMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restOtpVerificationMockMvc;

    private OtpVerification otpVerification;

    private OtpVerification insertedOtpVerification;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static OtpVerification createEntity() {
        return new OtpVerification()
            .email(DEFAULT_EMAIL)
            .name(DEFAULT_NAME)
            .passwordHash(DEFAULT_PASSWORD_HASH)
            .otpHash(DEFAULT_OTP_HASH)
            .attempts(DEFAULT_ATTEMPTS)
            .expiresAt(DEFAULT_EXPIRES_AT)
            .consumedAt(DEFAULT_CONSUMED_AT);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static OtpVerification createUpdatedEntity() {
        return new OtpVerification()
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .passwordHash(UPDATED_PASSWORD_HASH)
            .otpHash(UPDATED_OTP_HASH)
            .attempts(UPDATED_ATTEMPTS)
            .expiresAt(UPDATED_EXPIRES_AT)
            .consumedAt(UPDATED_CONSUMED_AT);
    }

    @BeforeEach
    void initTest() {
        otpVerification = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedOtpVerification != null) {
            otpVerificationRepository.delete(insertedOtpVerification);
            insertedOtpVerification = null;
        }
    }

    @Test
    @Transactional
    void createOtpVerification() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);
        var returnedOtpVerificationDTO = om.readValue(
            restOtpVerificationMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            OtpVerificationDTO.class
        );

        // Validate the OtpVerification in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedOtpVerification = otpVerificationMapper.toEntity(returnedOtpVerificationDTO);
        assertOtpVerificationUpdatableFieldsEquals(returnedOtpVerification, getPersistedOtpVerification(returnedOtpVerification));

        insertedOtpVerification = returnedOtpVerification;
    }

    @Test
    @Transactional
    void createOtpVerificationWithExistingId() throws Exception {
        // Create the OtpVerification with an existing ID
        otpVerification.setId(1L);
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkEmailIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setEmail(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setName(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPasswordHashIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setPasswordHash(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkOtpHashIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setOtpHash(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkAttemptsIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setAttempts(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkExpiresAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        otpVerification.setExpiresAt(null);

        // Create the OtpVerification, which fails.
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        restOtpVerificationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllOtpVerifications() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(otpVerification.getId().intValue())))
            .andExpect(jsonPath("$.[*].email").value(hasItem(DEFAULT_EMAIL)))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].passwordHash").value(hasItem(DEFAULT_PASSWORD_HASH)))
            .andExpect(jsonPath("$.[*].otpHash").value(hasItem(DEFAULT_OTP_HASH)))
            .andExpect(jsonPath("$.[*].attempts").value(hasItem(DEFAULT_ATTEMPTS)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].consumedAt").value(hasItem(DEFAULT_CONSUMED_AT.toString())));
    }

    @Test
    @Transactional
    void getOtpVerification() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get the otpVerification
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL_ID, otpVerification.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(otpVerification.getId().intValue()))
            .andExpect(jsonPath("$.email").value(DEFAULT_EMAIL))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.passwordHash").value(DEFAULT_PASSWORD_HASH))
            .andExpect(jsonPath("$.otpHash").value(DEFAULT_OTP_HASH))
            .andExpect(jsonPath("$.attempts").value(DEFAULT_ATTEMPTS))
            .andExpect(jsonPath("$.expiresAt").value(DEFAULT_EXPIRES_AT.toString()))
            .andExpect(jsonPath("$.consumedAt").value(DEFAULT_CONSUMED_AT.toString()));
    }

    @Test
    @Transactional
    void getOtpVerificationsByIdFiltering() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        Long id = otpVerification.getId();

        defaultOtpVerificationFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultOtpVerificationFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultOtpVerificationFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByEmailIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where email equals to
        defaultOtpVerificationFiltering("email.equals=" + DEFAULT_EMAIL, "email.equals=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByEmailIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where email in
        defaultOtpVerificationFiltering("email.in=" + DEFAULT_EMAIL + "," + UPDATED_EMAIL, "email.in=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByEmailIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where email is not null
        defaultOtpVerificationFiltering("email.specified=true", "email.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByEmailContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where email contains
        defaultOtpVerificationFiltering("email.contains=" + DEFAULT_EMAIL, "email.contains=" + UPDATED_EMAIL);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByEmailNotContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where email does not contain
        defaultOtpVerificationFiltering("email.doesNotContain=" + UPDATED_EMAIL, "email.doesNotContain=" + DEFAULT_EMAIL);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where name equals to
        defaultOtpVerificationFiltering("name.equals=" + DEFAULT_NAME, "name.equals=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where name in
        defaultOtpVerificationFiltering("name.in=" + DEFAULT_NAME + "," + UPDATED_NAME, "name.in=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where name is not null
        defaultOtpVerificationFiltering("name.specified=true", "name.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByNameContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where name contains
        defaultOtpVerificationFiltering("name.contains=" + DEFAULT_NAME, "name.contains=" + UPDATED_NAME);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where name does not contain
        defaultOtpVerificationFiltering("name.doesNotContain=" + UPDATED_NAME, "name.doesNotContain=" + DEFAULT_NAME);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByPasswordHashIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where passwordHash equals to
        defaultOtpVerificationFiltering("passwordHash.equals=" + DEFAULT_PASSWORD_HASH, "passwordHash.equals=" + UPDATED_PASSWORD_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByPasswordHashIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where passwordHash in
        defaultOtpVerificationFiltering(
            "passwordHash.in=" + DEFAULT_PASSWORD_HASH + "," + UPDATED_PASSWORD_HASH,
            "passwordHash.in=" + UPDATED_PASSWORD_HASH
        );
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByPasswordHashIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where passwordHash is not null
        defaultOtpVerificationFiltering("passwordHash.specified=true", "passwordHash.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByPasswordHashContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where passwordHash contains
        defaultOtpVerificationFiltering("passwordHash.contains=" + DEFAULT_PASSWORD_HASH, "passwordHash.contains=" + UPDATED_PASSWORD_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByPasswordHashNotContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where passwordHash does not contain
        defaultOtpVerificationFiltering(
            "passwordHash.doesNotContain=" + UPDATED_PASSWORD_HASH,
            "passwordHash.doesNotContain=" + DEFAULT_PASSWORD_HASH
        );
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByOtpHashIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where otpHash equals to
        defaultOtpVerificationFiltering("otpHash.equals=" + DEFAULT_OTP_HASH, "otpHash.equals=" + UPDATED_OTP_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByOtpHashIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where otpHash in
        defaultOtpVerificationFiltering("otpHash.in=" + DEFAULT_OTP_HASH + "," + UPDATED_OTP_HASH, "otpHash.in=" + UPDATED_OTP_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByOtpHashIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where otpHash is not null
        defaultOtpVerificationFiltering("otpHash.specified=true", "otpHash.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByOtpHashContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where otpHash contains
        defaultOtpVerificationFiltering("otpHash.contains=" + DEFAULT_OTP_HASH, "otpHash.contains=" + UPDATED_OTP_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByOtpHashNotContainsSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where otpHash does not contain
        defaultOtpVerificationFiltering("otpHash.doesNotContain=" + UPDATED_OTP_HASH, "otpHash.doesNotContain=" + DEFAULT_OTP_HASH);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts equals to
        defaultOtpVerificationFiltering("attempts.equals=" + DEFAULT_ATTEMPTS, "attempts.equals=" + UPDATED_ATTEMPTS);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts in
        defaultOtpVerificationFiltering("attempts.in=" + DEFAULT_ATTEMPTS + "," + UPDATED_ATTEMPTS, "attempts.in=" + UPDATED_ATTEMPTS);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts is not null
        defaultOtpVerificationFiltering("attempts.specified=true", "attempts.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts is greater than or equal to
        defaultOtpVerificationFiltering(
            "attempts.greaterThanOrEqual=" + DEFAULT_ATTEMPTS,
            "attempts.greaterThanOrEqual=" + UPDATED_ATTEMPTS
        );
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts is less than or equal to
        defaultOtpVerificationFiltering("attempts.lessThanOrEqual=" + DEFAULT_ATTEMPTS, "attempts.lessThanOrEqual=" + SMALLER_ATTEMPTS);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts is less than
        defaultOtpVerificationFiltering("attempts.lessThan=" + UPDATED_ATTEMPTS, "attempts.lessThan=" + DEFAULT_ATTEMPTS);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByAttemptsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where attempts is greater than
        defaultOtpVerificationFiltering("attempts.greaterThan=" + SMALLER_ATTEMPTS, "attempts.greaterThan=" + DEFAULT_ATTEMPTS);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByExpiresAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where expiresAt equals to
        defaultOtpVerificationFiltering("expiresAt.equals=" + DEFAULT_EXPIRES_AT, "expiresAt.equals=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByExpiresAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where expiresAt in
        defaultOtpVerificationFiltering(
            "expiresAt.in=" + DEFAULT_EXPIRES_AT + "," + UPDATED_EXPIRES_AT,
            "expiresAt.in=" + UPDATED_EXPIRES_AT
        );
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByExpiresAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where expiresAt is not null
        defaultOtpVerificationFiltering("expiresAt.specified=true", "expiresAt.specified=false");
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByConsumedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where consumedAt equals to
        defaultOtpVerificationFiltering("consumedAt.equals=" + DEFAULT_CONSUMED_AT, "consumedAt.equals=" + UPDATED_CONSUMED_AT);
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByConsumedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where consumedAt in
        defaultOtpVerificationFiltering(
            "consumedAt.in=" + DEFAULT_CONSUMED_AT + "," + UPDATED_CONSUMED_AT,
            "consumedAt.in=" + UPDATED_CONSUMED_AT
        );
    }

    @Test
    @Transactional
    void getAllOtpVerificationsByConsumedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        // Get all the otpVerificationList where consumedAt is not null
        defaultOtpVerificationFiltering("consumedAt.specified=true", "consumedAt.specified=false");
    }

    private void defaultOtpVerificationFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultOtpVerificationShouldBeFound(shouldBeFound);
        defaultOtpVerificationShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultOtpVerificationShouldBeFound(String filter) throws Exception {
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(otpVerification.getId().intValue())))
            .andExpect(jsonPath("$.[*].email").value(hasItem(DEFAULT_EMAIL)))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].passwordHash").value(hasItem(DEFAULT_PASSWORD_HASH)))
            .andExpect(jsonPath("$.[*].otpHash").value(hasItem(DEFAULT_OTP_HASH)))
            .andExpect(jsonPath("$.[*].attempts").value(hasItem(DEFAULT_ATTEMPTS)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].consumedAt").value(hasItem(DEFAULT_CONSUMED_AT.toString())));

        // Check, that the count call also returns 1
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultOtpVerificationShouldNotBeFound(String filter) throws Exception {
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restOtpVerificationMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingOtpVerification() throws Exception {
        // Get the otpVerification
        restOtpVerificationMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingOtpVerification() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the otpVerification
        OtpVerification updatedOtpVerification = otpVerificationRepository.findById(otpVerification.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedOtpVerification are not directly saved in db
        em.detach(updatedOtpVerification);
        updatedOtpVerification
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .passwordHash(UPDATED_PASSWORD_HASH)
            .otpHash(UPDATED_OTP_HASH)
            .attempts(UPDATED_ATTEMPTS)
            .expiresAt(UPDATED_EXPIRES_AT)
            .consumedAt(UPDATED_CONSUMED_AT);
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(updatedOtpVerification);

        restOtpVerificationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, otpVerificationDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(otpVerificationDTO))
            )
            .andExpect(status().isOk());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedOtpVerificationToMatchAllProperties(updatedOtpVerification);
    }

    @Test
    @Transactional
    void putNonExistingOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, otpVerificationDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(otpVerificationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(otpVerificationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateOtpVerificationWithPatch() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the otpVerification using partial update
        OtpVerification partialUpdatedOtpVerification = new OtpVerification();
        partialUpdatedOtpVerification.setId(otpVerification.getId());

        partialUpdatedOtpVerification.email(UPDATED_EMAIL).expiresAt(UPDATED_EXPIRES_AT).consumedAt(UPDATED_CONSUMED_AT);

        restOtpVerificationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedOtpVerification.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedOtpVerification))
            )
            .andExpect(status().isOk());

        // Validate the OtpVerification in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertOtpVerificationUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedOtpVerification, otpVerification),
            getPersistedOtpVerification(otpVerification)
        );
    }

    @Test
    @Transactional
    void fullUpdateOtpVerificationWithPatch() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the otpVerification using partial update
        OtpVerification partialUpdatedOtpVerification = new OtpVerification();
        partialUpdatedOtpVerification.setId(otpVerification.getId());

        partialUpdatedOtpVerification
            .email(UPDATED_EMAIL)
            .name(UPDATED_NAME)
            .passwordHash(UPDATED_PASSWORD_HASH)
            .otpHash(UPDATED_OTP_HASH)
            .attempts(UPDATED_ATTEMPTS)
            .expiresAt(UPDATED_EXPIRES_AT)
            .consumedAt(UPDATED_CONSUMED_AT);

        restOtpVerificationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedOtpVerification.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedOtpVerification))
            )
            .andExpect(status().isOk());

        // Validate the OtpVerification in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertOtpVerificationUpdatableFieldsEquals(
            partialUpdatedOtpVerification,
            getPersistedOtpVerification(partialUpdatedOtpVerification)
        );
    }

    @Test
    @Transactional
    void patchNonExistingOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, otpVerificationDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(otpVerificationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(otpVerificationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamOtpVerification() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        otpVerification.setId(longCount.incrementAndGet());

        // Create the OtpVerification
        OtpVerificationDTO otpVerificationDTO = otpVerificationMapper.toDto(otpVerification);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restOtpVerificationMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(otpVerificationDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the OtpVerification in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteOtpVerification() throws Exception {
        // Initialize the database
        insertedOtpVerification = otpVerificationRepository.saveAndFlush(otpVerification);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the otpVerification
        restOtpVerificationMockMvc
            .perform(delete(ENTITY_API_URL_ID, otpVerification.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return otpVerificationRepository.count();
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

    protected OtpVerification getPersistedOtpVerification(OtpVerification otpVerification) {
        return otpVerificationRepository.findById(otpVerification.getId()).orElseThrow();
    }

    protected void assertPersistedOtpVerificationToMatchAllProperties(OtpVerification expectedOtpVerification) {
        assertOtpVerificationAllPropertiesEquals(expectedOtpVerification, getPersistedOtpVerification(expectedOtpVerification));
    }

    protected void assertPersistedOtpVerificationToMatchUpdatableProperties(OtpVerification expectedOtpVerification) {
        assertOtpVerificationAllUpdatablePropertiesEquals(expectedOtpVerification, getPersistedOtpVerification(expectedOtpVerification));
    }
}
