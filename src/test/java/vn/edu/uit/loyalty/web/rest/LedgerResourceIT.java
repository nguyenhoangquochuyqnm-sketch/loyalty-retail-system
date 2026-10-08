package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.LedgerAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;

import jakarta.persistence.EntityManager;
import java.time.Instant;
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
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.service.LedgerService;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerMapper;

/**
 * Integration tests for the {@link LedgerResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class LedgerResourceIT {

    private static final LedgerEntryType DEFAULT_ENTRY_TYPE = LedgerEntryType.EARN;
    private static final LedgerEntryType UPDATED_ENTRY_TYPE = LedgerEntryType.REDEEM;

    private static final Integer DEFAULT_POINTS_DELTA = 1;
    private static final Integer UPDATED_POINTS_DELTA = 2;
    private static final Integer SMALLER_POINTS_DELTA = 1 - 1;

    private static final Instant DEFAULT_EXPIRES_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_EXPIRES_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_CREATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CREATED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/ledgers";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Mock
    private LedgerRepository ledgerRepositoryMock;

    @Autowired
    private LedgerMapper ledgerMapper;

    @Mock
    private LedgerService ledgerServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restLedgerMockMvc;

    private Ledger ledger;

    private Ledger insertedLedger;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Ledger createEntity(EntityManager em) {
        Ledger ledger = new Ledger()
            .entryType(DEFAULT_ENTRY_TYPE)
            .pointsDelta(DEFAULT_POINTS_DELTA)
            .expiresAt(DEFAULT_EXPIRES_AT)
            .createdAt(DEFAULT_CREATED_AT);
        // Add required entity
        Wallet wallet;
        if (TestUtil.findAll(em, Wallet.class).isEmpty()) {
            wallet = WalletResourceIT.createEntity(em);
            em.persist(wallet);
            em.flush();
        } else {
            wallet = TestUtil.findAll(em, Wallet.class).getFirst();
        }
        ledger.setWallet(wallet);
        return ledger;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Ledger createUpdatedEntity(EntityManager em) {
        Ledger updatedLedger = new Ledger()
            .entryType(UPDATED_ENTRY_TYPE)
            .pointsDelta(UPDATED_POINTS_DELTA)
            .expiresAt(UPDATED_EXPIRES_AT)
            .createdAt(UPDATED_CREATED_AT);
        // Add required entity
        Wallet wallet;
        if (TestUtil.findAll(em, Wallet.class).isEmpty()) {
            wallet = WalletResourceIT.createUpdatedEntity(em);
            em.persist(wallet);
            em.flush();
        } else {
            wallet = TestUtil.findAll(em, Wallet.class).getFirst();
        }
        updatedLedger.setWallet(wallet);
        return updatedLedger;
    }

    @BeforeEach
    void initTest() {
        ledger = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedLedger != null) {
            ledgerRepository.delete(insertedLedger);
            insertedLedger = null;
        }
    }

    @Test
    @Transactional
    void createLedger() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);
        var returnedLedgerDTO = om.readValue(
            restLedgerMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            LedgerDTO.class
        );

        // Validate the Ledger in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedLedger = ledgerMapper.toEntity(returnedLedgerDTO);
        assertLedgerUpdatableFieldsEquals(returnedLedger, getPersistedLedger(returnedLedger));

        insertedLedger = returnedLedger;
    }

    @Test
    @Transactional
    void createLedgerWithExistingId() throws Exception {
        // Create the Ledger with an existing ID
        ledger.setId(1L);
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restLedgerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkEntryTypeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        ledger.setEntryType(null);

        // Create the Ledger, which fails.
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        restLedgerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPointsDeltaIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        ledger.setPointsDelta(null);

        // Create the Ledger, which fails.
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        restLedgerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkCreatedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        ledger.setCreatedAt(null);

        // Create the Ledger, which fails.
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        restLedgerMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllLedgers() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(ledger.getId().intValue())))
            .andExpect(jsonPath("$.[*].entryType").value(hasItem(DEFAULT_ENTRY_TYPE.toString())))
            .andExpect(jsonPath("$.[*].pointsDelta").value(hasItem(DEFAULT_POINTS_DELTA)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllLedgersWithEagerRelationshipsIsEnabled() throws Exception {
        when(ledgerServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restLedgerMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(ledgerServiceMock, times(1)).findAllWithEagerRelationships(any());
    }

    @SuppressWarnings({ "unchecked" })
    void getAllLedgersWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(ledgerServiceMock.findAllWithEagerRelationships(any())).thenReturn(new PageImpl(new ArrayList<>()));

        restLedgerMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(ledgerRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getLedger() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get the ledger
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL_ID, ledger.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(ledger.getId().intValue()))
            .andExpect(jsonPath("$.entryType").value(DEFAULT_ENTRY_TYPE.toString()))
            .andExpect(jsonPath("$.pointsDelta").value(DEFAULT_POINTS_DELTA))
            .andExpect(jsonPath("$.expiresAt").value(DEFAULT_EXPIRES_AT.toString()))
            .andExpect(jsonPath("$.createdAt").value(DEFAULT_CREATED_AT.toString()));
    }

    @Test
    @Transactional
    void getLedgersByIdFiltering() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        Long id = ledger.getId();

        defaultLedgerFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultLedgerFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultLedgerFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllLedgersByEntryTypeIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where entryType equals to
        defaultLedgerFiltering("entryType.equals=" + DEFAULT_ENTRY_TYPE, "entryType.equals=" + UPDATED_ENTRY_TYPE);
    }

    @Test
    @Transactional
    void getAllLedgersByEntryTypeIsInShouldWork() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where entryType in
        defaultLedgerFiltering("entryType.in=" + DEFAULT_ENTRY_TYPE + "," + UPDATED_ENTRY_TYPE, "entryType.in=" + UPDATED_ENTRY_TYPE);
    }

    @Test
    @Transactional
    void getAllLedgersByEntryTypeIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where entryType is not null
        defaultLedgerFiltering("entryType.specified=true", "entryType.specified=false");
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta equals to
        defaultLedgerFiltering("pointsDelta.equals=" + DEFAULT_POINTS_DELTA, "pointsDelta.equals=" + UPDATED_POINTS_DELTA);
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsInShouldWork() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta in
        defaultLedgerFiltering(
            "pointsDelta.in=" + DEFAULT_POINTS_DELTA + "," + UPDATED_POINTS_DELTA,
            "pointsDelta.in=" + UPDATED_POINTS_DELTA
        );
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta is not null
        defaultLedgerFiltering("pointsDelta.specified=true", "pointsDelta.specified=false");
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta is greater than or equal to
        defaultLedgerFiltering(
            "pointsDelta.greaterThanOrEqual=" + DEFAULT_POINTS_DELTA,
            "pointsDelta.greaterThanOrEqual=" + UPDATED_POINTS_DELTA
        );
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta is less than or equal to
        defaultLedgerFiltering(
            "pointsDelta.lessThanOrEqual=" + DEFAULT_POINTS_DELTA,
            "pointsDelta.lessThanOrEqual=" + SMALLER_POINTS_DELTA
        );
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta is less than
        defaultLedgerFiltering("pointsDelta.lessThan=" + UPDATED_POINTS_DELTA, "pointsDelta.lessThan=" + DEFAULT_POINTS_DELTA);
    }

    @Test
    @Transactional
    void getAllLedgersByPointsDeltaIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where pointsDelta is greater than
        defaultLedgerFiltering("pointsDelta.greaterThan=" + SMALLER_POINTS_DELTA, "pointsDelta.greaterThan=" + DEFAULT_POINTS_DELTA);
    }

    @Test
    @Transactional
    void getAllLedgersByExpiresAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where expiresAt equals to
        defaultLedgerFiltering("expiresAt.equals=" + DEFAULT_EXPIRES_AT, "expiresAt.equals=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllLedgersByExpiresAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where expiresAt in
        defaultLedgerFiltering("expiresAt.in=" + DEFAULT_EXPIRES_AT + "," + UPDATED_EXPIRES_AT, "expiresAt.in=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllLedgersByExpiresAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where expiresAt is not null
        defaultLedgerFiltering("expiresAt.specified=true", "expiresAt.specified=false");
    }

    @Test
    @Transactional
    void getAllLedgersByCreatedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where createdAt equals to
        defaultLedgerFiltering("createdAt.equals=" + DEFAULT_CREATED_AT, "createdAt.equals=" + UPDATED_CREATED_AT);
    }

    @Test
    @Transactional
    void getAllLedgersByCreatedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where createdAt in
        defaultLedgerFiltering("createdAt.in=" + DEFAULT_CREATED_AT + "," + UPDATED_CREATED_AT, "createdAt.in=" + UPDATED_CREATED_AT);
    }

    @Test
    @Transactional
    void getAllLedgersByCreatedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        // Get all the ledgerList where createdAt is not null
        defaultLedgerFiltering("createdAt.specified=true", "createdAt.specified=false");
    }

    @Test
    @Transactional
    void getAllLedgersByWalletIsEqualToSomething() throws Exception {
        Wallet wallet;
        if (TestUtil.findAll(em, Wallet.class).isEmpty()) {
            ledgerRepository.saveAndFlush(ledger);
            wallet = WalletResourceIT.createEntity(em);
        } else {
            wallet = TestUtil.findAll(em, Wallet.class).getFirst();
        }
        em.persist(wallet);
        em.flush();
        ledger.setWallet(wallet);
        ledgerRepository.saveAndFlush(ledger);
        Long walletId = wallet.getId();
        // Get all the ledgerList where wallet equals to walletId
        defaultLedgerShouldBeFound("walletId.equals=" + walletId);

        // Get all the ledgerList where wallet equals to (walletId + 1)
        defaultLedgerShouldNotBeFound("walletId.equals=" + (walletId + 1));
    }

    @Test
    @Transactional
    void getAllLedgersByInvoiceIsEqualToSomething() throws Exception {
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            ledgerRepository.saveAndFlush(ledger);
            invoice = InvoiceResourceIT.createEntity(em);
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        em.persist(invoice);
        em.flush();
        ledger.setInvoice(invoice);
        ledgerRepository.saveAndFlush(ledger);
        Long invoiceId = invoice.getId();
        // Get all the ledgerList where invoice equals to invoiceId
        defaultLedgerShouldBeFound("invoiceId.equals=" + invoiceId);

        // Get all the ledgerList where invoice equals to (invoiceId + 1)
        defaultLedgerShouldNotBeFound("invoiceId.equals=" + (invoiceId + 1));
    }

    @Test
    @Transactional
    void getAllLedgersByVoucherIsEqualToSomething() throws Exception {
        Voucher voucher;
        if (TestUtil.findAll(em, Voucher.class).isEmpty()) {
            ledgerRepository.saveAndFlush(ledger);
            voucher = VoucherResourceIT.createEntity(em);
        } else {
            voucher = TestUtil.findAll(em, Voucher.class).getFirst();
        }
        em.persist(voucher);
        em.flush();
        ledger.setVoucher(voucher);
        ledgerRepository.saveAndFlush(ledger);
        Long voucherId = voucher.getId();
        // Get all the ledgerList where voucher equals to voucherId
        defaultLedgerShouldBeFound("voucherId.equals=" + voucherId);

        // Get all the ledgerList where voucher equals to (voucherId + 1)
        defaultLedgerShouldNotBeFound("voucherId.equals=" + (voucherId + 1));
    }

    @Test
    @Transactional
    void getAllLedgersByReferenceLedgerIsEqualToSomething() throws Exception {
        Ledger referenceLedger;
        if (TestUtil.findAll(em, Ledger.class).isEmpty()) {
            ledgerRepository.saveAndFlush(ledger);
            referenceLedger = LedgerResourceIT.createEntity(em);
        } else {
            referenceLedger = TestUtil.findAll(em, Ledger.class).getFirst();
        }
        em.persist(referenceLedger);
        em.flush();
        ledger.setReferenceLedger(referenceLedger);
        ledgerRepository.saveAndFlush(ledger);
        Long referenceLedgerId = referenceLedger.getId();
        // Get all the ledgerList where referenceLedger equals to referenceLedgerId
        defaultLedgerShouldBeFound("referenceLedgerId.equals=" + referenceLedgerId);

        // Get all the ledgerList where referenceLedger equals to (referenceLedgerId + 1)
        defaultLedgerShouldNotBeFound("referenceLedgerId.equals=" + (referenceLedgerId + 1));
    }

    private void defaultLedgerFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultLedgerShouldBeFound(shouldBeFound);
        defaultLedgerShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultLedgerShouldBeFound(String filter) throws Exception {
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(ledger.getId().intValue())))
            .andExpect(jsonPath("$.[*].entryType").value(hasItem(DEFAULT_ENTRY_TYPE.toString())))
            .andExpect(jsonPath("$.[*].pointsDelta").value(hasItem(DEFAULT_POINTS_DELTA)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())));

        // Check, that the count call also returns 1
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultLedgerShouldNotBeFound(String filter) throws Exception {
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restLedgerMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingLedger() throws Exception {
        // Get the ledger
        restLedgerMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingLedger() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledger
        Ledger updatedLedger = ledgerRepository.findById(ledger.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedLedger are not directly saved in db
        em.detach(updatedLedger);
        updatedLedger
            .entryType(UPDATED_ENTRY_TYPE)
            .pointsDelta(UPDATED_POINTS_DELTA)
            .expiresAt(UPDATED_EXPIRES_AT)
            .createdAt(UPDATED_CREATED_AT);
        LedgerDTO ledgerDTO = ledgerMapper.toDto(updatedLedger);

        restLedgerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, ledgerDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO))
            )
            .andExpect(status().isOk());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedLedgerToMatchAllProperties(updatedLedger);
    }

    @Test
    @Transactional
    void putNonExistingLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, ledgerDTO.getId()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(ledgerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateLedgerWithPatch() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledger using partial update
        Ledger partialUpdatedLedger = new Ledger();
        partialUpdatedLedger.setId(ledger.getId());

        restLedgerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLedger.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLedger))
            )
            .andExpect(status().isOk());

        // Validate the Ledger in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLedgerUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedLedger, ledger), getPersistedLedger(ledger));
    }

    @Test
    @Transactional
    void fullUpdateLedgerWithPatch() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledger using partial update
        Ledger partialUpdatedLedger = new Ledger();
        partialUpdatedLedger.setId(ledger.getId());

        partialUpdatedLedger
            .entryType(UPDATED_ENTRY_TYPE)
            .pointsDelta(UPDATED_POINTS_DELTA)
            .expiresAt(UPDATED_EXPIRES_AT)
            .createdAt(UPDATED_CREATED_AT);

        restLedgerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLedger.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLedger))
            )
            .andExpect(status().isOk());

        // Validate the Ledger in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLedgerUpdatableFieldsEquals(partialUpdatedLedger, getPersistedLedger(partialUpdatedLedger));
    }

    @Test
    @Transactional
    void patchNonExistingLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, ledgerDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(ledgerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(ledgerDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamLedger() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledger.setId(longCount.incrementAndGet());

        // Create the Ledger
        LedgerDTO ledgerDTO = ledgerMapper.toDto(ledger);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(ledgerDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Ledger in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteLedger() throws Exception {
        // Initialize the database
        insertedLedger = ledgerRepository.saveAndFlush(ledger);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the ledger
        restLedgerMockMvc
            .perform(delete(ENTITY_API_URL_ID, ledger.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return ledgerRepository.count();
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

    protected Ledger getPersistedLedger(Ledger ledger) {
        return ledgerRepository.findById(ledger.getId()).orElseThrow();
    }

    protected void assertPersistedLedgerToMatchAllProperties(Ledger expectedLedger) {
        assertLedgerAllPropertiesEquals(expectedLedger, getPersistedLedger(expectedLedger));
    }

    protected void assertPersistedLedgerToMatchUpdatableProperties(Ledger expectedLedger) {
        assertLedgerAllUpdatablePropertiesEquals(expectedLedger, getPersistedLedger(expectedLedger));
    }
}
