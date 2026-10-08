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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.service.EarningRuleQueryService;
import vn.edu.uit.loyalty.service.EarningRuleService;
import vn.edu.uit.loyalty.service.criteria.EarningRuleCriteria;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.EarningRule}.
 */
@RestController
@RequestMapping("/api/earning-rules")
public class EarningRuleResource {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleResource.class);

    private static final String ENTITY_NAME = "earningRule";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final EarningRuleService earningRuleService;

    private final EarningRuleRepository earningRuleRepository;

    private final EarningRuleQueryService earningRuleQueryService;

    public EarningRuleResource(
        EarningRuleService earningRuleService,
        EarningRuleRepository earningRuleRepository,
        EarningRuleQueryService earningRuleQueryService
    ) {
        this.earningRuleService = earningRuleService;
        this.earningRuleRepository = earningRuleRepository;
        this.earningRuleQueryService = earningRuleQueryService;
    }

    /**
     * {@code POST  /earning-rules} : Create a new earningRule.
     *
     * @param earningRuleDTO the earningRuleDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new earningRuleDTO, or with status {@code 400 (Bad Request)} if the earningRule already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<EarningRuleDTO> createEarningRule(@Valid @RequestBody EarningRuleDTO earningRuleDTO) throws URISyntaxException {
        LOG.debug("REST request to save EarningRule : {}", earningRuleDTO);
        if (earningRuleDTO.getId() != null) {
            throw new BadRequestAlertException("A new earningRule cannot already have an ID", ENTITY_NAME, "idexists");
        }
        earningRuleDTO = earningRuleService.save(earningRuleDTO);
        return ResponseEntity.created(new URI("/api/earning-rules/" + earningRuleDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, earningRuleDTO.getId().toString()))
            .body(earningRuleDTO);
    }

    /**
     * {@code PUT  /earning-rules/:id} : Updates an existing earningRule.
     *
     * @param id the id of the earningRuleDTO to save.
     * @param earningRuleDTO the earningRuleDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated earningRuleDTO,
     * or with status {@code 400 (Bad Request)} if the earningRuleDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the earningRuleDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<EarningRuleDTO> updateEarningRule(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody EarningRuleDTO earningRuleDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update EarningRule : {}, {}", id, earningRuleDTO);
        if (earningRuleDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, earningRuleDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!earningRuleRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        earningRuleDTO = earningRuleService.update(earningRuleDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, earningRuleDTO.getId().toString()))
            .body(earningRuleDTO);
    }

    /**
     * {@code PATCH  /earning-rules/:id} : Partial updates given fields of an existing earningRule, field will ignore if it is null
     *
     * @param id the id of the earningRuleDTO to save.
     * @param earningRuleDTO the earningRuleDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated earningRuleDTO,
     * or with status {@code 400 (Bad Request)} if the earningRuleDTO is not valid,
     * or with status {@code 404 (Not Found)} if the earningRuleDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the earningRuleDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<EarningRuleDTO> partialUpdateEarningRule(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody EarningRuleDTO earningRuleDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update EarningRule : {}, {}", id, earningRuleDTO);
        if (earningRuleDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, earningRuleDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!earningRuleRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<EarningRuleDTO> result = earningRuleService.partialUpdate(earningRuleDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, earningRuleDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /earning-rules} : get all the Earning Rules.
     *
     * @param pageable the pagination information.
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Earning Rules in body.
     */
    @GetMapping("")
    public ResponseEntity<List<EarningRuleDTO>> getAllEarningRules(
        EarningRuleCriteria criteria,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to get EarningRules by criteria: {}", criteria);

        Page<EarningRuleDTO> page = earningRuleQueryService.findByCriteria(criteria, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /earning-rules/count} : count all the earningRules.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countEarningRules(EarningRuleCriteria criteria) {
        LOG.debug("REST request to count EarningRules by criteria: {}", criteria);
        return ResponseEntity.ok().body(earningRuleQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /earning-rules/:id} : get the "id" earningRule.
     *
     * @param id the id of the earningRuleDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the earningRuleDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<EarningRuleDTO> getEarningRule(@PathVariable("id") Long id) {
        LOG.debug("REST request to get EarningRule : {}", id);
        Optional<EarningRuleDTO> earningRuleDTO = earningRuleService.findOne(id);
        return ResponseUtil.wrapOrNotFound(earningRuleDTO);
    }

    /**
     * {@code DELETE  /earning-rules/:id} : delete the "id" earningRule.
     *
     * @param id the id of the earningRuleDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEarningRule(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete EarningRule : {}", id);
        earningRuleService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
