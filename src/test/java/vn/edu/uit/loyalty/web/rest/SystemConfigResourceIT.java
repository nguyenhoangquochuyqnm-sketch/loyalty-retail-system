package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.SystemConfigAsserts.*;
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
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.service.SystemConfigService;
import vn.edu.uit.loyalty.service.dto.SystemConfigDTO;
import vn.edu.uit.loyalty.service.mapper.SystemConfigMapper;

/**
 * Integration tests for the {@link SystemConfigResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class SystemConfigResourceIT {

    private static final String DEFAULT_CONFIG_KEY = "AAAAAAAAAA";
    private static final String UPDATED_CONFIG_KEY = "BBBBBBBBBB";

    private static final String DEFAULT_CONFIG_VALUE = "AAAAAAAAAA";
    private static final String UPDATED_CONFIG_VALUE = "BBBBBBBBBB";

    private static final Instant DEFAULT_UPDATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_UPDATED_AT = Instant.ofEpochMilli(1703571934839L);

    private static final String ENTITY_API_URL = "/api/system-configs";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Mock
    private SystemConfigRepository systemConfigRepositoryMock;

    @Autowired
    private SystemConfigMapper systemConfigMapper;

    @Mock
    private SystemConfigService systemConfigServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restSystemConfigMockMvc;

    private SystemConfig systemConfig;

    private SystemConfig insertedSystemConfig;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static SystemConfig createEntity() {
        return new SystemConfig().configKey(DEFAULT_CONFIG_KEY).configValue(DEFAULT_CONFIG_VALUE).updatedAt(DEFAULT_UPDATED_AT);
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static SystemConfig createUpdatedEntity() {
        return new SystemConfig().configKey(UPDATED_CONFIG_KEY).configValue(UPDATED_CONFIG_VALUE).updatedAt(UPDATED_UPDATED_AT);
    }

    @BeforeEach
    void initTest() {
        systemConfig = createEntity();
    }

    @AfterEach
    void cleanup() {
        if (insertedSystemConfig != null) {
            systemConfigRepository.delete(insertedSystemConfig);
            insertedSystemConfig = null;
        }
    }

    @Test
    @Transactional
    void createSystemConfig() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);
        var returnedSystemConfigDTO = om.readValue(
            restSystemConfigMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            SystemConfigDTO.class
        );

        // Validate the SystemConfig in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedSystemConfig = systemConfigMapper.toEntity(returnedSystemConfigDTO);
        assertSystemConfigUpdatableFieldsEquals(returnedSystemConfig, getPersistedSystemConfig(returnedSystemConfig));

        insertedSystemConfig = returnedSystemConfig;
    }

    @Test
    @Transactional
    void createSystemConfigWithExistingId() throws Exception {
        // Create the SystemConfig with an existing ID
        systemConfig.setId(1L);
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restSystemConfigMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isBadRequest());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkConfigKeyIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        systemConfig.setConfigKey(null);

        // Create the SystemConfig, which fails.
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        restSystemConfigMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkConfigValueIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        systemConfig.setConfigValue(null);

        // Create the SystemConfig, which fails.
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        restSystemConfigMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkUpdatedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        systemConfig.setUpdatedAt(null);

        // Create the SystemConfig, which fails.
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        restSystemConfigMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllSystemConfigs() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(systemConfig.getId().intValue())))
            .andExpect(jsonPath("$.[*].configKey").value(hasItem(DEFAULT_CONFIG_KEY)))
            .andExpect(jsonPath("$.[*].configValue").value(hasItem(DEFAULT_CONFIG_VALUE)))
            .andExpect(jsonPath("$.[*].updatedAt").value(hasItem(DEFAULT_UPDATED_AT.toString())));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllSystemConfigsWithEagerRelationshipsIsEnabled() throws Exception {
        when(systemConfigServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restSystemConfigMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(systemConfigServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllSystemConfigsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(systemConfigServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restSystemConfigMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(systemConfigRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getSystemConfig() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get the systemConfig
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL_ID, systemConfig.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(systemConfig.getId().intValue()))
            .andExpect(jsonPath("$.configKey").value(DEFAULT_CONFIG_KEY))
            .andExpect(jsonPath("$.configValue").value(DEFAULT_CONFIG_VALUE))
            .andExpect(jsonPath("$.updatedAt").value(DEFAULT_UPDATED_AT.toString()));
    }

    @Test
    @Transactional
    void getSystemConfigsByIdFiltering() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        Long id = systemConfig.getId();

        defaultSystemConfigFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultSystemConfigFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultSystemConfigFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigKeyIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configKey equals to
        defaultSystemConfigFiltering("configKey.equals=" + DEFAULT_CONFIG_KEY, "configKey.equals=" + UPDATED_CONFIG_KEY);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigKeyIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configKey in
        defaultSystemConfigFiltering("configKey.in=" + DEFAULT_CONFIG_KEY + "," + UPDATED_CONFIG_KEY, "configKey.in=" + UPDATED_CONFIG_KEY);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigKeyIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configKey is not null
        defaultSystemConfigFiltering("configKey.specified=true", "configKey.specified=false");
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigKeyContainsSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configKey contains
        defaultSystemConfigFiltering("configKey.contains=" + DEFAULT_CONFIG_KEY, "configKey.contains=" + UPDATED_CONFIG_KEY);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigKeyNotContainsSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configKey does not contain
        defaultSystemConfigFiltering("configKey.doesNotContain=" + UPDATED_CONFIG_KEY, "configKey.doesNotContain=" + DEFAULT_CONFIG_KEY);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigValueIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configValue equals to
        defaultSystemConfigFiltering("configValue.equals=" + DEFAULT_CONFIG_VALUE, "configValue.equals=" + UPDATED_CONFIG_VALUE);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigValueIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configValue in
        defaultSystemConfigFiltering(
            "configValue.in=" + DEFAULT_CONFIG_VALUE + "," + UPDATED_CONFIG_VALUE,
            "configValue.in=" + UPDATED_CONFIG_VALUE
        );
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigValueIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configValue is not null
        defaultSystemConfigFiltering("configValue.specified=true", "configValue.specified=false");
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigValueContainsSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configValue contains
        defaultSystemConfigFiltering("configValue.contains=" + DEFAULT_CONFIG_VALUE, "configValue.contains=" + UPDATED_CONFIG_VALUE);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByConfigValueNotContainsSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where configValue does not contain
        defaultSystemConfigFiltering(
            "configValue.doesNotContain=" + UPDATED_CONFIG_VALUE,
            "configValue.doesNotContain=" + DEFAULT_CONFIG_VALUE
        );
    }

    @Test
    @Transactional
    void getAllSystemConfigsByUpdatedAtIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where updatedAt equals to
        defaultSystemConfigFiltering("updatedAt.equals=" + DEFAULT_UPDATED_AT, "updatedAt.equals=" + UPDATED_UPDATED_AT);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByUpdatedAtIsInShouldWork() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where updatedAt in
        defaultSystemConfigFiltering("updatedAt.in=" + DEFAULT_UPDATED_AT + "," + UPDATED_UPDATED_AT, "updatedAt.in=" + UPDATED_UPDATED_AT);
    }

    @Test
    @Transactional
    void getAllSystemConfigsByUpdatedAtIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        // Get all the systemConfigList where updatedAt is not null
        defaultSystemConfigFiltering("updatedAt.specified=true", "updatedAt.specified=false");
    }

    @Test
    @Transactional
    void getAllSystemConfigsByUpdatedByIsEqualToSomething() throws Exception {
        UserAccount updatedBy;
        if (TestUtil.findAll(em, UserAccount.class).isEmpty()) {
            systemConfigRepository.saveAndFlush(systemConfig);
            updatedBy = UserAccountResourceIT.createEntity();
        } else {
            updatedBy = TestUtil.findAll(em, UserAccount.class).getFirst();
        }
        em.persist(updatedBy);
        em.flush();
        systemConfig.setUpdatedBy(updatedBy);
        systemConfigRepository.saveAndFlush(systemConfig);
        Long updatedById = updatedBy.getId();
        // Get all the systemConfigList where updatedBy equals to updatedById
        defaultSystemConfigShouldBeFound("updatedById.equals=" + updatedById);

        // Get all the systemConfigList where updatedBy equals to (updatedById + 1)
        defaultSystemConfigShouldNotBeFound("updatedById.equals=" + (updatedById + 1));
    }

    private void defaultSystemConfigFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultSystemConfigShouldBeFound(shouldBeFound);
        defaultSystemConfigShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultSystemConfigShouldBeFound(String filter) throws Exception {
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(systemConfig.getId().intValue())))
            .andExpect(jsonPath("$.[*].configKey").value(hasItem(DEFAULT_CONFIG_KEY)))
            .andExpect(jsonPath("$.[*].configValue").value(hasItem(DEFAULT_CONFIG_VALUE)))
            .andExpect(jsonPath("$.[*].updatedAt").value(hasItem(DEFAULT_UPDATED_AT.toString())));

        // Check, that the count call also returns 1
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultSystemConfigShouldNotBeFound(String filter) throws Exception {
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restSystemConfigMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingSystemConfig() throws Exception {
        // Get the systemConfig
        restSystemConfigMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingSystemConfig() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the systemConfig
        SystemConfig updatedSystemConfig = systemConfigRepository.findById(systemConfig.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedSystemConfig are not directly saved in db
        em.detach(updatedSystemConfig);
        updatedSystemConfig.configKey(UPDATED_CONFIG_KEY).configValue(UPDATED_CONFIG_VALUE).updatedAt(UPDATED_UPDATED_AT);
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(updatedSystemConfig);

        restSystemConfigMockMvc
            .perform(
                put(ENTITY_API_URL_ID, systemConfigDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(systemConfigDTO))
            )
            .andExpect(status().isOk());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedSystemConfigToMatchAllProperties(updatedSystemConfig);
    }

    @Test
    @Transactional
    void putNonExistingSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(
                put(ENTITY_API_URL_ID, systemConfigDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(systemConfigDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(systemConfigDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateSystemConfigWithPatch() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the systemConfig using partial update
        SystemConfig partialUpdatedSystemConfig = new SystemConfig();
        partialUpdatedSystemConfig.setId(systemConfig.getId());

        partialUpdatedSystemConfig.configValue(UPDATED_CONFIG_VALUE);

        restSystemConfigMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSystemConfig.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSystemConfig))
            )
            .andExpect(status().isOk());

        // Validate the SystemConfig in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSystemConfigUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedSystemConfig, systemConfig),
            getPersistedSystemConfig(systemConfig)
        );
    }

    @Test
    @Transactional
    void fullUpdateSystemConfigWithPatch() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the systemConfig using partial update
        SystemConfig partialUpdatedSystemConfig = new SystemConfig();
        partialUpdatedSystemConfig.setId(systemConfig.getId());

        partialUpdatedSystemConfig.configKey(UPDATED_CONFIG_KEY).configValue(UPDATED_CONFIG_VALUE).updatedAt(UPDATED_UPDATED_AT);

        restSystemConfigMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSystemConfig.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSystemConfig))
            )
            .andExpect(status().isOk());

        // Validate the SystemConfig in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSystemConfigUpdatableFieldsEquals(partialUpdatedSystemConfig, getPersistedSystemConfig(partialUpdatedSystemConfig));
    }

    @Test
    @Transactional
    void patchNonExistingSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, systemConfigDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(systemConfigDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(systemConfigDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamSystemConfig() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        systemConfig.setId(longCount.incrementAndGet());

        // Create the SystemConfig
        SystemConfigDTO systemConfigDTO = systemConfigMapper.toDto(systemConfig);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSystemConfigMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(systemConfigDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the SystemConfig in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteSystemConfig() throws Exception {
        // Initialize the database
        insertedSystemConfig = systemConfigRepository.saveAndFlush(systemConfig);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the systemConfig
        restSystemConfigMockMvc
            .perform(delete(ENTITY_API_URL_ID, systemConfig.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return systemConfigRepository.count();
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

    protected SystemConfig getPersistedSystemConfig(SystemConfig systemConfig) {
        return systemConfigRepository.findById(systemConfig.getId()).orElseThrow();
    }

    protected void assertPersistedSystemConfigToMatchAllProperties(SystemConfig expectedSystemConfig) {
        assertSystemConfigAllPropertiesEquals(expectedSystemConfig, getPersistedSystemConfig(expectedSystemConfig));
    }

    protected void assertPersistedSystemConfigToMatchUpdatableProperties(SystemConfig expectedSystemConfig) {
        assertSystemConfigAllUpdatablePropertiesEquals(expectedSystemConfig, getPersistedSystemConfig(expectedSystemConfig));
    }
}
