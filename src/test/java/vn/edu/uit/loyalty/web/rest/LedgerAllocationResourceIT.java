package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.LedgerAllocationAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;

import jakarta.persistence.EntityManager;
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
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.LedgerAllocation;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerAllocationMapper;

/**
 * Integration tests for the {@link LedgerAllocationResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class LedgerAllocationResourceIT {

    private static final Integer DEFAULT_POINTS = 1;
    private static final Integer UPDATED_POINTS = 2;
    private static final Integer SMALLER_POINTS = 1 - 1;

    private static final String ENTITY_API_URL = "/api/ledger-allocations";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private LedgerAllocationRepository ledgerAllocationRepository;

    @Autowired
    private LedgerAllocationMapper ledgerAllocationMapper;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restLedgerAllocationMockMvc;

    private LedgerAllocation ledgerAllocation;

    private LedgerAllocation insertedLedgerAllocation;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static LedgerAllocation createEntity() {
        return new LedgerAllocation().points(DEFAULT_POINTS);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static LedgerAllocation createUpdatedEntity() {
        return new LedgerAllocation().points(UPDATED_POINTS);
    }

    @BeforeEach
    void initTest() {
        ledgerAllocation = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedLedgerAllocation != null) {
            ledgerAllocationRepository.delete(insertedLedgerAllocation);
            insertedLedgerAllocation = null;
        }
    }

    @Test
    @Transactional
    void createLedgerAllocation() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);
        var returnedLedgerAllocationDTO = om.readValue(
            restLedgerAllocationMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerAllocationDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            LedgerAllocationDTO.class
        );

        // Validate the LedgerAllocation in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedLedgerAllocation = ledgerAllocationMapper.toEntity(returnedLedgerAllocationDTO);
        assertLedgerAllocationUpdatableFieldsEquals(returnedLedgerAllocation, getPersistedLedgerAllocation(returnedLedgerAllocation));

        insertedLedgerAllocation = returnedLedgerAllocation;
    }

    @Test
    @Transactional
    void createLedgerAllocationWithExistingId() throws Exception {
        // Create the LedgerAllocation with an existing ID
        ledgerAllocation.setId(1L);
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restLedgerAllocationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerAllocationDTO)))
            .andExpect(status().isBadRequest());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkPointsIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        ledgerAllocation.setPoints(null);

        // Create the LedgerAllocation, which fails.
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        restLedgerAllocationMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerAllocationDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllLedgerAllocations() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(ledgerAllocation.getId().intValue())))
            .andExpect(jsonPath("$.[*].points").value(hasItem(DEFAULT_POINTS)));
    }

    @Test
    @Transactional
    void getLedgerAllocation() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get the ledgerAllocation
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL_ID, ledgerAllocation.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(ledgerAllocation.getId().intValue()))
            .andExpect(jsonPath("$.points").value(DEFAULT_POINTS));
    }

    @Test
    @Transactional
    void getLedgerAllocationsByIdFiltering() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        Long id = ledgerAllocation.getId();

        defaultLedgerAllocationFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultLedgerAllocationFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultLedgerAllocationFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points equals to
        defaultLedgerAllocationFiltering("points.equals=" + DEFAULT_POINTS, "points.equals=" + UPDATED_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsInShouldWork() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points in
        defaultLedgerAllocationFiltering("points.in=" + DEFAULT_POINTS + "," + UPDATED_POINTS, "points.in=" + UPDATED_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points is not null
        defaultLedgerAllocationFiltering("points.specified=true", "points.specified=false");
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points is greater than or equal to
        defaultLedgerAllocationFiltering("points.greaterThanOrEqual=" + DEFAULT_POINTS, "points.greaterThanOrEqual=" + UPDATED_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points is less than or equal to
        defaultLedgerAllocationFiltering("points.lessThanOrEqual=" + DEFAULT_POINTS, "points.lessThanOrEqual=" + SMALLER_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points is less than
        defaultLedgerAllocationFiltering("points.lessThan=" + UPDATED_POINTS, "points.lessThan=" + DEFAULT_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByPointsIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        // Get all the ledgerAllocationList where points is greater than
        defaultLedgerAllocationFiltering("points.greaterThan=" + SMALLER_POINTS, "points.greaterThan=" + DEFAULT_POINTS);
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsBySpendLedgerIsEqualToSomething() throws Exception {
        Ledger spendLedger;
        if (TestUtil.findAll(em, Ledger.class).isEmpty()) {
            ledgerAllocationRepository.saveAndFlush(ledgerAllocation);
            spendLedger = LedgerResourceIT.createEntity(em);
        } else {
            spendLedger = TestUtil.findAll(em, Ledger.class).getFirst();
        }
        em.persist(spendLedger);
        em.flush();
        ledgerAllocation.setSpendLedger(spendLedger);
        ledgerAllocationRepository.saveAndFlush(ledgerAllocation);
        Long spendLedgerId = spendLedger.getId();
        // Get all the ledgerAllocationList where spendLedger equals to spendLedgerId
        defaultLedgerAllocationShouldBeFound("spendLedgerId.equals=" + spendLedgerId);

        // Get all the ledgerAllocationList where spendLedger equals to (spendLedgerId + 1)
        defaultLedgerAllocationShouldNotBeFound("spendLedgerId.equals=" + (spendLedgerId + 1));
    }

    @Test
    @Transactional
    void getAllLedgerAllocationsByEarnLedgerIsEqualToSomething() throws Exception {
        Ledger earnLedger;
        if (TestUtil.findAll(em, Ledger.class).isEmpty()) {
            ledgerAllocationRepository.saveAndFlush(ledgerAllocation);
            earnLedger = LedgerResourceIT.createEntity(em);
        } else {
            earnLedger = TestUtil.findAll(em, Ledger.class).getFirst();
        }
        em.persist(earnLedger);
        em.flush();
        ledgerAllocation.setEarnLedger(earnLedger);
        ledgerAllocationRepository.saveAndFlush(ledgerAllocation);
        Long earnLedgerId = earnLedger.getId();
        // Get all the ledgerAllocationList where earnLedger equals to earnLedgerId
        defaultLedgerAllocationShouldBeFound("earnLedgerId.equals=" + earnLedgerId);

        // Get all the ledgerAllocationList where earnLedger equals to (earnLedgerId + 1)
        defaultLedgerAllocationShouldNotBeFound("earnLedgerId.equals=" + (earnLedgerId + 1));
    }

    private void defaultLedgerAllocationFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultLedgerAllocationShouldBeFound(shouldBeFound);
        defaultLedgerAllocationShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultLedgerAllocationShouldBeFound(String filter) throws Exception {
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(ledgerAllocation.getId().intValue())))
            .andExpect(jsonPath("$.[*].points").value(hasItem(DEFAULT_POINTS)));

        // Check, that the count call also returns 1
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultLedgerAllocationShouldNotBeFound(String filter) throws Exception {
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restLedgerAllocationMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingLedgerAllocation() throws Exception {
        // Get the ledgerAllocation
        restLedgerAllocationMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingLedgerAllocation() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledgerAllocation
        LedgerAllocation updatedLedgerAllocation = ledgerAllocationRepository.findById(ledgerAllocation.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedLedgerAllocation are not directly saved in db
        em.detach(updatedLedgerAllocation);
        updatedLedgerAllocation.points(UPDATED_POINTS);
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(updatedLedgerAllocation);

        restLedgerAllocationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, ledgerAllocationDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(ledgerAllocationDTO))
            )
            .andExpect(status().isOk());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedLedgerAllocationToMatchAllProperties(updatedLedgerAllocation);
    }

    @Test
    @Transactional
    void putNonExistingLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, ledgerAllocationDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(ledgerAllocationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(ledgerAllocationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(ledgerAllocationDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateLedgerAllocationWithPatch() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledgerAllocation using partial update
        LedgerAllocation partialUpdatedLedgerAllocation = new LedgerAllocation();
        partialUpdatedLedgerAllocation.setId(ledgerAllocation.getId());

        restLedgerAllocationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLedgerAllocation.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLedgerAllocation))
            )
            .andExpect(status().isOk());

        // Validate the LedgerAllocation in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLedgerAllocationUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedLedgerAllocation, ledgerAllocation),
            getPersistedLedgerAllocation(ledgerAllocation)
        );
    }

    @Test
    @Transactional
    void fullUpdateLedgerAllocationWithPatch() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the ledgerAllocation using partial update
        LedgerAllocation partialUpdatedLedgerAllocation = new LedgerAllocation();
        partialUpdatedLedgerAllocation.setId(ledgerAllocation.getId());

        partialUpdatedLedgerAllocation.points(UPDATED_POINTS);

        restLedgerAllocationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLedgerAllocation.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLedgerAllocation))
            )
            .andExpect(status().isOk());

        // Validate the LedgerAllocation in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLedgerAllocationUpdatableFieldsEquals(
            partialUpdatedLedgerAllocation,
            getPersistedLedgerAllocation(partialUpdatedLedgerAllocation)
        );
    }

    @Test
    @Transactional
    void patchNonExistingLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, ledgerAllocationDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(ledgerAllocationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(ledgerAllocationDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamLedgerAllocation() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        ledgerAllocation.setId(longCount.incrementAndGet());

        // Create the LedgerAllocation
        LedgerAllocationDTO ledgerAllocationDTO = ledgerAllocationMapper.toDto(ledgerAllocation);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLedgerAllocationMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(ledgerAllocationDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the LedgerAllocation in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteLedgerAllocation() throws Exception {
        // Initialize the database
        insertedLedgerAllocation = ledgerAllocationRepository.saveAndFlush(ledgerAllocation);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the ledgerAllocation
        restLedgerAllocationMockMvc
            .perform(delete(ENTITY_API_URL_ID, ledgerAllocation.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return ledgerAllocationRepository.count();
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

    protected LedgerAllocation getPersistedLedgerAllocation(LedgerAllocation ledgerAllocation) {
        return ledgerAllocationRepository.findById(ledgerAllocation.getId()).orElseThrow();
    }

    protected void assertPersistedLedgerAllocationToMatchAllProperties(LedgerAllocation expectedLedgerAllocation) {
        assertLedgerAllocationAllPropertiesEquals(expectedLedgerAllocation, getPersistedLedgerAllocation(expectedLedgerAllocation));
    }

    protected void assertPersistedLedgerAllocationToMatchUpdatableProperties(LedgerAllocation expectedLedgerAllocation) {
        assertLedgerAllocationAllUpdatablePropertiesEquals(
            expectedLedgerAllocation,
            getPersistedLedgerAllocation(expectedLedgerAllocation)
        );
    }
}
