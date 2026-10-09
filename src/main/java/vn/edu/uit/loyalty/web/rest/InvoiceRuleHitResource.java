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
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.InvoiceRuleHitQueryService;
import vn.edu.uit.loyalty.service.InvoiceRuleHitService;
import vn.edu.uit.loyalty.service.criteria.InvoiceRuleHitCriteria;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit}.
 */
@RestController
@RequestMapping("/api/invoice-rule-hits")
public class InvoiceRuleHitResource {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceRuleHitResource.class);

    private static final String ENTITY_NAME = "invoiceRuleHit";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final InvoiceRuleHitService invoiceRuleHitService;

    private final InvoiceRuleHitRepository invoiceRuleHitRepository;

    private final InvoiceRuleHitQueryService invoiceRuleHitQueryService;

    public InvoiceRuleHitResource(
        InvoiceRuleHitService invoiceRuleHitService,
        InvoiceRuleHitRepository invoiceRuleHitRepository,
        InvoiceRuleHitQueryService invoiceRuleHitQueryService
    ) {
        this.invoiceRuleHitService = invoiceRuleHitService;
        this.invoiceRuleHitRepository = invoiceRuleHitRepository;
        this.invoiceRuleHitQueryService = invoiceRuleHitQueryService;
    }

    /**
     * {@code POST  /invoice-rule-hits} : Create a new invoiceRuleHit.
     *
     * @param invoiceRuleHitDTO the invoiceRuleHitDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new invoiceRuleHitDTO, or with status {@code 400 (Bad Request)} if the invoiceRuleHit already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<InvoiceRuleHitDTO> createInvoiceRuleHit(@Valid @RequestBody InvoiceRuleHitDTO invoiceRuleHitDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save InvoiceRuleHit : {}", invoiceRuleHitDTO);
        if (invoiceRuleHitDTO.getId() != null) {
            throw new BadRequestAlertException("A new invoiceRuleHit cannot already have an ID", ENTITY_NAME, "idexists");
        }
        invoiceRuleHitDTO = invoiceRuleHitService.save(invoiceRuleHitDTO);
        return ResponseEntity.created(new URI("/api/invoice-rule-hits/" + invoiceRuleHitDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, invoiceRuleHitDTO.getId().toString()))
            .body(invoiceRuleHitDTO);
    }

    /**
     * {@code PUT  /invoice-rule-hits/:id} : Updates an existing invoiceRuleHit.
     *
     * @param id the id of the invoiceRuleHitDTO to save.
     * @param invoiceRuleHitDTO the invoiceRuleHitDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated invoiceRuleHitDTO,
     * or with status {@code 400 (Bad Request)} if the invoiceRuleHitDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the invoiceRuleHitDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<InvoiceRuleHitDTO> updateInvoiceRuleHit(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody InvoiceRuleHitDTO invoiceRuleHitDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update InvoiceRuleHit : {}, {}", id, invoiceRuleHitDTO);
        if (invoiceRuleHitDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, invoiceRuleHitDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!invoiceRuleHitRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        invoiceRuleHitDTO = invoiceRuleHitService.update(invoiceRuleHitDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, invoiceRuleHitDTO.getId().toString()))
            .body(invoiceRuleHitDTO);
    }

    /**
     * {@code PATCH  /invoice-rule-hits/:id} : Partial updates given fields of an existing invoiceRuleHit, field will ignore if it is null
     *
     * @param id the id of the invoiceRuleHitDTO to save.
     * @param invoiceRuleHitDTO the invoiceRuleHitDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated invoiceRuleHitDTO,
     * or with status {@code 400 (Bad Request)} if the invoiceRuleHitDTO is not valid,
     * or with status {@code 404 (Not Found)} if the invoiceRuleHitDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the invoiceRuleHitDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<InvoiceRuleHitDTO> partialUpdateInvoiceRuleHit(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody InvoiceRuleHitDTO invoiceRuleHitDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update InvoiceRuleHit : {}, {}", id, invoiceRuleHitDTO);
        if (invoiceRuleHitDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, invoiceRuleHitDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!invoiceRuleHitRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<InvoiceRuleHitDTO> result = invoiceRuleHitService.partialUpdate(invoiceRuleHitDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, invoiceRuleHitDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /invoice-rule-hits} : get all the Invoice Rule Hits.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Invoice Rule Hits in body.
     */
    @GetMapping("")
    public ResponseEntity<List<InvoiceRuleHitDTO>> getAllInvoiceRuleHits(InvoiceRuleHitCriteria criteria) {
        LOG.debug("REST request to get InvoiceRuleHits by criteria: {}", criteria);

        List<InvoiceRuleHitDTO> entityList = invoiceRuleHitQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /invoice-rule-hits/count} : count all the invoiceRuleHits.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countInvoiceRuleHits(InvoiceRuleHitCriteria criteria) {
        LOG.debug("REST request to count InvoiceRuleHits by criteria: {}", criteria);
        return ResponseEntity.ok().body(invoiceRuleHitQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /invoice-rule-hits/:id} : get the "id" invoiceRuleHit.
     *
     * @param id the id of the invoiceRuleHitDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the invoiceRuleHitDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<InvoiceRuleHitDTO> getInvoiceRuleHit(@PathVariable("id") Long id) {
        LOG.debug("REST request to get InvoiceRuleHit : {}", id);
        Optional<InvoiceRuleHitDTO> invoiceRuleHitDTO = invoiceRuleHitService.findOne(id);
        return ResponseUtil.wrapOrNotFound(invoiceRuleHitDTO);
    }

    /**
     * {@code DELETE  /invoice-rule-hits/:id} : delete the "id" invoiceRuleHit.
     *
     * @param id the id of the invoiceRuleHitDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInvoiceRuleHit(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete InvoiceRuleHit : {}", id);
        invoiceRuleHitService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
