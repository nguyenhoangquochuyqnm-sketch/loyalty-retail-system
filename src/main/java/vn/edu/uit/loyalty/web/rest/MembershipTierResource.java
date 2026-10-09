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
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.service.MembershipTierQueryService;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.criteria.MembershipTierCriteria;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.MembershipTier}.
 */
@RestController
@RequestMapping("/api/membership-tiers")
public class MembershipTierResource {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipTierResource.class);

    private static final String ENTITY_NAME = "membershipTier";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final MembershipTierService membershipTierService;

    private final MembershipTierRepository membershipTierRepository;

    private final MembershipTierQueryService membershipTierQueryService;

    public MembershipTierResource(
        MembershipTierService membershipTierService,
        MembershipTierRepository membershipTierRepository,
        MembershipTierQueryService membershipTierQueryService
    ) {
        this.membershipTierService = membershipTierService;
        this.membershipTierRepository = membershipTierRepository;
        this.membershipTierQueryService = membershipTierQueryService;
    }

    /**
     * {@code POST  /membership-tiers} : Create a new membershipTier.
     *
     * @param membershipTierDTO the membershipTierDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new membershipTierDTO, or with status {@code 400 (Bad Request)} if the membershipTier already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<MembershipTierDTO> createMembershipTier(@Valid @RequestBody MembershipTierDTO membershipTierDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save MembershipTier : {}", membershipTierDTO);
        if (membershipTierDTO.getId() != null) {
            throw new BadRequestAlertException("A new membershipTier cannot already have an ID", ENTITY_NAME, "idexists");
        }
        membershipTierDTO = membershipTierService.save(membershipTierDTO);
        return ResponseEntity.created(new URI("/api/membership-tiers/" + membershipTierDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, membershipTierDTO.getId().toString()))
            .body(membershipTierDTO);
    }

    /**
     * {@code PUT  /membership-tiers/:id} : Updates an existing membershipTier.
     *
     * @param id the id of the membershipTierDTO to save.
     * @param membershipTierDTO the membershipTierDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated membershipTierDTO,
     * or with status {@code 400 (Bad Request)} if the membershipTierDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the membershipTierDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<MembershipTierDTO> updateMembershipTier(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody MembershipTierDTO membershipTierDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update MembershipTier : {}, {}", id, membershipTierDTO);
        if (membershipTierDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, membershipTierDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!membershipTierRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        membershipTierDTO = membershipTierService.update(membershipTierDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, membershipTierDTO.getId().toString()))
            .body(membershipTierDTO);
    }

    /**
     * {@code PATCH  /membership-tiers/:id} : Partial updates given fields of an existing membershipTier, field will ignore if it is null
     *
     * @param id the id of the membershipTierDTO to save.
     * @param membershipTierDTO the membershipTierDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated membershipTierDTO,
     * or with status {@code 400 (Bad Request)} if the membershipTierDTO is not valid,
     * or with status {@code 404 (Not Found)} if the membershipTierDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the membershipTierDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<MembershipTierDTO> partialUpdateMembershipTier(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody MembershipTierDTO membershipTierDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update MembershipTier : {}, {}", id, membershipTierDTO);
        if (membershipTierDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, membershipTierDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!membershipTierRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<MembershipTierDTO> result = membershipTierService.partialUpdate(membershipTierDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, membershipTierDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /membership-tiers} : get all the Membership Tiers.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Membership Tiers in body.
     */
    @GetMapping("")
    public ResponseEntity<List<MembershipTierDTO>> getAllMembershipTiers(MembershipTierCriteria criteria) {
        LOG.debug("REST request to get MembershipTiers by criteria: {}", criteria);

        List<MembershipTierDTO> entityList = membershipTierQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /membership-tiers/count} : count all the membershipTiers.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countMembershipTiers(MembershipTierCriteria criteria) {
        LOG.debug("REST request to count MembershipTiers by criteria: {}", criteria);
        return ResponseEntity.ok().body(membershipTierQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /membership-tiers/:id} : get the "id" membershipTier.
     *
     * @param id the id of the membershipTierDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the membershipTierDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<MembershipTierDTO> getMembershipTier(@PathVariable("id") Long id) {
        LOG.debug("REST request to get MembershipTier : {}", id);
        Optional<MembershipTierDTO> membershipTierDTO = membershipTierService.findOne(id);
        return ResponseUtil.wrapOrNotFound(membershipTierDTO);
    }

    /**
     * {@code DELETE  /membership-tiers/:id} : delete the "id" membershipTier.
     *
     * @param id the id of the membershipTierDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMembershipTier(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete MembershipTier : {}", id);
        membershipTierService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
