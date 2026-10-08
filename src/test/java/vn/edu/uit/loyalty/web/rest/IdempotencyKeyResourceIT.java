package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.IdempotencyKeyAsserts.*;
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
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;
import vn.edu.uit.loyalty.service.IdempotencyKeyService;
import vn.edu.uit.loyalty.service.dto.IdempotencyKeyDTO;
import vn.edu.uit.loyalty.service.mapper.IdempotencyKeyMapper;

/**
 * Integration tests for the {@link IdempotencyKeyResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class IdempotencyKeyResourceIT {

    private static final String DEFAULT_ID_KEY = "AAAAAAAAAA";
    private static final String UPDATED_ID_KEY = "BBBBBBBBBB";

    private static final String DEFAULT_RESPONSE_SNAPSHOT = "AAAAAAAAAA";
    private static final String UPDATED_RESPONSE_SNAPSHOT = "BBBBBBBBBB";

    private static final Instant DEFAULT_CREATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CREATED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_EXPIRES_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_EXPIRES_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/idempotency-keys";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepositoryMock;

    @Autowired
    private IdempotencyKeyMapper idempotencyKeyMapper;

    @Mock
    private IdempotencyKeyService idempotencyKeyServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restIdempotencyKeyMockMvc;

    private IdempotencyKey idempotencyKey;

    private IdempotencyKey insertedIdempotencyKey;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static IdempotencyKey createEntity(EntityManager em) {
        IdempotencyKey idempotencyKey = new IdempotencyKey()
            .idKey(DEFAULT_ID_KEY)
            .responseSnapshot(DEFAULT_RESPONSE_SNAPSHOT)
            .createdAt(DEFAULT_CREATED_AT)
            .expiresAt(DEFAULT_EXPIRES_AT);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        idempotencyKey.setMember(member);
        return idempotencyKey;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static IdempotencyKey createUpdatedEntity(EntityManager em) {
        IdempotencyKey updatedIdempotencyKey = new IdempotencyKey()
            .idKey(UPDATED_ID_KEY)
            .responseSnapshot(UPDATED_RESPONSE_SNAPSHOT)
            .createdAt(UPDATED_CREATED_AT)
            .expiresAt(UPDATED_EXPIRES_AT);
        // Add required entity
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            member = MemberResourceIT.createUpdatedEntity(em);
            em.persist(member);
            em.flush();
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        updatedIdempotencyKey.setMember(member);
        return updatedIdempotencyKey;
    }

    @BeforeEach
    void initTest() {
        idempotencyKey = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedIdempotencyKey != null) {
            idempotencyKeyRepository.delete(insertedIdempotencyKey);
            insertedIdempotencyKey = null;
        }
    }

    @Test
    @Transactional
    void createIdempotencyKey() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);
        var returnedIdempotencyKeyDTO = om.readValue(
            restIdempotencyKeyMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            IdempotencyKeyDTO.class
        );

        // Validate the IdempotencyKey in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedIdempotencyKey = idempotencyKeyMapper.toEntity(returnedIdempotencyKeyDTO);
        assertIdempotencyKeyUpdatableFieldsEquals(returnedIdempotencyKey, getPersistedIdempotencyKey(returnedIdempotencyKey));

        insertedIdempotencyKey = returnedIdempotencyKey;
    }

    @Test
    @Transactional
    void createIdempotencyKeyWithExistingId() throws Exception {
        // Create the IdempotencyKey with an existing ID
        idempotencyKey.setId(1L);
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restIdempotencyKeyMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isBadRequest());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkIdKeyIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        idempotencyKey.setIdKey(null);

        // Create the IdempotencyKey, which fails.
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        restIdempotencyKeyMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkCreatedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        idempotencyKey.setCreatedAt(null);

        // Create the IdempotencyKey, which fails.
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        restIdempotencyKeyMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkExpiresAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        idempotencyKey.setExpiresAt(null);

        // Create the IdempotencyKey, which fails.
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        restIdempotencyKeyMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeys() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(idempotencyKey.getId().intValue())))
            .andExpect(jsonPath("$.[*].idKey").value(hasItem(DEFAULT_ID_KEY)))
            .andExpect(jsonPath("$.[*].responseSnapshot").value(hasItem(DEFAULT_RESPONSE_SNAPSHOT)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllIdempotencyKeysWithEagerRelationshipsIsEnabled() throws Exception {
        when(idempotencyKeyServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restIdempotencyKeyMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(idempotencyKeyServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllIdempotencyKeysWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(idempotencyKeyServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restIdempotencyKeyMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(idempotencyKeyRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getIdempotencyKey() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get the idempotencyKey
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL_ID, idempotencyKey.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(idempotencyKey.getId().intValue()))
            .andExpect(jsonPath("$.idKey").value(DEFAULT_ID_KEY))
            .andExpect(jsonPath("$.responseSnapshot").value(DEFAULT_RESPONSE_SNAPSHOT))
            .andExpect(jsonPath("$.createdAt").value(DEFAULT_CREATED_AT.toString()))
            .andExpect(jsonPath("$.expiresAt").value(DEFAULT_EXPIRES_AT.toString()));
    }

    @Test
    @Transactional
    void getIdempotencyKeysByIdFiltering() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        Long id = idempotencyKey.getId();

        defaultIdempotencyKeyFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultIdempotencyKeyFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultIdempotencyKeyFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByIdKeyIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where idKey equals to
        defaultIdempotencyKeyFiltering("idKey.equals=" + DEFAULT_ID_KEY, "idKey.equals=" + UPDATED_ID_KEY);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByIdKeyIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where idKey in
        defaultIdempotencyKeyFiltering("idKey.in=" + DEFAULT_ID_KEY + "," + UPDATED_ID_KEY, "idKey.in=" + UPDATED_ID_KEY);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByIdKeyIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where idKey is not null
        defaultIdempotencyKeyFiltering("idKey.specified=true", "idKey.specified=false");
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByIdKeyContainsSomething() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where idKey contains
        defaultIdempotencyKeyFiltering("idKey.contains=" + DEFAULT_ID_KEY, "idKey.contains=" + UPDATED_ID_KEY);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByIdKeyNotContainsSomething() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where idKey does not contain
        defaultIdempotencyKeyFiltering("idKey.doesNotContain=" + UPDATED_ID_KEY, "idKey.doesNotContain=" + DEFAULT_ID_KEY);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByCreatedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where createdAt equals to
        defaultIdempotencyKeyFiltering("createdAt.equals=" + DEFAULT_CREATED_AT, "createdAt.equals=" + UPDATED_CREATED_AT);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByCreatedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where createdAt in
        defaultIdempotencyKeyFiltering(
            "createdAt.in=" + DEFAULT_CREATED_AT + "," + UPDATED_CREATED_AT,
            "createdAt.in=" + UPDATED_CREATED_AT
        );
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByCreatedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where createdAt is not null
        defaultIdempotencyKeyFiltering("createdAt.specified=true", "createdAt.specified=false");
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByExpiresAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where expiresAt equals to
        defaultIdempotencyKeyFiltering("expiresAt.equals=" + DEFAULT_EXPIRES_AT, "expiresAt.equals=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByExpiresAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where expiresAt in
        defaultIdempotencyKeyFiltering(
            "expiresAt.in=" + DEFAULT_EXPIRES_AT + "," + UPDATED_EXPIRES_AT,
            "expiresAt.in=" + UPDATED_EXPIRES_AT
        );
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByExpiresAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        // Get all the idempotencyKeyList where expiresAt is not null
        defaultIdempotencyKeyFiltering("expiresAt.specified=true", "expiresAt.specified=false");
    }

    @Test
    @Transactional
    void getAllIdempotencyKeysByMemberIsEqualToSomething() throws Exception {
        Member member;
        if (TestUtil.findAll(em, Member.class).isEmpty()) {
            idempotencyKeyRepository.saveAndFlush(idempotencyKey);
            member = MemberResourceIT.createEntity(em);
        } else {
            member = TestUtil.findAll(em, Member.class).getFirst();
        }
        em.persist(member);
        em.flush();
        idempotencyKey.setMember(member);
        idempotencyKeyRepository.saveAndFlush(idempotencyKey);
        Long memberId = member.getId();
        // Get all the idempotencyKeyList where member equals to memberId
        defaultIdempotencyKeyShouldBeFound("memberId.equals=" + memberId);

        // Get all the idempotencyKeyList where member equals to (memberId + 1)
        defaultIdempotencyKeyShouldNotBeFound("memberId.equals=" + (memberId + 1));
    }

    private void defaultIdempotencyKeyFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultIdempotencyKeyShouldBeFound(shouldBeFound);
        defaultIdempotencyKeyShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultIdempotencyKeyShouldBeFound(String filter) throws Exception {
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(idempotencyKey.getId().intValue())))
            .andExpect(jsonPath("$.[*].idKey").value(hasItem(DEFAULT_ID_KEY)))
            .andExpect(jsonPath("$.[*].responseSnapshot").value(hasItem(DEFAULT_RESPONSE_SNAPSHOT)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())));

        // Check, that the count call also returns 1
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultIdempotencyKeyShouldNotBeFound(String filter) throws Exception {
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restIdempotencyKeyMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingIdempotencyKey() throws Exception {
        // Get the idempotencyKey
        restIdempotencyKeyMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingIdempotencyKey() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the idempotencyKey
        IdempotencyKey updatedIdempotencyKey = idempotencyKeyRepository.findById(idempotencyKey.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedIdempotencyKey are not directly saved in db
        em.detach(updatedIdempotencyKey);
        updatedIdempotencyKey
            .idKey(UPDATED_ID_KEY)
            .responseSnapshot(UPDATED_RESPONSE_SNAPSHOT)
            .createdAt(UPDATED_CREATED_AT)
            .expiresAt(UPDATED_EXPIRES_AT);
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(updatedIdempotencyKey);

        restIdempotencyKeyMockMvc
            .perform(
                put(ENTITY_API_URL_ID, idempotencyKeyDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(idempotencyKeyDTO))
            )
            .andExpect(status().isOk());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedIdempotencyKeyToMatchAllProperties(updatedIdempotencyKey);
    }

    @Test
    @Transactional
    void putNonExistingIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(
                put(ENTITY_API_URL_ID, idempotencyKeyDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(idempotencyKeyDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(idempotencyKeyDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateIdempotencyKeyWithPatch() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the idempotencyKey using partial update
        IdempotencyKey partialUpdatedIdempotencyKey = new IdempotencyKey();
        partialUpdatedIdempotencyKey.setId(idempotencyKey.getId());

        partialUpdatedIdempotencyKey.responseSnapshot(UPDATED_RESPONSE_SNAPSHOT);

        restIdempotencyKeyMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedIdempotencyKey.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedIdempotencyKey))
            )
            .andExpect(status().isOk());

        // Validate the IdempotencyKey in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertIdempotencyKeyUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedIdempotencyKey, idempotencyKey),
            getPersistedIdempotencyKey(idempotencyKey)
        );
    }

    @Test
    @Transactional
    void fullUpdateIdempotencyKeyWithPatch() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the idempotencyKey using partial update
        IdempotencyKey partialUpdatedIdempotencyKey = new IdempotencyKey();
        partialUpdatedIdempotencyKey.setId(idempotencyKey.getId());

        partialUpdatedIdempotencyKey
            .idKey(UPDATED_ID_KEY)
            .responseSnapshot(UPDATED_RESPONSE_SNAPSHOT)
            .createdAt(UPDATED_CREATED_AT)
            .expiresAt(UPDATED_EXPIRES_AT);

        restIdempotencyKeyMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedIdempotencyKey.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedIdempotencyKey))
            )
            .andExpect(status().isOk());

        // Validate the IdempotencyKey in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertIdempotencyKeyUpdatableFieldsEquals(partialUpdatedIdempotencyKey, getPersistedIdempotencyKey(partialUpdatedIdempotencyKey));
    }

    @Test
    @Transactional
    void patchNonExistingIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, idempotencyKeyDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(idempotencyKeyDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(idempotencyKeyDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamIdempotencyKey() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        idempotencyKey.setId(longCount.incrementAndGet());

        // Create the IdempotencyKey
        IdempotencyKeyDTO idempotencyKeyDTO = idempotencyKeyMapper.toDto(idempotencyKey);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restIdempotencyKeyMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(idempotencyKeyDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the IdempotencyKey in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteIdempotencyKey() throws Exception {
        // Initialize the database
        insertedIdempotencyKey = idempotencyKeyRepository.saveAndFlush(idempotencyKey);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the idempotencyKey
        restIdempotencyKeyMockMvc
            .perform(delete(ENTITY_API_URL_ID, idempotencyKey.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return idempotencyKeyRepository.count();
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

    protected IdempotencyKey getPersistedIdempotencyKey(IdempotencyKey idempotencyKey) {
        return idempotencyKeyRepository.findById(idempotencyKey.getId()).orElseThrow();
    }

    protected void assertPersistedIdempotencyKeyToMatchAllProperties(IdempotencyKey expectedIdempotencyKey) {
        assertIdempotencyKeyAllPropertiesEquals(expectedIdempotencyKey, getPersistedIdempotencyKey(expectedIdempotencyKey));
    }

    protected void assertPersistedIdempotencyKeyToMatchUpdatableProperties(IdempotencyKey expectedIdempotencyKey) {
        assertIdempotencyKeyAllUpdatablePropertiesEquals(expectedIdempotencyKey, getPersistedIdempotencyKey(expectedIdempotencyKey));
    }
}
