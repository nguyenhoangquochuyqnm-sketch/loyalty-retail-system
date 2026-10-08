package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.VoucherAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Random;
import java.util.UUID;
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
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.dto.VoucherDTO;
import vn.edu.uit.loyalty.service.mapper.VoucherMapper;

/**
 * Integration tests for the {@link VoucherResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class VoucherResourceIT {

    private static final UUID DEFAULT_CODE = UUID.randomUUID();
    private static final UUID UPDATED_CODE = UUID.randomUUID();

    private static final DiscountType DEFAULT_DISCOUNT_TYPE = DiscountType.PERCENT;
    private static final DiscountType UPDATED_DISCOUNT_TYPE = DiscountType.FIXED;

    private static final BigDecimal DEFAULT_DISCOUNT_VALUE = new BigDecimal(1);
    private static final BigDecimal UPDATED_DISCOUNT_VALUE = new BigDecimal(2);
    private static final BigDecimal SMALLER_DISCOUNT_VALUE = new BigDecimal(1 - 1);

    private static final BigDecimal DEFAULT_MIN_INVOICE_AMOUNT = new BigDecimal(1);
    private static final BigDecimal UPDATED_MIN_INVOICE_AMOUNT = new BigDecimal(2);
    private static final BigDecimal SMALLER_MIN_INVOICE_AMOUNT = new BigDecimal(1 - 1);

    private static final VoucherStatus DEFAULT_STATUS = VoucherStatus.ACTIVE;
    private static final VoucherStatus UPDATED_STATUS = VoucherStatus.PENDING_USE;

    private static final Instant DEFAULT_ISSUED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_ISSUED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_EXPIRY_DATE = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_EXPIRY_DATE = Instant.ofEpochMilli(1703571934839L);

    private static final String DEFAULT_IDEMPOTENCY_KEY = "AAAAAAAAAA";
    private static final String UPDATED_IDEMPOTENCY_KEY = "BBBBBBBBBB";

    private static final Instant DEFAULT_LOCKED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_LOCKED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_LOCK_EXPIRES_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_LOCK_EXPIRES_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_USED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_USED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/vouchers";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private VoucherRepository voucherRepository;

    @Mock
    private VoucherRepository voucherRepositoryMock;

    @Autowired
    private VoucherMapper voucherMapper;

    @Mock
    private VoucherService voucherServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restVoucherMockMvc;

    private Voucher voucher;

    private Voucher insertedVoucher;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Voucher createEntity(EntityManager em) {
        Voucher voucher = new Voucher()
            .code(DEFAULT_CODE)
            .discountType(DEFAULT_DISCOUNT_TYPE)
            .discountValue(DEFAULT_DISCOUNT_VALUE)
            .minInvoiceAmount(DEFAULT_MIN_INVOICE_AMOUNT)
            .status(DEFAULT_STATUS)
            .issuedAt(DEFAULT_ISSUED_AT)
            .expiryDate(DEFAULT_EXPIRY_DATE)
            .idempotencyKey(DEFAULT_IDEMPOTENCY_KEY)
            .lockedAt(DEFAULT_LOCKED_AT)
            .lockExpiresAt(DEFAULT_LOCK_EXPIRES_AT)
            .usedAt(DEFAULT_USED_AT);
        // Add required entity
        Reward reward;
        if (TestUtil.findAll(em, Reward.class).isEmpty()) {
            reward = RewardResourceIT.createEntity();
            em.persist(reward);
            em.flush();
        } else {
            reward = TestUtil.findAll(em, Reward.class).getFirst();
        }
        voucher.setReward(reward);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        voucher.setMember(member);
        return voucher;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Voucher createUpdatedEntity(EntityManager em) {
        Voucher updatedVoucher = new Voucher()
            .code(UPDATED_CODE)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .status(UPDATED_STATUS)
            .issuedAt(UPDATED_ISSUED_AT)
            .expiryDate(UPDATED_EXPIRY_DATE)
            .idempotencyKey(UPDATED_IDEMPOTENCY_KEY)
            .lockedAt(UPDATED_LOCKED_AT)
            .lockExpiresAt(UPDATED_LOCK_EXPIRES_AT)
            .usedAt(UPDATED_USED_AT);
        // Add required entity
        Reward reward;
        if (TestUtil.findAll(em, Reward.class).isEmpty()) {
            reward = RewardResourceIT.createUpdatedEntity();
            em.persist(reward);
            em.flush();
        } else {
            reward = TestUtil.findAll(em, Reward.class).getFirst();
        }
        updatedVoucher.setReward(reward);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createUpdatedEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        updatedVoucher.setMember(member);
        return updatedVoucher;
    }

    @BeforeEach
    void initTest() {
        voucher = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedVoucher != null) {
            voucherRepository.delete(insertedVoucher);
            insertedVoucher = null;
        }
    }

    @Test
    @Transactional
    void createVoucher() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);
        var returnedVoucherDTO = om.readValue(
            restVoucherMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            VoucherDTO.class
        );

        // Validate the Voucher in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedVoucher = voucherMapper.toEntity(returnedVoucherDTO);
        assertVoucherUpdatableFieldsEquals(returnedVoucher, getPersistedVoucher(returnedVoucher));

        insertedVoucher = returnedVoucher;
    }

    @Test
    @Transactional
    void createVoucherWithExistingId() throws Exception {
        // Create the Voucher with an existing ID
        voucher.setId(1L);
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkCodeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setCode(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkDiscountTypeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setDiscountType(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkDiscountValueIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setDiscountValue(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkStatusIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setStatus(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkIssuedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setIssuedAt(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkExpiryDateIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        voucher.setExpiryDate(null);

        // Create the Voucher, which fails.
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        restVoucherMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllVouchers() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(voucher.getId().intValue())))
            .andExpect(jsonPath("$.[*].code").value(hasItem(DEFAULT_CODE.toString())))
            .andExpect(jsonPath("$.[*].discountType").value(hasItem(DEFAULT_DISCOUNT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].discountValue").value(hasItem(sameNumber(DEFAULT_DISCOUNT_VALUE))))
            .andExpect(jsonPath("$.[*].minInvoiceAmount").value(hasItem(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT))))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].issuedAt").value(hasItem(DEFAULT_ISSUED_AT.toString())))
            .andExpect(jsonPath("$.[*].expiryDate").value(hasItem(DEFAULT_EXPIRY_DATE.toString())))
            .andExpect(jsonPath("$.[*].idempotencyKey").value(hasItem(DEFAULT_IDEMPOTENCY_KEY)))
            .andExpect(jsonPath("$.[*].lockedAt").value(hasItem(DEFAULT_LOCKED_AT.toString())))
            .andExpect(jsonPath("$.[*].lockExpiresAt").value(hasItem(DEFAULT_LOCK_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].usedAt").value(hasItem(DEFAULT_USED_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllVouchersWithEagerRelationshipsIsEnabled() throws Exception {
        when(voucherServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restVoucherMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(voucherServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllVouchersWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(voucherServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restVoucherMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(voucherRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getVoucher() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get the voucher
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL_ID, voucher.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(voucher.getId().intValue()))
            .andExpect(jsonPath("$.code").value(DEFAULT_CODE.toString()))
            .andExpect(jsonPath("$.discountType").value(DEFAULT_DISCOUNT_TYPE.toString()))
            .andExpect(jsonPath("$.discountValue").value(sameNumber(DEFAULT_DISCOUNT_VALUE)))
            .andExpect(jsonPath("$.minInvoiceAmount").value(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT)))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.toString()))
            .andExpect(jsonPath("$.issuedAt").value(DEFAULT_ISSUED_AT.toString()))
            .andExpect(jsonPath("$.expiryDate").value(DEFAULT_EXPIRY_DATE.toString()))
            .andExpect(jsonPath("$.idempotencyKey").value(DEFAULT_IDEMPOTENCY_KEY))
            .andExpect(jsonPath("$.lockedAt").value(DEFAULT_LOCKED_AT.toString()))
            .andExpect(jsonPath("$.lockExpiresAt").value(DEFAULT_LOCK_EXPIRES_AT.toString()))
            .andExpect(jsonPath("$.usedAt").value(DEFAULT_USED_AT.toString()));
    }

    @Test
    @Transactional
    void getVouchersByIdFiltering() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        Long id = voucher.getId();

        defaultVoucherFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultVoucherFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultVoucherFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllVouchersByCodeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where code equals to
        defaultVoucherFiltering("code.equals=" + DEFAULT_CODE, "code.equals=" + UPDATED_CODE);
    }

    @Test
    @Transactional
    void getAllVouchersByCodeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where code in
        defaultVoucherFiltering("code.in=" + DEFAULT_CODE + "," + UPDATED_CODE, "code.in=" + UPDATED_CODE);
    }

    @Test
    @Transactional
    void getAllVouchersByCodeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where code is not null
        defaultVoucherFiltering("code.specified=true", "code.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountTypeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountType equals to
        defaultVoucherFiltering("discountType.equals=" + DEFAULT_DISCOUNT_TYPE, "discountType.equals=" + UPDATED_DISCOUNT_TYPE);
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountTypeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountType in
        defaultVoucherFiltering(
            "discountType.in=" + DEFAULT_DISCOUNT_TYPE + "," + UPDATED_DISCOUNT_TYPE,
            "discountType.in=" + UPDATED_DISCOUNT_TYPE
        );
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountTypeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountType is not null
        defaultVoucherFiltering("discountType.specified=true", "discountType.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue equals to
        defaultVoucherFiltering("discountValue.equals=" + DEFAULT_DISCOUNT_VALUE, "discountValue.equals=" + UPDATED_DISCOUNT_VALUE);
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue in
        defaultVoucherFiltering(
            "discountValue.in=" + DEFAULT_DISCOUNT_VALUE + "," + UPDATED_DISCOUNT_VALUE,
            "discountValue.in=" + UPDATED_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue is not null
        defaultVoucherFiltering("discountValue.specified=true", "discountValue.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue is greater than or equal to
        defaultVoucherFiltering(
            "discountValue.greaterThanOrEqual=" + DEFAULT_DISCOUNT_VALUE,
            "discountValue.greaterThanOrEqual=" + UPDATED_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue is less than or equal to
        defaultVoucherFiltering(
            "discountValue.lessThanOrEqual=" + DEFAULT_DISCOUNT_VALUE,
            "discountValue.lessThanOrEqual=" + SMALLER_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue is less than
        defaultVoucherFiltering("discountValue.lessThan=" + UPDATED_DISCOUNT_VALUE, "discountValue.lessThan=" + DEFAULT_DISCOUNT_VALUE);
    }

    @Test
    @Transactional
    void getAllVouchersByDiscountValueIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where discountValue is greater than
        defaultVoucherFiltering(
            "discountValue.greaterThan=" + SMALLER_DISCOUNT_VALUE,
            "discountValue.greaterThan=" + DEFAULT_DISCOUNT_VALUE
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount equals to
        defaultVoucherFiltering(
            "minInvoiceAmount.equals=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.equals=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount in
        defaultVoucherFiltering(
            "minInvoiceAmount.in=" + DEFAULT_MIN_INVOICE_AMOUNT + "," + UPDATED_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.in=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount is not null
        defaultVoucherFiltering("minInvoiceAmount.specified=true", "minInvoiceAmount.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount is greater than or equal to
        defaultVoucherFiltering(
            "minInvoiceAmount.greaterThanOrEqual=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.greaterThanOrEqual=" + UPDATED_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount is less than or equal to
        defaultVoucherFiltering(
            "minInvoiceAmount.lessThanOrEqual=" + DEFAULT_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.lessThanOrEqual=" + SMALLER_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount is less than
        defaultVoucherFiltering(
            "minInvoiceAmount.lessThan=" + UPDATED_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.lessThan=" + DEFAULT_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByMinInvoiceAmountIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where minInvoiceAmount is greater than
        defaultVoucherFiltering(
            "minInvoiceAmount.greaterThan=" + SMALLER_MIN_INVOICE_AMOUNT,
            "minInvoiceAmount.greaterThan=" + DEFAULT_MIN_INVOICE_AMOUNT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByStatusIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where status equals to
        defaultVoucherFiltering("status.equals=" + DEFAULT_STATUS, "status.equals=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllVouchersByStatusIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where status in
        defaultVoucherFiltering("status.in=" + DEFAULT_STATUS + "," + UPDATED_STATUS, "status.in=" + UPDATED_STATUS);
    }

    @Test
    @Transactional
    void getAllVouchersByStatusIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where status is not null
        defaultVoucherFiltering("status.specified=true", "status.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByIssuedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where issuedAt equals to
        defaultVoucherFiltering("issuedAt.equals=" + DEFAULT_ISSUED_AT, "issuedAt.equals=" + UPDATED_ISSUED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByIssuedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where issuedAt in
        defaultVoucherFiltering("issuedAt.in=" + DEFAULT_ISSUED_AT + "," + UPDATED_ISSUED_AT, "issuedAt.in=" + UPDATED_ISSUED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByIssuedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where issuedAt is not null
        defaultVoucherFiltering("issuedAt.specified=true", "issuedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByExpiryDateIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where expiryDate equals to
        defaultVoucherFiltering("expiryDate.equals=" + DEFAULT_EXPIRY_DATE, "expiryDate.equals=" + UPDATED_EXPIRY_DATE);
    }

    @Test
    @Transactional
    void getAllVouchersByExpiryDateIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where expiryDate in
        defaultVoucherFiltering("expiryDate.in=" + DEFAULT_EXPIRY_DATE + "," + UPDATED_EXPIRY_DATE, "expiryDate.in=" + UPDATED_EXPIRY_DATE);
    }

    @Test
    @Transactional
    void getAllVouchersByExpiryDateIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where expiryDate is not null
        defaultVoucherFiltering("expiryDate.specified=true", "expiryDate.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByIdempotencyKeyIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where idempotencyKey equals to
        defaultVoucherFiltering("idempotencyKey.equals=" + DEFAULT_IDEMPOTENCY_KEY, "idempotencyKey.equals=" + UPDATED_IDEMPOTENCY_KEY);
    }

    @Test
    @Transactional
    void getAllVouchersByIdempotencyKeyIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where idempotencyKey in
        defaultVoucherFiltering(
            "idempotencyKey.in=" + DEFAULT_IDEMPOTENCY_KEY + "," + UPDATED_IDEMPOTENCY_KEY,
            "idempotencyKey.in=" + UPDATED_IDEMPOTENCY_KEY
        );
    }

    @Test
    @Transactional
    void getAllVouchersByIdempotencyKeyIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where idempotencyKey is not null
        defaultVoucherFiltering("idempotencyKey.specified=true", "idempotencyKey.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByIdempotencyKeyContainsSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where idempotencyKey contains
        defaultVoucherFiltering("idempotencyKey.contains=" + DEFAULT_IDEMPOTENCY_KEY, "idempotencyKey.contains=" + UPDATED_IDEMPOTENCY_KEY);
    }

    @Test
    @Transactional
    void getAllVouchersByIdempotencyKeyNotContainsSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where idempotencyKey does not contain
        defaultVoucherFiltering(
            "idempotencyKey.doesNotContain=" + UPDATED_IDEMPOTENCY_KEY,
            "idempotencyKey.doesNotContain=" + DEFAULT_IDEMPOTENCY_KEY
        );
    }

    @Test
    @Transactional
    void getAllVouchersByLockedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockedAt equals to
        defaultVoucherFiltering("lockedAt.equals=" + DEFAULT_LOCKED_AT, "lockedAt.equals=" + UPDATED_LOCKED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByLockedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockedAt in
        defaultVoucherFiltering("lockedAt.in=" + DEFAULT_LOCKED_AT + "," + UPDATED_LOCKED_AT, "lockedAt.in=" + UPDATED_LOCKED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByLockedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockedAt is not null
        defaultVoucherFiltering("lockedAt.specified=true", "lockedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByLockExpiresAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockExpiresAt equals to
        defaultVoucherFiltering("lockExpiresAt.equals=" + DEFAULT_LOCK_EXPIRES_AT, "lockExpiresAt.equals=" + UPDATED_LOCK_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByLockExpiresAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockExpiresAt in
        defaultVoucherFiltering(
            "lockExpiresAt.in=" + DEFAULT_LOCK_EXPIRES_AT + "," + UPDATED_LOCK_EXPIRES_AT,
            "lockExpiresAt.in=" + UPDATED_LOCK_EXPIRES_AT
        );
    }

    @Test
    @Transactional
    void getAllVouchersByLockExpiresAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where lockExpiresAt is not null
        defaultVoucherFiltering("lockExpiresAt.specified=true", "lockExpiresAt.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByUsedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where usedAt equals to
        defaultVoucherFiltering("usedAt.equals=" + DEFAULT_USED_AT, "usedAt.equals=" + UPDATED_USED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByUsedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where usedAt in
        defaultVoucherFiltering("usedAt.in=" + DEFAULT_USED_AT + "," + UPDATED_USED_AT, "usedAt.in=" + UPDATED_USED_AT);
    }

    @Test
    @Transactional
    void getAllVouchersByUsedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        // Get all the voucherList where usedAt is not null
        defaultVoucherFiltering("usedAt.specified=true", "usedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllVouchersByRewardIsEqualToSomething() throws Exception {
        Reward reward;
        if (TestUtil.findAll(em, Reward.class).isEmpty()) {
            voucherRepository.saveAndFlush(voucher);
            reward = RewardResourceIT.createEntity();
        } else {
            reward = TestUtil.findAll(em, Reward.class).getFirst();
        }
        em.persist(reward);
        em.flush();
        voucher.setReward(reward);
        voucherRepository.saveAndFlush(voucher);
        Long rewardId = reward.getId();
        // Get all the voucherList where reward equals to rewardId
        defaultVoucherShouldBeFound("rewardId.equals=" + rewardId);

        // Get all the voucherList where reward equals to (rewardId + 1)
        defaultVoucherShouldNotBeFound("rewardId.equals=" + (rewardId + 1));
    }

    @Test
    @Transactional
    void getAllVouchersByMemberIsEqualToSomething() throws Exception {
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            voucherRepository.saveAndFlush(voucher);
            member = MemberResourceIT.createEntity(em);
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        em.persist(member);
        em.flush();
        voucher.setMember(member);
        voucherRepository.saveAndFlush(voucher);
        Long memberId = member.getId();
        // Get all the voucherList where member equals to memberId
        defaultVoucherShouldBeFound("memberId.equals=" + memberId);

        // Get all the voucherList where member equals to (memberId + 1)
        defaultVoucherShouldNotBeFound("memberId.equals=" + (memberId + 1));
    }

    @Test
    @Transactional
    void getAllVouchersByInvoiceIsEqualToSomething() throws Exception {
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            voucherRepository.saveAndFlush(voucher);
            invoice = InvoiceResourceIT.createEntity(em);
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        em.persist(invoice);
        em.flush();
        voucher.setInvoice(invoice);
        voucherRepository.saveAndFlush(voucher);
        Long invoiceId = invoice.getId();
        // Get all the voucherList where invoice equals to invoiceId
        defaultVoucherShouldBeFound("invoiceId.equals=" + invoiceId);

        // Get all the voucherList where invoice equals to (invoiceId + 1)
        defaultVoucherShouldNotBeFound("invoiceId.equals=" + (invoiceId + 1));
    }

    @Test
    @Transactional
    void getAllVouchersByCancelledByIsEqualToSomething() throws Exception {
        UserAccount cancelledBy;
        if (TestUtil.findAll(em, UserAccount.class).isEmpty()) {
            voucherRepository.saveAndFlush(voucher);
            cancelledBy = UserAccountResourceIT.createEntity();
        } else {
            cancelledBy = TestUtil.findAll(em, UserAccount.class).getFirst();
        }
        em.persist(cancelledBy);
        em.flush();
        voucher.setCancelledBy(cancelledBy);
        voucherRepository.saveAndFlush(voucher);
        Long cancelledById = cancelledBy.getId();
        // Get all the voucherList where cancelledBy equals to cancelledById
        defaultVoucherShouldBeFound("cancelledById.equals=" + cancelledById);

        // Get all the voucherList where cancelledBy equals to (cancelledById + 1)
        defaultVoucherShouldNotBeFound("cancelledById.equals=" + (cancelledById + 1));
    }

    private void defaultVoucherFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultVoucherShouldBeFound(shouldBeFound);
        defaultVoucherShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultVoucherShouldBeFound(String filter) throws Exception {
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(voucher.getId().intValue())))
            .andExpect(jsonPath("$.[*].code").value(hasItem(DEFAULT_CODE.toString())))
            .andExpect(jsonPath("$.[*].discountType").value(hasItem(DEFAULT_DISCOUNT_TYPE.toString())))
            .andExpect(jsonPath("$.[*].discountValue").value(hasItem(sameNumber(DEFAULT_DISCOUNT_VALUE))))
            .andExpect(jsonPath("$.[*].minInvoiceAmount").value(hasItem(sameNumber(DEFAULT_MIN_INVOICE_AMOUNT))))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.toString())))
            .andExpect(jsonPath("$.[*].issuedAt").value(hasItem(DEFAULT_ISSUED_AT.toString())))
            .andExpect(jsonPath("$.[*].expiryDate").value(hasItem(DEFAULT_EXPIRY_DATE.toString())))
            .andExpect(jsonPath("$.[*].idempotencyKey").value(hasItem(DEFAULT_IDEMPOTENCY_KEY)))
            .andExpect(jsonPath("$.[*].lockedAt").value(hasItem(DEFAULT_LOCKED_AT.toString())))
            .andExpect(jsonPath("$.[*].lockExpiresAt").value(hasItem(DEFAULT_LOCK_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].usedAt").value(hasItem(DEFAULT_USED_AT.toString())));

        // Check, that the count call also returns 1
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultVoucherShouldNotBeFound(String filter) throws Exception {
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restVoucherMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingVoucher() throws Exception {
        // Get the voucher
        restVoucherMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingVoucher() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the voucher
        Voucher updatedVoucher = voucherRepository.findById(voucher.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedVoucher are not directly saved in db
        em.detach(updatedVoucher);
        updatedVoucher
            .code(UPDATED_CODE)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .status(UPDATED_STATUS)
            .issuedAt(UPDATED_ISSUED_AT)
            .expiryDate(UPDATED_EXPIRY_DATE)
            .idempotencyKey(UPDATED_IDEMPOTENCY_KEY)
            .lockedAt(UPDATED_LOCKED_AT)
            .lockExpiresAt(UPDATED_LOCK_EXPIRES_AT)
            .usedAt(UPDATED_USED_AT);
        VoucherDTO voucherDTO = voucherMapper.toDto(updatedVoucher);

        restVoucherMockMvc
            .perform(
                put(ENTITY_API_URL_ID, voucherDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO))
            )
            .andExpect(status().isOk());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedVoucherToMatchAllProperties(updatedVoucher);
    }

    @Test
    @Transactional
    void putNonExistingVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(
                put(ENTITY_API_URL_ID, voucherDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(voucherDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateVoucherWithPatch() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the voucher using partial update
        Voucher partialUpdatedVoucher = new Voucher();
        partialUpdatedVoucher.setId(voucher.getId());

        partialUpdatedVoucher
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .status(UPDATED_STATUS)
            .expiryDate(UPDATED_EXPIRY_DATE)
            .idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restVoucherMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedVoucher.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedVoucher))
            )
            .andExpect(status().isOk());

        // Validate the Voucher in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertVoucherUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedVoucher, voucher), getPersistedVoucher(voucher));
    }

    @Test
    @Transactional
    void fullUpdateVoucherWithPatch() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the voucher using partial update
        Voucher partialUpdatedVoucher = new Voucher();
        partialUpdatedVoucher.setId(voucher.getId());

        partialUpdatedVoucher
            .code(UPDATED_CODE)
            .discountType(UPDATED_DISCOUNT_TYPE)
            .discountValue(UPDATED_DISCOUNT_VALUE)
            .minInvoiceAmount(UPDATED_MIN_INVOICE_AMOUNT)
            .status(UPDATED_STATUS)
            .issuedAt(UPDATED_ISSUED_AT)
            .expiryDate(UPDATED_EXPIRY_DATE)
            .idempotencyKey(UPDATED_IDEMPOTENCY_KEY)
            .lockedAt(UPDATED_LOCKED_AT)
            .lockExpiresAt(UPDATED_LOCK_EXPIRES_AT)
            .usedAt(UPDATED_USED_AT);

        restVoucherMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedVoucher.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedVoucher))
            )
            .andExpect(status().isOk());

        // Validate the Voucher in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertVoucherUpdatableFieldsEquals(partialUpdatedVoucher, getPersistedVoucher(partialUpdatedVoucher));
    }

    @Test
    @Transactional
    void patchNonExistingVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, voucherDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(voucherDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(voucherDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamVoucher() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        voucher.setId(longCount.incrementAndGet());

        // Create the Voucher
        VoucherDTO voucherDTO = voucherMapper.toDto(voucher);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVoucherMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(voucherDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Voucher in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteVoucher() throws Exception {
        // Initialize the database
        insertedVoucher = voucherRepository.saveAndFlush(voucher);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the voucher
        restVoucherMockMvc
            .perform(delete(ENTITY_API_URL_ID, voucher.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return voucherRepository.count();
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

    protected Voucher getPersistedVoucher(Voucher voucher) {
        return voucherRepository.findById(voucher.getId()).orElseThrow();
    }

    protected void assertPersistedVoucherToMatchAllProperties(Voucher expectedVoucher) {
        assertVoucherAllPropertiesEquals(expectedVoucher, getPersistedVoucher(expectedVoucher));
    }

    protected void assertPersistedVoucherToMatchUpdatableProperties(Voucher expectedVoucher) {
        assertVoucherAllUpdatablePropertiesEquals(expectedVoucher, getPersistedVoucher(expectedVoucher));
    }
}
