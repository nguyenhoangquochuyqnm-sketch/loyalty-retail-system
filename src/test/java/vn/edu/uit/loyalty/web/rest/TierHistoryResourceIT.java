package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.TierHistoryAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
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
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.service.TierHistoryService;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;
import vn.edu.uit.loyalty.service.mapper.TierHistoryMapper;

/**
 * Integration tests for the {@link TierHistoryResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class TierHistoryResourceIT {

    private static final TierChangeReason DEFAULT_REASON = TierChangeReason.UPGRADE;
    private static final TierChangeReason UPDATED_REASON = TierChangeReason.DOWNGRADE;

    private static final BigDecimal DEFAULT_PERIOD_SPENDING = new BigDecimal(1);
    private static final BigDecimal UPDATED_PERIOD_SPENDING = new BigDecimal(2);
    private static final BigDecimal SMALLER_PERIOD_SPENDING = new BigDecimal(1 - 1);

    private static final Instant DEFAULT_CHANGED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CHANGED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/tier-histories";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private TierHistoryRepository tierHistoryRepository;

    @Mock
    private TierHistoryRepository tierHistoryRepositoryMock;

    @Autowired
    private TierHistoryMapper tierHistoryMapper;

    @Mock
    private TierHistoryService tierHistoryServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restTierHistoryMockMvc;

    private TierHistory tierHistory;

    private TierHistory insertedTierHistory;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static TierHistory createEntity(EntityManager em) {
        TierHistory tierHistory = new TierHistory()
            .reason(DEFAULT_REASON)
            .periodSpending(DEFAULT_PERIOD_SPENDING)
            .changedAt(DEFAULT_CHANGED_AT);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        tierHistory.setMember(member);
        // Add required entity
        MembershipTier membershipTier;
        if (TestUtil.findAll(em, MembershipTier.class).isEmpty()) {
            membershipTier = MembershipTierResourceIT.createEntity();
            em.persist(membershipTier);
            em.flush();
        } else {
            membershipTier = TestUtil.findAll(em, MembershipTier.class).getFirst();
        }
        tierHistory.setToTier(membershipTier);
        return tierHistory;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static TierHistory createUpdatedEntity(EntityManager em) {
        TierHistory updatedTierHistory = new TierHistory()
            .reason(UPDATED_REASON)
            .periodSpending(UPDATED_PERIOD_SPENDING)
            .changedAt(UPDATED_CHANGED_AT);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createUpdatedEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        updatedTierHistory.setMember(member);
        // Add required entity
        MembershipTier membershipTier;
        if (TestUtil.findAll(em, MembershipTier.class).isEmpty()) {
            membershipTier = MembershipTierResourceIT.createUpdatedEntity();
            em.persist(membershipTier);
            em.flush();
        } else {
            membershipTier = TestUtil.findAll(em, MembershipTier.class).getFirst();
        }
        updatedTierHistory.setToTier(membershipTier);
        return updatedTierHistory;
    }

    @BeforeEach
    void initTest() {
        tierHistory = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedTierHistory != null) {
            tierHistoryRepository.delete(insertedTierHistory);
            insertedTierHistory = null;
        }
    }

    @Test
    @Transactional
    void createTierHistory() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);
        var returnedTierHistoryDTO = om.readValue(
            restTierHistoryMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            TierHistoryDTO.class
        );

        // Validate the TierHistory in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedTierHistory = tierHistoryMapper.toEntity(returnedTierHistoryDTO);
        assertTierHistoryUpdatableFieldsEquals(returnedTierHistory, getPersistedTierHistory(returnedTierHistory));

        insertedTierHistory = returnedTierHistory;
    }

    @Test
    @Transactional
    void createTierHistoryWithExistingId() throws Exception {
        // Create the TierHistory with an existing ID
        tierHistory.setId(1L);
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restTierHistoryMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isBadRequest());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkReasonIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        tierHistory.setReason(null);

        // Create the TierHistory, which fails.
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        restTierHistoryMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkPeriodSpendingIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        tierHistory.setPeriodSpending(null);

        // Create the TierHistory, which fails.
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        restTierHistoryMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkChangedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        tierHistory.setChangedAt(null);

        // Create the TierHistory, which fails.
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        restTierHistoryMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllTierHistories() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(tierHistory.getId().intValue())))
            .andExpect(jsonPath("$.[*].reason").value(hasItem(DEFAULT_REASON.toString())))
            .andExpect(jsonPath("$.[*].periodSpending").value(hasItem(sameNumber(DEFAULT_PERIOD_SPENDING))))
            .andExpect(jsonPath("$.[*].changedAt").value(hasItem(DEFAULT_CHANGED_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllTierHistoriesWithEagerRelationshipsIsEnabled() throws Exception {
        when(tierHistoryServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restTierHistoryMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(tierHistoryServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllTierHistoriesWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(tierHistoryServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restTierHistoryMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(tierHistoryRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getTierHistory() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get the tierHistory
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL_ID, tierHistory.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(tierHistory.getId().intValue()))
            .andExpect(jsonPath("$.reason").value(DEFAULT_REASON.toString()))
            .andExpect(jsonPath("$.periodSpending").value(sameNumber(DEFAULT_PERIOD_SPENDING)))
            .andExpect(jsonPath("$.changedAt").value(DEFAULT_CHANGED_AT.toString()));
    }

    @Test
    @Transactional
    void getTierHistoriesByIdFiltering() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        Long id = tierHistory.getId();

        defaultTierHistoryFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultTierHistoryFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultTierHistoryFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByReasonIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where reason equals to
        defaultTierHistoryFiltering("reason.equals=" + DEFAULT_REASON, "reason.equals=" + UPDATED_REASON);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByReasonIsInShouldWork() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where reason in
        defaultTierHistoryFiltering("reason.in=" + DEFAULT_REASON + "," + UPDATED_REASON, "reason.in=" + UPDATED_REASON);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByReasonIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where reason is not null
        defaultTierHistoryFiltering("reason.specified=true", "reason.specified=false");
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending equals to
        defaultTierHistoryFiltering("periodSpending.equals=" + DEFAULT_PERIOD_SPENDING, "periodSpending.equals=" + UPDATED_PERIOD_SPENDING);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsInShouldWork() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending in
        defaultTierHistoryFiltering(
            "periodSpending.in=" + DEFAULT_PERIOD_SPENDING + "," + UPDATED_PERIOD_SPENDING,
            "periodSpending.in=" + UPDATED_PERIOD_SPENDING
        );
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending is not null
        defaultTierHistoryFiltering("periodSpending.specified=true", "periodSpending.specified=false");
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending is greater than or equal to
        defaultTierHistoryFiltering(
            "periodSpending.greaterThanOrEqual=" + DEFAULT_PERIOD_SPENDING,
            "periodSpending.greaterThanOrEqual=" + UPDATED_PERIOD_SPENDING
        );
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending is less than or equal to
        defaultTierHistoryFiltering(
            "periodSpending.lessThanOrEqual=" + DEFAULT_PERIOD_SPENDING,
            "periodSpending.lessThanOrEqual=" + SMALLER_PERIOD_SPENDING
        );
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending is less than
        defaultTierHistoryFiltering(
            "periodSpending.lessThan=" + UPDATED_PERIOD_SPENDING,
            "periodSpending.lessThan=" + DEFAULT_PERIOD_SPENDING
        );
    }

    @Test
    @Transactional
    void getAllTierHistoriesByPeriodSpendingIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where periodSpending is greater than
        defaultTierHistoryFiltering(
            "periodSpending.greaterThan=" + SMALLER_PERIOD_SPENDING,
            "periodSpending.greaterThan=" + DEFAULT_PERIOD_SPENDING
        );
    }

    @Test
    @Transactional
    void getAllTierHistoriesByChangedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where changedAt equals to
        defaultTierHistoryFiltering("changedAt.equals=" + DEFAULT_CHANGED_AT, "changedAt.equals=" + UPDATED_CHANGED_AT);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByChangedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where changedAt in
        defaultTierHistoryFiltering("changedAt.in=" + DEFAULT_CHANGED_AT + "," + UPDATED_CHANGED_AT, "changedAt.in=" + UPDATED_CHANGED_AT);
    }

    @Test
    @Transactional
    void getAllTierHistoriesByChangedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        // Get all the tierHistoryList where changedAt is not null
        defaultTierHistoryFiltering("changedAt.specified=true", "changedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllTierHistoriesByMemberIsEqualToSomething() throws Exception {
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            tierHistoryRepository.saveAndFlush(tierHistory);
            member = MemberResourceIT.createEntity(em);
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        em.persist(member);
        em.flush();
        tierHistory.setMember(member);
        tierHistoryRepository.saveAndFlush(tierHistory);
        Long memberId = member.getId();
        // Get all the tierHistoryList where member equals to memberId
        defaultTierHistoryShouldBeFound("memberId.equals=" + memberId);

        // Get all the tierHistoryList where member equals to (memberId + 1)
        defaultTierHistoryShouldNotBeFound("memberId.equals=" + (memberId + 1));
    }

    @Test
    @Transactional
    void getAllTierHistoriesByFromTierIsEqualToSomething() throws Exception {
        MembershipTier fromTier;
        if (TestUtil.findAll(em, MembershipTier.class).isEmpty()) {
            tierHistoryRepository.saveAndFlush(tierHistory);
            fromTier = MembershipTierResourceIT.createEntity();
        } else {
            fromTier = TestUtil.findAll(em, MembershipTier.class).getFirst();
        }
        em.persist(fromTier);
        em.flush();
        tierHistory.setFromTier(fromTier);
        tierHistoryRepository.saveAndFlush(tierHistory);
        Long fromTierId = fromTier.getId();
        // Get all the tierHistoryList where fromTier equals to fromTierId
        defaultTierHistoryShouldBeFound("fromTierId.equals=" + fromTierId);

        // Get all the tierHistoryList where fromTier equals to (fromTierId + 1)
        defaultTierHistoryShouldNotBeFound("fromTierId.equals=" + (fromTierId + 1));
    }

    @Test
    @Transactional
    void getAllTierHistoriesByToTierIsEqualToSomething() throws Exception {
        MembershipTier toTier;
        if (TestUtil.findAll(em, MembershipTier.class).isEmpty()) {
            tierHistoryRepository.saveAndFlush(tierHistory);
            toTier = MembershipTierResourceIT.createEntity();
        } else {
            toTier = TestUtil.findAll(em, MembershipTier.class).getFirst();
        }
        em.persist(toTier);
        em.flush();
        tierHistory.setToTier(toTier);
        tierHistoryRepository.saveAndFlush(tierHistory);
        Long toTierId = toTier.getId();
        // Get all the tierHistoryList where toTier equals to toTierId
        defaultTierHistoryShouldBeFound("toTierId.equals=" + toTierId);

        // Get all the tierHistoryList where toTier equals to (toTierId + 1)
        defaultTierHistoryShouldNotBeFound("toTierId.equals=" + (toTierId + 1));
    }

    private void defaultTierHistoryFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultTierHistoryShouldBeFound(shouldBeFound);
        defaultTierHistoryShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultTierHistoryShouldBeFound(String filter) throws Exception {
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(tierHistory.getId().intValue())))
            .andExpect(jsonPath("$.[*].reason").value(hasItem(DEFAULT_REASON.toString())))
            .andExpect(jsonPath("$.[*].periodSpending").value(hasItem(sameNumber(DEFAULT_PERIOD_SPENDING))))
            .andExpect(jsonPath("$.[*].changedAt").value(hasItem(DEFAULT_CHANGED_AT.toString())));

        // Check, that the count call also returns 1
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultTierHistoryShouldNotBeFound(String filter) throws Exception {
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restTierHistoryMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingTierHistory() throws Exception {
        // Get the tierHistory
        restTierHistoryMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingTierHistory() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the tierHistory
        TierHistory updatedTierHistory = tierHistoryRepository.findById(tierHistory.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedTierHistory are not directly saved in db
        em.detach(updatedTierHistory);
        updatedTierHistory.reason(UPDATED_REASON).periodSpending(UPDATED_PERIOD_SPENDING).changedAt(UPDATED_CHANGED_AT);
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(updatedTierHistory);

        restTierHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, tierHistoryDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(tierHistoryDTO))
            )
            .andExpect(status().isOk());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedTierHistoryToMatchAllProperties(updatedTierHistory);
    }

    @Test
    @Transactional
    void putNonExistingTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, tierHistoryDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(tierHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(tierHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateTierHistoryWithPatch() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the tierHistory using partial update
        TierHistory partialUpdatedTierHistory = new TierHistory();
        partialUpdatedTierHistory.setId(tierHistory.getId());

        partialUpdatedTierHistory.changedAt(UPDATED_CHANGED_AT);

        restTierHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedTierHistory.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedTierHistory))
            )
            .andExpect(status().isOk());

        // Validate the TierHistory in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertTierHistoryUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedTierHistory, tierHistory),
            getPersistedTierHistory(tierHistory)
        );
    }

    @Test
    @Transactional
    void fullUpdateTierHistoryWithPatch() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the tierHistory using partial update
        TierHistory partialUpdatedTierHistory = new TierHistory();
        partialUpdatedTierHistory.setId(tierHistory.getId());

        partialUpdatedTierHistory.reason(UPDATED_REASON).periodSpending(UPDATED_PERIOD_SPENDING).changedAt(UPDATED_CHANGED_AT);

        restTierHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedTierHistory.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedTierHistory))
            )
            .andExpect(status().isOk());

        // Validate the TierHistory in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertTierHistoryUpdatableFieldsEquals(partialUpdatedTierHistory, getPersistedTierHistory(partialUpdatedTierHistory));
    }

    @Test
    @Transactional
    void patchNonExistingTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, tierHistoryDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(tierHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(tierHistoryDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamTierHistory() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        tierHistory.setId(longCount.incrementAndGet());

        // Create the TierHistory
        TierHistoryDTO tierHistoryDTO = tierHistoryMapper.toDto(tierHistory);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restTierHistoryMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(tierHistoryDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the TierHistory in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteTierHistory() throws Exception {
        // Initialize the database
        insertedTierHistory = tierHistoryRepository.saveAndFlush(tierHistory);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the tierHistory
        restTierHistoryMockMvc
            .perform(delete(ENTITY_API_URL_ID, tierHistory.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return tierHistoryRepository.count();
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

    protected TierHistory getPersistedTierHistory(TierHistory tierHistory) {
        return tierHistoryRepository.findById(tierHistory.getId()).orElseThrow();
    }

    protected void assertPersistedTierHistoryToMatchAllProperties(TierHistory expectedTierHistory) {
        assertTierHistoryAllPropertiesEquals(expectedTierHistory, getPersistedTierHistory(expectedTierHistory));
    }

    protected void assertPersistedTierHistoryToMatchUpdatableProperties(TierHistory expectedTierHistory) {
        assertTierHistoryAllUpdatablePropertiesEquals(expectedTierHistory, getPersistedTierHistory(expectedTierHistory));
    }
}
