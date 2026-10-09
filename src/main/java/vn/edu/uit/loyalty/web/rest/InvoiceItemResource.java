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
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.service.InvoiceItemQueryService;
import vn.edu.uit.loyalty.service.InvoiceItemService;
import vn.edu.uit.loyalty.service.criteria.InvoiceItemCriteria;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.InvoiceItem}.
 */
@RestController
@RequestMapping("/api/invoice-items")
public class InvoiceItemResource {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceItemResource.class);

    private static final String ENTITY_NAME = "invoiceItem";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final InvoiceItemService invoiceItemService;

    private final InvoiceItemRepository invoiceItemRepository;

    private final InvoiceItemQueryService invoiceItemQueryService;

    public InvoiceItemResource(
        InvoiceItemService invoiceItemService,
        InvoiceItemRepository invoiceItemRepository,
        InvoiceItemQueryService invoiceItemQueryService
    ) {
        this.invoiceItemService = invoiceItemService;
        this.invoiceItemRepository = invoiceItemRepository;
        this.invoiceItemQueryService = invoiceItemQueryService;
    }

    /**
     * {@code POST  /invoice-items} : Create a new invoiceItem.
     *
     * @param invoiceItemDTO the invoiceItemDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new invoiceItemDTO, or with status {@code 400 (Bad Request)} if the invoiceItem already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<InvoiceItemDTO> createInvoiceItem(@Valid @RequestBody InvoiceItemDTO invoiceItemDTO) throws URISyntaxException {
        LOG.debug("REST request to save InvoiceItem : {}", invoiceItemDTO);
        if (invoiceItemDTO.getId() != null) {
            throw new BadRequestAlertException("A new invoiceItem cannot already have an ID", ENTITY_NAME, "idexists");
        }
        invoiceItemDTO = invoiceItemService.save(invoiceItemDTO);
        return ResponseEntity.created(new URI("/api/invoice-items/" + invoiceItemDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, invoiceItemDTO.getId().toString()))
            .body(invoiceItemDTO);
    }

    /**
     * {@code PUT  /invoice-items/:id} : Updates an existing invoiceItem.
     *
     * @param id the id of the invoiceItemDTO to save.
     * @param invoiceItemDTO the invoiceItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated invoiceItemDTO,
     * or with status {@code 400 (Bad Request)} if the invoiceItemDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the invoiceItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<InvoiceItemDTO> updateInvoiceItem(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody InvoiceItemDTO invoiceItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update InvoiceItem : {}, {}", id, invoiceItemDTO);
        if (invoiceItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, invoiceItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!invoiceItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        invoiceItemDTO = invoiceItemService.update(invoiceItemDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, invoiceItemDTO.getId().toString()))
            .body(invoiceItemDTO);
    }

    /**
     * {@code PATCH  /invoice-items/:id} : Partial updates given fields of an existing invoiceItem, field will ignore if it is null
     *
     * @param id the id of the invoiceItemDTO to save.
     * @param invoiceItemDTO the invoiceItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated invoiceItemDTO,
     * or with status {@code 400 (Bad Request)} if the invoiceItemDTO is not valid,
     * or with status {@code 404 (Not Found)} if the invoiceItemDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the invoiceItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<InvoiceItemDTO> partialUpdateInvoiceItem(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody InvoiceItemDTO invoiceItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update InvoiceItem : {}, {}", id, invoiceItemDTO);
        if (invoiceItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, invoiceItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!invoiceItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<InvoiceItemDTO> result = invoiceItemService.partialUpdate(invoiceItemDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, invoiceItemDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /invoice-items} : get all the Invoice Items.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Invoice Items in body.
     */
    @GetMapping("")
    public ResponseEntity<List<InvoiceItemDTO>> getAllInvoiceItems(InvoiceItemCriteria criteria) {
        LOG.debug("REST request to get InvoiceItems by criteria: {}", criteria);

        List<InvoiceItemDTO> entityList = invoiceItemQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /invoice-items/count} : count all the invoiceItems.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countInvoiceItems(InvoiceItemCriteria criteria) {
        LOG.debug("REST request to count InvoiceItems by criteria: {}", criteria);
        return ResponseEntity.ok().body(invoiceItemQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /invoice-items/:id} : get the "id" invoiceItem.
     *
     * @param id the id of the invoiceItemDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the invoiceItemDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<InvoiceItemDTO> getInvoiceItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to get InvoiceItem : {}", id);
        Optional<InvoiceItemDTO> invoiceItemDTO = invoiceItemService.findOne(id);
        return ResponseUtil.wrapOrNotFound(invoiceItemDTO);
    }

    /**
     * {@code DELETE  /invoice-items/:id} : delete the "id" invoiceItem.
     *
     * @param id the id of the invoiceItemDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInvoiceItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete InvoiceItem : {}", id);
        invoiceItemService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
