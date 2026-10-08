package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.ResponseUtil;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.service.TierHistoryQueryService;
import vn.edu.uit.loyalty.service.TierHistoryService;
import vn.edu.uit.loyalty.service.criteria.TierHistoryCriteria;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.TierHistory}.
 */
@RestController
@RequestMapping("/api/tier-histories")
public class TierHistoryResource {

    private static final Logger LOG = LoggerFactory.getLogger(TierHistoryResource.class);

    private static final String ENTITY_NAME = "tierHistory";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final TierHistoryService tierHistoryService;

    private final TierHistoryRepository tierHistoryRepository;

    private final TierHistoryQueryService tierHistoryQueryService;

    public TierHistoryResource(
        TierHistoryService tierHistoryService,
        TierHistoryRepository tierHistoryRepository,
        TierHistoryQueryService tierHistoryQueryService
    ) {
        this.tierHistoryService = tierHistoryService;
        this.tierHistoryRepository = tierHistoryRepository;
        this.tierHistoryQueryService = tierHistoryQueryService;
    }

    /**
     * {@code POST  /tier-histories} : Create a new tierHistory.
     *
     * @param tierHistoryDTO the tierHistoryDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new tierHistoryDTO, or with status {@code 400 (Bad Request)} if the tierHistory already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<TierHistoryDTO> createTierHistory(@Valid @RequestBody TierHistoryDTO tierHistoryDTO) throws URISyntaxException {
        LOG.debug("REST request to save TierHistory : {}", tierHistoryDTO);
        if (tierHistoryDTO.getId() != null) {
            throw new BadRequestAlertException("A new tierHistory cannot already have an ID", ENTITY_NAME, "idexists");
        }
        tierHistoryDTO = tierHistoryService.save(tierHistoryDTO);
        return ResponseEntity.created(new URI("/api/tier-histories/" + tierHistoryDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, tierHistoryDTO.getId().toString()))
            .body(tierHistoryDTO);
    }

    /**
     * {@code PUT  /tier-histories/:id} : Updates an existing tierHistory.
     *
     * @param id the id of the tierHistoryDTO to save.
     * @param tierHistoryDTO the tierHistoryDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated tierHistoryDTO,
     * or with status {@code 400 (Bad Request)} if the tierHistoryDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the tierHistoryDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<TierHistoryDTO> updateTierHistory(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody TierHistoryDTO tierHistoryDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update TierHistory : {}, {}", id, tierHistoryDTO);
        if (tierHistoryDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, tierHistoryDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!tierHistoryRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        tierHistoryDTO = tierHistoryService.update(tierHistoryDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, tierHistoryDTO.getId().toString()))
            .body(tierHistoryDTO);
    }

    /**
     * {@code PATCH  /tier-histories/:id} : Partial updates given fields of an existing tierHistory, field will ignore if it is null
     *
     * @param id the id of the tierHistoryDTO to save.
     * @param tierHistoryDTO the tierHistoryDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated tierHistoryDTO,
     * or with status {@code 400 (Bad Request)} if the tierHistoryDTO is not valid,
     * or with status {@code 404 (Not Found)} if the tierHistoryDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the tierHistoryDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<TierHistoryDTO> partialUpdateTierHistory(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody TierHistoryDTO tierHistoryDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update TierHistory : {}, {}", id, tierHistoryDTO);
        if (tierHistoryDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, tierHistoryDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!tierHistoryRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<TierHistoryDTO> result = tierHistoryService.partialUpdate(tierHistoryDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, tierHistoryDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /tier-histories} : get all the Tier Histories.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Tier Histories in body.
     */
    @GetMapping("")
    public ResponseEntity<List<TierHistoryDTO>> getAllTierHistories(TierHistoryCriteria criteria) {
        LOG.debug("REST request to get TierHistories by criteria: {}", criteria);

        List<TierHistoryDTO> entityList = tierHistoryQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /tier-histories/count} : count all the tierHistories.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countTierHistories(TierHistoryCriteria criteria) {
        LOG.debug("REST request to count TierHistories by criteria: {}", criteria);
        return ResponseEntity.ok().body(tierHistoryQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /tier-histories/:id} : get the "id" tierHistory.
     *
     * @param id the id of the tierHistoryDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the tierHistoryDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<TierHistoryDTO> getTierHistory(@PathVariable("id") Long id) {
        LOG.debug("REST request to get TierHistory : {}", id);
        Optional<TierHistoryDTO> tierHistoryDTO = tierHistoryService.findOne(id);
        return ResponseUtil.wrapOrNotFound(tierHistoryDTO);
    }

    /**
     * {@code DELETE  /tier-histories/:id} : delete the "id" tierHistory.
     *
     * @param id the id of the tierHistoryDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTierHistory(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete TierHistory : {}", id);
        tierHistoryService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
