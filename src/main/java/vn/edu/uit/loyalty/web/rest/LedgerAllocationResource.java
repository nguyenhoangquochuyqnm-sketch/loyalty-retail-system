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
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.service.LedgerAllocationQueryService;
import vn.edu.uit.loyalty.service.LedgerAllocationService;
import vn.edu.uit.loyalty.service.criteria.LedgerAllocationCriteria;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.LedgerAllocation}.
 */
@RestController
@RequestMapping("/api/ledger-allocations")
public class LedgerAllocationResource {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerAllocationResource.class);

    private static final String ENTITY_NAME = "ledgerAllocation";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final LedgerAllocationService ledgerAllocationService;

    private final LedgerAllocationRepository ledgerAllocationRepository;

    private final LedgerAllocationQueryService ledgerAllocationQueryService;

    public LedgerAllocationResource(
        LedgerAllocationService ledgerAllocationService,
        LedgerAllocationRepository ledgerAllocationRepository,
        LedgerAllocationQueryService ledgerAllocationQueryService
    ) {
        this.ledgerAllocationService = ledgerAllocationService;
        this.ledgerAllocationRepository = ledgerAllocationRepository;
        this.ledgerAllocationQueryService = ledgerAllocationQueryService;
    }

    /**
     * {@code POST  /ledger-allocations} : Create a new ledgerAllocation.
     *
     * @param ledgerAllocationDTO the ledgerAllocationDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new ledgerAllocationDTO, or with status {@code 400 (Bad Request)} if the ledgerAllocation already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<LedgerAllocationDTO> createLedgerAllocation(@Valid @RequestBody LedgerAllocationDTO ledgerAllocationDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save LedgerAllocation : {}", ledgerAllocationDTO);
        if (ledgerAllocationDTO.getId() != null) {
            throw new BadRequestAlertException("A new ledgerAllocation cannot already have an ID", ENTITY_NAME, "idexists");
        }
        ledgerAllocationDTO = ledgerAllocationService.save(ledgerAllocationDTO);
        return ResponseEntity.created(new URI("/api/ledger-allocations/" + ledgerAllocationDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, ledgerAllocationDTO.getId().toString()))
            .body(ledgerAllocationDTO);
    }

    /**
     * {@code PUT  /ledger-allocations/:id} : Updates an existing ledgerAllocation.
     *
     * @param id the id of the ledgerAllocationDTO to save.
     * @param ledgerAllocationDTO the ledgerAllocationDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated ledgerAllocationDTO,
     * or with status {@code 400 (Bad Request)} if the ledgerAllocationDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the ledgerAllocationDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<LedgerAllocationDTO> updateLedgerAllocation(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody LedgerAllocationDTO ledgerAllocationDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update LedgerAllocation : {}, {}", id, ledgerAllocationDTO);
        if (ledgerAllocationDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, ledgerAllocationDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!ledgerAllocationRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        ledgerAllocationDTO = ledgerAllocationService.update(ledgerAllocationDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, ledgerAllocationDTO.getId().toString()))
            .body(ledgerAllocationDTO);
    }

    /**
     * {@code PATCH  /ledger-allocations/:id} : Partial updates given fields of an existing ledgerAllocation, field will ignore if it is null
     *
     * @param id the id of the ledgerAllocationDTO to save.
     * @param ledgerAllocationDTO the ledgerAllocationDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated ledgerAllocationDTO,
     * or with status {@code 400 (Bad Request)} if the ledgerAllocationDTO is not valid,
     * or with status {@code 404 (Not Found)} if the ledgerAllocationDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the ledgerAllocationDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<LedgerAllocationDTO> partialUpdateLedgerAllocation(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody LedgerAllocationDTO ledgerAllocationDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update LedgerAllocation : {}, {}", id, ledgerAllocationDTO);
        if (ledgerAllocationDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, ledgerAllocationDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!ledgerAllocationRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<LedgerAllocationDTO> result = ledgerAllocationService.partialUpdate(ledgerAllocationDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, ledgerAllocationDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /ledger-allocations} : get all the Ledger Allocations.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Ledger Allocations in body.
     */
    @GetMapping("")
    public ResponseEntity<List<LedgerAllocationDTO>> getAllLedgerAllocations(LedgerAllocationCriteria criteria) {
        LOG.debug("REST request to get LedgerAllocations by criteria: {}", criteria);

        List<LedgerAllocationDTO> entityList = ledgerAllocationQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /ledger-allocations/count} : count all the ledgerAllocations.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countLedgerAllocations(LedgerAllocationCriteria criteria) {
        LOG.debug("REST request to count LedgerAllocations by criteria: {}", criteria);
        return ResponseEntity.ok().body(ledgerAllocationQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /ledger-allocations/:id} : get the "id" ledgerAllocation.
     *
     * @param id the id of the ledgerAllocationDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the ledgerAllocationDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<LedgerAllocationDTO> getLedgerAllocation(@PathVariable("id") Long id) {
        LOG.debug("REST request to get LedgerAllocation : {}", id);
        Optional<LedgerAllocationDTO> ledgerAllocationDTO = ledgerAllocationService.findOne(id);
        return ResponseUtil.wrapOrNotFound(ledgerAllocationDTO);
    }

    /**
     * {@code DELETE  /ledger-allocations/:id} : delete the "id" ledgerAllocation.
     *
     * @param id the id of the ledgerAllocationDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLedgerAllocation(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete LedgerAllocation : {}", id);
        ledgerAllocationService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
