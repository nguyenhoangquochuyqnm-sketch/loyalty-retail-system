package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.dto.request.CreateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class MembershipTierControllerTest {

    @Mock
    private MembershipTierService membershipTierService;

    @InjectMocks
    private MembershipTierController membershipTierController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(membershipTierController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void getAllMembershipTiers_v1_success_returns200WithData() throws Exception {
        MembershipTierResponseDTO silver = new MembershipTierResponseDTO(
            1L,
            "Silver",
            1,
            BigDecimal.ZERO,
            BigDecimal.valueOf(1.0),
            12,
            "Basic rewards access",
            true,
            1250L,
            2L
        );
        MembershipTierResponseDTO gold = new MembershipTierResponseDTO(
            2L,
            "Gold",
            2,
            BigDecimal.valueOf(5000000),
            BigDecimal.valueOf(1.5),
            12,
            "Free shipping, priority support, 1.5x points",
            true,
            340L,
            4L
        );

        when(membershipTierService.getAllMembershipTiers()).thenReturn(DataResponseDTO.of(List.of(silver, gold)));

        mockMvc
            .perform(get("/api/v1/membership-tiers").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].id").value(1))
            .andExpect(jsonPath("$.data[0].name").value("Silver"))
            .andExpect(jsonPath("$.data[0].rankOrder").value(1))
            .andExpect(jsonPath("$.data[0].threshold").value(0))
            .andExpect(jsonPath("$.data[0].pointMultiplier").value(1.0))
            .andExpect(jsonPath("$.data[0].evaluationMonths").value(12))
            .andExpect(jsonPath("$.data[0].benefits").value("Basic rewards access"))
            .andExpect(jsonPath("$.data[0].isActive").value(true))
            .andExpect(jsonPath("$.data[0].memberCount").value(1250))
            .andExpect(jsonPath("$.data[0].version").value(2))
            .andExpect(jsonPath("$.data[1].id").value(2))
            .andExpect(jsonPath("$.data[1].name").value("Gold"))
            .andExpect(jsonPath("$.data[1].rankOrder").value(2))
            .andExpect(jsonPath("$.data[1].threshold").value(5000000))
            .andExpect(jsonPath("$.data[1].pointMultiplier").value(1.5))
            .andExpect(jsonPath("$.data[1].evaluationMonths").value(12))
            .andExpect(jsonPath("$.data[1].benefits").value("Free shipping, priority support, 1.5x points"))
            .andExpect(jsonPath("$.data[1].isActive").value(true))
            .andExpect(jsonPath("$.data[1].memberCount").value(340))
            .andExpect(jsonPath("$.data[1].version").value(4));

        verify(membershipTierService).getAllMembershipTiers();
    }

    @Test
    void getAllMembershipTiers_legacyPath_success_returns200() throws Exception {
        when(membershipTierService.getAllMembershipTiers()).thenReturn(DataResponseDTO.of(List.of()));

        mockMvc
            .perform(get("/api/membership-tiers").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data").isEmpty());

        verify(membershipTierService).getAllMembershipTiers();
    }

    @Test
    void createMembershipTier_v1_success_returns201Created() throws Exception {
        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Platinum",
            BigDecimal.valueOf(25000000),
            BigDecimal.valueOf(1.8),
            12,
            "Platinum benefits",
            null
        );

        MembershipTierResponseDTO response = new MembershipTierResponseDTO(
            10L,
            "Platinum",
            3,
            BigDecimal.valueOf(25000000),
            BigDecimal.valueOf(1.8),
            12,
            "Platinum benefits",
            true,
            0L,
            0L
        );

        when(membershipTierService.createMembershipTier(any(CreateMembershipTierRequestDTO.class))).thenReturn(response);

        mockMvc
            .perform(
                post("/api/v1/membership-tiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.name").value("Platinum"))
            .andExpect(jsonPath("$.rankOrder").value(3))
            .andExpect(jsonPath("$.threshold").value(25000000))
            .andExpect(jsonPath("$.pointMultiplier").value(1.8))
            .andExpect(jsonPath("$.evaluationMonths").value(12))
            .andExpect(jsonPath("$.benefits").value("Platinum benefits"))
            .andExpect(jsonPath("$.isActive").value(true))
            .andExpect(jsonPath("$.memberCount").value(0))
            .andExpect(jsonPath("$.version").value(0));

        verify(membershipTierService).createMembershipTier(any(CreateMembershipTierRequestDTO.class));
    }

    @Test
    void createMembershipTier_legacyPath_success_returns201Created() throws Exception {
        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "VIP",
            BigDecimal.valueOf(100000000),
            BigDecimal.valueOf(2.5),
            12,
            "VIP benefits",
            4
        );

        MembershipTierResponseDTO response = new MembershipTierResponseDTO(
            11L,
            "VIP",
            4,
            BigDecimal.valueOf(100000000),
            BigDecimal.valueOf(2.5),
            12,
            "VIP benefits",
            true,
            0L,
            0L
        );

        when(membershipTierService.createMembershipTier(any(CreateMembershipTierRequestDTO.class))).thenReturn(response);

        mockMvc
            .perform(
                post("/api/membership-tiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(11))
            .andExpect(jsonPath("$.name").value("VIP"))
            .andExpect(jsonPath("$.rankOrder").value(4));

        verify(membershipTierService).createMembershipTier(any(CreateMembershipTierRequestDTO.class));
    }

    @Test
    void createMembershipTier_duplicateName_returns409Conflict() throws Exception {
        CreateMembershipTierRequestDTO request = new CreateMembershipTierRequestDTO(
            "Gold",
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            12,
            "Gold benefits",
            null
        );

        when(membershipTierService.createMembershipTier(any(CreateMembershipTierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(
                post("/api/v1/membership-tiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));
    }

    @Test
    void createMembershipTier_missingRequiredFields_returns400BadRequest() throws Exception {
        mockMvc
            .perform(post("/api/v1/membership-tiers").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createMembershipTier_invalidFields_returns400BadRequest() throws Exception {
        String invalidJson = """
        {
          "name": "Invalid",
          "threshold": -100,
          "pointMultiplier": 0,
          "evaluationMonths": -5,
          "benefits": ""
        }
        """;

        mockMvc
            .perform(post("/api/v1/membership-tiers").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateMembershipTier_v1_success_returns200Ok() throws Exception {
        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            "Updated Gold benefits",
            3L,
            true
        );

        MembershipTierResponseDTO response = new MembershipTierResponseDTO(
            2L,
            "Gold",
            2,
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            12,
            "Updated Gold benefits",
            true,
            340L,
            4L
        );

        when(membershipTierService.updateMembershipTier(eq(2L), any(UpdateMembershipTierRequestDTO.class))).thenReturn(response);

        mockMvc
            .perform(
                put("/api/v1/membership-tiers/2").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.name").value("Gold"))
            .andExpect(jsonPath("$.rankOrder").value(2))
            .andExpect(jsonPath("$.threshold").value(15000000))
            .andExpect(jsonPath("$.pointMultiplier").value(1.6))
            .andExpect(jsonPath("$.evaluationMonths").value(12))
            .andExpect(jsonPath("$.benefits").value("Updated Gold benefits"))
            .andExpect(jsonPath("$.isActive").value(true))
            .andExpect(jsonPath("$.memberCount").value(340))
            .andExpect(jsonPath("$.version").value(4));

        verify(membershipTierService).updateMembershipTier(eq(2L), any(UpdateMembershipTierRequestDTO.class));
    }

    @Test
    void updateMembershipTier_confirmationRequired_returns409WithAffectedCount() throws Exception {
        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            "Updated Gold benefits",
            3L,
            false
        );

        ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
        ex.getBody().setProperty("affectedCount", 12L);

        when(membershipTierService.updateMembershipTier(eq(2L), any(UpdateMembershipTierRequestDTO.class))).thenThrow(ex);

        mockMvc
            .perform(
                put("/api/v1/membership-tiers/2").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("CONFIRMATION_REQUIRED"))
            .andExpect(jsonPath("$.error.details[0].affectedCount").value(12));
    }

    @Test
    void updateMembershipTier_versionConflict_returns409() throws Exception {
        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            "Updated Gold benefits",
            2L,
            true
        );

        when(membershipTierService.updateMembershipTier(eq(2L), any(UpdateMembershipTierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT)
        );

        mockMvc
            .perform(
                put("/api/v1/membership-tiers/2").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("VERSION_CONFLICT"));
    }

    @Test
    void updateMembershipTier_notFound_returns404() throws Exception {
        UpdateMembershipTierRequestDTO request = new UpdateMembershipTierRequestDTO(
            BigDecimal.valueOf(15000000),
            BigDecimal.valueOf(1.6),
            "Updated Gold benefits",
            2L,
            true
        );

        when(membershipTierService.updateMembershipTier(eq(999L), any(UpdateMembershipTierRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("MembershipTier", 999L)
        );

        mockMvc
            .perform(
                put("/api/v1/membership-tiers/999")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateMembershipTier_validationError_returns400() throws Exception {
        mockMvc
            .perform(put("/api/v1/membership-tiers/2").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ──────────────────────────────────────────────────────────────
    // PATCH /membership-tiers/{id}/status TESTS
    // ──────────────────────────────────────────────────────────────

    @Test
    void updateMembershipTierStatus_v1_success_returns200() throws Exception {
        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);
        MembershipTierStatusResponseDTO response = new MembershipTierStatusResponseDTO(3L, false);

        when(membershipTierService.updateMembershipTierStatus(eq(3L), any(UpdateMembershipTierStatusRequestDTO.class))).thenReturn(
            response
        );

        mockMvc
            .perform(
                patch("/api/v1/membership-tiers/3/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.isActive").value(false));

        verify(membershipTierService).updateMembershipTierStatus(eq(3L), any(UpdateMembershipTierStatusRequestDTO.class));
    }

    @Test
    void updateMembershipTierStatus_unversioned_success_returns200() throws Exception {
        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(true);
        MembershipTierStatusResponseDTO response = new MembershipTierStatusResponseDTO(3L, true);

        when(membershipTierService.updateMembershipTierStatus(eq(3L), any(UpdateMembershipTierStatusRequestDTO.class))).thenReturn(
            response
        );

        mockMvc
            .perform(
                patch("/api/membership-tiers/3/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.isActive").value(true));
    }

    @Test
    void updateMembershipTierStatus_baseTierDeactivation_returns409() throws Exception {
        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);

        when(membershipTierService.updateMembershipTierStatus(eq(1L), any(UpdateMembershipTierStatusRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.IS_BASE_TIER)
        );

        mockMvc
            .perform(
                patch("/api/v1/membership-tiers/1/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("IS_BASE_TIER"))
            .andExpect(jsonPath("$.error.message").value("Base tier cannot be deactivated or deleted"));
    }

    @Test
    void updateMembershipTierStatus_notFound_returns404() throws Exception {
        UpdateMembershipTierStatusRequestDTO request = new UpdateMembershipTierStatusRequestDTO(false);

        when(membershipTierService.updateMembershipTierStatus(eq(999L), any(UpdateMembershipTierStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("MembershipTier", 999L)
        );

        mockMvc
            .perform(
                patch("/api/v1/membership-tiers/999/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateMembershipTierStatus_validationError_returns400() throws Exception {
        mockMvc
            .perform(patch("/api/v1/membership-tiers/3/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ──────────────────────────────────────────────────────────────
    // DELETE /membership-tiers/{id} TESTS
    // ──────────────────────────────────────────────────────────────

    @Test
    void deleteMembershipTier_v1_success_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/membership-tiers/3")).andExpect(status().isNoContent());

        verify(membershipTierService).deleteMembershipTier(3L);
    }

    @Test
    void deleteMembershipTier_unversioned_success_returns204() throws Exception {
        mockMvc.perform(delete("/api/membership-tiers/3")).andExpect(status().isNoContent());

        verify(membershipTierService).deleteMembershipTier(3L);
    }

    @Test
    void deleteMembershipTier_baseTier_returns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.IS_BASE_TIER))
            .when(membershipTierService)
            .deleteMembershipTier(1L);

        mockMvc
            .perform(delete("/api/v1/membership-tiers/1"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("IS_BASE_TIER"))
            .andExpect(jsonPath("$.error.message").value("Base tier cannot be deactivated or deleted"));
    }

    @Test
    void deleteMembershipTier_hasMembers_returns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_MEMBERS))
            .when(membershipTierService)
            .deleteMembershipTier(2L);

        mockMvc
            .perform(delete("/api/v1/membership-tiers/2"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("HAS_MEMBERS"))
            .andExpect(jsonPath("$.error.message").value("Tier has assigned members or history and cannot be deleted"));
    }

    @Test
    void deleteMembershipTier_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("MembershipTier", 999L)).when(membershipTierService).deleteMembershipTier(999L);

        mockMvc
            .perform(delete("/api/v1/membership-tiers/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }
}
