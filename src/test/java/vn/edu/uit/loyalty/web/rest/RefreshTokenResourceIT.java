package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.RefreshTokenAsserts.*;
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
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.service.RefreshTokenService;
import vn.edu.uit.loyalty.service.dto.RefreshTokenDTO;
import vn.edu.uit.loyalty.service.mapper.RefreshTokenMapper;

/**
 * Integration tests for the {@link RefreshTokenResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class RefreshTokenResourceIT {

    private static final String DEFAULT_TOKEN_HASH = "AAAAAAAAAA";
    private static final String UPDATED_TOKEN_HASH = "BBBBBBBBBB";

    private static final Instant DEFAULT_EXPIRES_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_EXPIRES_AT = Instant.ofEpochMilli(1703571934839L);

    private static final Instant DEFAULT_REVOKED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_REVOKED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/refresh-tokens";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepositoryMock;

    @Autowired
    private RefreshTokenMapper refreshTokenMapper;

    @Mock
    private RefreshTokenService refreshTokenServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restRefreshTokenMockMvc;

    private RefreshToken refreshToken;

    private RefreshToken insertedRefreshToken;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static RefreshToken createEntity(EntityManager em) {
        RefreshToken refreshToken = new RefreshToken()
            .tokenHash(DEFAULT_TOKEN_HASH)
            .expiresAt(DEFAULT_EXPIRES_AT)
            .revokedAt(DEFAULT_REVOKED_AT);
        // Add required entity
        UserAccount userAccount;
        if (TestUtil.findAll(em, UserAccount.class).isEmpty()) {
            userAccount = UserAccountResourceIT.createEntity();
            em.persist(userAccount);
            em.flush();
        } else {
            userAccount = TestUtil.findAll(em, UserAccount.class).getFirst();
        }
        refreshToken.setUser(userAccount);
        return refreshToken;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static RefreshToken createUpdatedEntity(EntityManager em) {
        RefreshToken updatedRefreshToken = new RefreshToken()
            .tokenHash(UPDATED_TOKEN_HASH)
            .expiresAt(UPDATED_EXPIRES_AT)
            .revokedAt(UPDATED_REVOKED_AT);
        // Add required entity
        UserAccount userAccount;
        if (TestUtil.findAll(em, UserAccount.class).isEmpty()) {
            userAccount = UserAccountResourceIT.createUpdatedEntity();
            em.persist(userAccount);
            em.flush();
        } else {
            userAccount = TestUtil.findAll(em, UserAccount.class).getFirst();
        }
        updatedRefreshToken.setUser(userAccount);
        return updatedRefreshToken;
    }

    @BeforeEach
    void initTest() {
        refreshToken = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedRefreshToken != null) {
            refreshTokenRepository.delete(insertedRefreshToken);
            insertedRefreshToken = null;
        }
    }

    @Test
    @Transactional
    void createRefreshToken() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);
        var returnedRefreshTokenDTO = om.readValue(
            restRefreshTokenMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(refreshTokenDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            RefreshTokenDTO.class
        );

        // Validate the RefreshToken in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedRefreshToken = refreshTokenMapper.toEntity(returnedRefreshTokenDTO);
        assertRefreshTokenUpdatableFieldsEquals(returnedRefreshToken, getPersistedRefreshToken(returnedRefreshToken));

        insertedRefreshToken = returnedRefreshToken;
    }

    @Test
    @Transactional
    void createRefreshTokenWithExistingId() throws Exception {
        // Create the RefreshToken with an existing ID
        refreshToken.setId(1L);
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restRefreshTokenMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(refreshTokenDTO)))
            .andExpect(status().isBadRequest());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkTokenHashIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        refreshToken.setTokenHash(null);

        // Create the RefreshToken, which fails.
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        restRefreshTokenMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(refreshTokenDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkExpiresAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        refreshToken.setExpiresAt(null);

        // Create the RefreshToken, which fails.
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        restRefreshTokenMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(refreshTokenDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllRefreshTokens() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(refreshToken.getId().intValue())))
            .andExpect(jsonPath("$.[*].tokenHash").value(hasItem(DEFAULT_TOKEN_HASH)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].revokedAt").value(hasItem(DEFAULT_REVOKED_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllRefreshTokensWithEagerRelationshipsIsEnabled() throws Exception {
        when(refreshTokenServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restRefreshTokenMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(refreshTokenServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllRefreshTokensWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(refreshTokenServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restRefreshTokenMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(refreshTokenRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getRefreshToken() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get the refreshToken
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL_ID, refreshToken.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(refreshToken.getId().intValue()))
            .andExpect(jsonPath("$.tokenHash").value(DEFAULT_TOKEN_HASH))
            .andExpect(jsonPath("$.expiresAt").value(DEFAULT_EXPIRES_AT.toString()))
            .andExpect(jsonPath("$.revokedAt").value(DEFAULT_REVOKED_AT.toString()));
    }

    @Test
    @Transactional
    void getRefreshTokensByIdFiltering() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        Long id = refreshToken.getId();

        defaultRefreshTokenFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultRefreshTokenFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultRefreshTokenFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByTokenHashIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where tokenHash equals to
        defaultRefreshTokenFiltering("tokenHash.equals=" + DEFAULT_TOKEN_HASH, "tokenHash.equals=" + UPDATED_TOKEN_HASH);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByTokenHashIsInShouldWork() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where tokenHash in
        defaultRefreshTokenFiltering("tokenHash.in=" + DEFAULT_TOKEN_HASH + "," + UPDATED_TOKEN_HASH, "tokenHash.in=" + UPDATED_TOKEN_HASH);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByTokenHashIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where tokenHash is not null
        defaultRefreshTokenFiltering("tokenHash.specified=true", "tokenHash.specified=false");
    }

    @Test
    @Transactional
    void getAllRefreshTokensByTokenHashContainsSomething() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where tokenHash contains
        defaultRefreshTokenFiltering("tokenHash.contains=" + DEFAULT_TOKEN_HASH, "tokenHash.contains=" + UPDATED_TOKEN_HASH);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByTokenHashNotContainsSomething() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where tokenHash does not contain
        defaultRefreshTokenFiltering("tokenHash.doesNotContain=" + UPDATED_TOKEN_HASH, "tokenHash.doesNotContain=" + DEFAULT_TOKEN_HASH);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByExpiresAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where expiresAt equals to
        defaultRefreshTokenFiltering("expiresAt.equals=" + DEFAULT_EXPIRES_AT, "expiresAt.equals=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByExpiresAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where expiresAt in
        defaultRefreshTokenFiltering("expiresAt.in=" + DEFAULT_EXPIRES_AT + "," + UPDATED_EXPIRES_AT, "expiresAt.in=" + UPDATED_EXPIRES_AT);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByExpiresAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where expiresAt is not null
        defaultRefreshTokenFiltering("expiresAt.specified=true", "expiresAt.specified=false");
    }

    @Test
    @Transactional
    void getAllRefreshTokensByRevokedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where revokedAt equals to
        defaultRefreshTokenFiltering("revokedAt.equals=" + DEFAULT_REVOKED_AT, "revokedAt.equals=" + UPDATED_REVOKED_AT);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByRevokedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where revokedAt in
        defaultRefreshTokenFiltering("revokedAt.in=" + DEFAULT_REVOKED_AT + "," + UPDATED_REVOKED_AT, "revokedAt.in=" + UPDATED_REVOKED_AT);
    }

    @Test
    @Transactional
    void getAllRefreshTokensByRevokedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        // Get all the refreshTokenList where revokedAt is not null
        defaultRefreshTokenFiltering("revokedAt.specified=true", "revokedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllRefreshTokensByUserIsEqualToSomething() throws Exception {
        UserAccount user;
        if (TestUtil.findAll(em, UserAccount.class).isEmpty()) {
            refreshTokenRepository.saveAndFlush(refreshToken);
            user = UserAccountResourceIT.createEntity();
        } else {
            user = TestUtil.findAll(em, UserAccount.class).getFirst();
        }
        em.persist(user);
        em.flush();
        refreshToken.setUser(user);
        refreshTokenRepository.saveAndFlush(refreshToken);
        Long userId = user.getId();
        // Get all the refreshTokenList where user equals to userId
        defaultRefreshTokenShouldBeFound("userId.equals=" + userId);

        // Get all the refreshTokenList where user equals to (userId + 1)
        defaultRefreshTokenShouldNotBeFound("userId.equals=" + (userId + 1));
    }

    private void defaultRefreshTokenFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultRefreshTokenShouldBeFound(shouldBeFound);
        defaultRefreshTokenShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultRefreshTokenShouldBeFound(String filter) throws Exception {
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(refreshToken.getId().intValue())))
            .andExpect(jsonPath("$.[*].tokenHash").value(hasItem(DEFAULT_TOKEN_HASH)))
            .andExpect(jsonPath("$.[*].expiresAt").value(hasItem(DEFAULT_EXPIRES_AT.toString())))
            .andExpect(jsonPath("$.[*].revokedAt").value(hasItem(DEFAULT_REVOKED_AT.toString())));

        // Check, that the count call also returns 1
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultRefreshTokenShouldNotBeFound(String filter) throws Exception {
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restRefreshTokenMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingRefreshToken() throws Exception {
        // Get the refreshToken
        restRefreshTokenMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingRefreshToken() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the refreshToken
        RefreshToken updatedRefreshToken = refreshTokenRepository.findById(refreshToken.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedRefreshToken are not directly saved in db
        em.detach(updatedRefreshToken);
        updatedRefreshToken.tokenHash(UPDATED_TOKEN_HASH).expiresAt(UPDATED_EXPIRES_AT).revokedAt(UPDATED_REVOKED_AT);
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(updatedRefreshToken);

        restRefreshTokenMockMvc
            .perform(
                put(ENTITY_API_URL_ID, refreshTokenDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(refreshTokenDTO))
            )
            .andExpect(status().isOk());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedRefreshTokenToMatchAllProperties(updatedRefreshToken);
    }

    @Test
    @Transactional
    void putNonExistingRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(
                put(ENTITY_API_URL_ID, refreshTokenDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(refreshTokenDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(refreshTokenDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(refreshTokenDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateRefreshTokenWithPatch() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the refreshToken using partial update
        RefreshToken partialUpdatedRefreshToken = new RefreshToken();
        partialUpdatedRefreshToken.setId(refreshToken.getId());

        partialUpdatedRefreshToken.tokenHash(UPDATED_TOKEN_HASH).expiresAt(UPDATED_EXPIRES_AT).revokedAt(UPDATED_REVOKED_AT);

        restRefreshTokenMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedRefreshToken.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedRefreshToken))
            )
            .andExpect(status().isOk());

        // Validate the RefreshToken in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRefreshTokenUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedRefreshToken, refreshToken),
            getPersistedRefreshToken(refreshToken)
        );
    }

    @Test
    @Transactional
    void fullUpdateRefreshTokenWithPatch() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the refreshToken using partial update
        RefreshToken partialUpdatedRefreshToken = new RefreshToken();
        partialUpdatedRefreshToken.setId(refreshToken.getId());

        partialUpdatedRefreshToken.tokenHash(UPDATED_TOKEN_HASH).expiresAt(UPDATED_EXPIRES_AT).revokedAt(UPDATED_REVOKED_AT);

        restRefreshTokenMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedRefreshToken.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedRefreshToken))
            )
            .andExpect(status().isOk());

        // Validate the RefreshToken in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertRefreshTokenUpdatableFieldsEquals(partialUpdatedRefreshToken, getPersistedRefreshToken(partialUpdatedRefreshToken));
    }

    @Test
    @Transactional
    void patchNonExistingRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, refreshTokenDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(refreshTokenDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(refreshTokenDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamRefreshToken() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        refreshToken.setId(longCount.incrementAndGet());

        // Create the RefreshToken
        RefreshTokenDTO refreshTokenDTO = refreshTokenMapper.toDto(refreshToken);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restRefreshTokenMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(refreshTokenDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the RefreshToken in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteRefreshToken() throws Exception {
        // Initialize the database
        insertedRefreshToken = refreshTokenRepository.saveAndFlush(refreshToken);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the refreshToken
        restRefreshTokenMockMvc
            .perform(delete(ENTITY_API_URL_ID, refreshToken.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return refreshTokenRepository.count();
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

    protected RefreshToken getPersistedRefreshToken(RefreshToken refreshToken) {
        return refreshTokenRepository.findById(refreshToken.getId()).orElseThrow();
    }

    protected void assertPersistedRefreshTokenToMatchAllProperties(RefreshToken expectedRefreshToken) {
        assertRefreshTokenAllPropertiesEquals(expectedRefreshToken, getPersistedRefreshToken(expectedRefreshToken));
    }

    protected void assertPersistedRefreshTokenToMatchUpdatableProperties(RefreshToken expectedRefreshToken) {
        assertRefreshTokenAllUpdatablePropertiesEquals(expectedRefreshToken, getPersistedRefreshToken(expectedRefreshToken));
    }
}
