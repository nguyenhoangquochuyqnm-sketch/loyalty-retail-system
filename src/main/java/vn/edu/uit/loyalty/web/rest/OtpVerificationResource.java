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
import vn.edu.uit.loyalty.repository.OtpVerificationRepository;
import vn.edu.uit.loyalty.service.OtpVerificationQueryService;
import vn.edu.uit.loyalty.service.OtpVerificationService;
import vn.edu.uit.loyalty.service.criteria.OtpVerificationCriteria;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;
import vn.edu.uit.loyalty.web.rest.errors.BadRequestAlertException;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.OtpVerification}.
 */
@RestController
@RequestMapping("/api/otp-verifications")
public class OtpVerificationResource {

    private static final Logger LOG = LoggerFactory.getLogger(OtpVerificationResource.class);

    private static final String ENTITY_NAME = "otpVerification";

    @Value("${jhipster.clientApp.name:loyaltySystem}")
    private String applicationName;

    private final OtpVerificationService otpVerificationService;

    private final OtpVerificationRepository otpVerificationRepository;

    private final OtpVerificationQueryService otpVerificationQueryService;

    public OtpVerificationResource(
        OtpVerificationService otpVerificationService,
        OtpVerificationRepository otpVerificationRepository,
        OtpVerificationQueryService otpVerificationQueryService
    ) {
        this.otpVerificationService = otpVerificationService;
        this.otpVerificationRepository = otpVerificationRepository;
        this.otpVerificationQueryService = otpVerificationQueryService;
    }

    /**
     * {@code POST  /otp-verifications} : Create a new otpVerification.
     *
     * @param otpVerificationDTO the otpVerificationDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new otpVerificationDTO, or with status {@code 400 (Bad Request)} if the otpVerification already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<OtpVerificationDTO> createOtpVerification(@Valid @RequestBody OtpVerificationDTO otpVerificationDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save OtpVerification : {}", otpVerificationDTO);
        if (otpVerificationDTO.getId() != null) {
            throw new BadRequestAlertException("A new otpVerification cannot already have an ID", ENTITY_NAME, "idexists");
        }
        otpVerificationDTO = otpVerificationService.save(otpVerificationDTO);
        return ResponseEntity.created(new URI("/api/otp-verifications/" + otpVerificationDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, otpVerificationDTO.getId().toString()))
            .body(otpVerificationDTO);
    }

    /**
     * {@code PUT  /otp-verifications/:id} : Updates an existing otpVerification.
     *
     * @param id the id of the otpVerificationDTO to save.
     * @param otpVerificationDTO the otpVerificationDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated otpVerificationDTO,
     * or with status {@code 400 (Bad Request)} if the otpVerificationDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the otpVerificationDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<OtpVerificationDTO> updateOtpVerification(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody OtpVerificationDTO otpVerificationDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update OtpVerification : {}, {}", id, otpVerificationDTO);
        if (otpVerificationDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, otpVerificationDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!otpVerificationRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        otpVerificationDTO = otpVerificationService.update(otpVerificationDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, otpVerificationDTO.getId().toString()))
            .body(otpVerificationDTO);
    }

    /**
     * {@code PATCH  /otp-verifications/:id} : Partial updates given fields of an existing otpVerification, field will ignore if it is null
     *
     * @param id the id of the otpVerificationDTO to save.
     * @param otpVerificationDTO the otpVerificationDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated otpVerificationDTO,
     * or with status {@code 400 (Bad Request)} if the otpVerificationDTO is not valid,
     * or with status {@code 404 (Not Found)} if the otpVerificationDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the otpVerificationDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<OtpVerificationDTO> partialUpdateOtpVerification(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody OtpVerificationDTO otpVerificationDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update OtpVerification : {}, {}", id, otpVerificationDTO);
        if (otpVerificationDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, otpVerificationDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!otpVerificationRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<OtpVerificationDTO> result = otpVerificationService.partialUpdate(otpVerificationDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, otpVerificationDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /otp-verifications} : get all the Otp Verifications.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Otp Verifications in body.
     */
    @GetMapping("")
    public ResponseEntity<List<OtpVerificationDTO>> getAllOtpVerifications(OtpVerificationCriteria criteria) {
        LOG.debug("REST request to get OtpVerifications by criteria: {}", criteria);

        List<OtpVerificationDTO> entityList = otpVerificationQueryService.findByCriteria(criteria);
        return ResponseEntity.ok().body(entityList);
    }

    /**
     * {@code GET  /otp-verifications/count} : count all the otpVerifications.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countOtpVerifications(OtpVerificationCriteria criteria) {
        LOG.debug("REST request to count OtpVerifications by criteria: {}", criteria);
        return ResponseEntity.ok().body(otpVerificationQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /otp-verifications/:id} : get the "id" otpVerification.
     *
     * @param id the id of the otpVerificationDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the otpVerificationDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<OtpVerificationDTO> getOtpVerification(@PathVariable("id") Long id) {
        LOG.debug("REST request to get OtpVerification : {}", id);
        Optional<OtpVerificationDTO> otpVerificationDTO = otpVerificationService.findOne(id);
        return ResponseUtil.wrapOrNotFound(otpVerificationDTO);
    }

    /**
     * {@code DELETE  /otp-verifications/:id} : delete the "id" otpVerification.
     *
     * @param id the id of the otpVerificationDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOtpVerification(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete OtpVerification : {}", id);
        otpVerificationService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
