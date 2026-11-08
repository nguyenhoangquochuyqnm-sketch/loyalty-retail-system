package vn.edu.uit.loyalty.web.rest;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class MembershipTierControllerTest {

    @Mock
    private MembershipTierService membershipTierService;

    @InjectMocks
    private MembershipTierController membershipTierController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(membershipTierController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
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
}
