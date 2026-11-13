package vn.edu.uit.loyalty.web.rest;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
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
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.service.EarningRuleService;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class EarningRuleControllerTest {

    @Mock
    private EarningRuleService earningRuleService;

    @InjectMocks
    private EarningRuleController earningRuleController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(earningRuleController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void getEarningRules_v1_defaultParams_returns200WithDataAndPagination() throws Exception {
        EarningRuleResponseDTO rule = new EarningRuleResponseDTO(
            2L,
            "Happy Hour Beverages",
            BigDecimal.valueOf(5000),
            1L,
            "Beverages",
            LocalTime.of(14, 0),
            LocalTime.of(17, 0),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            RuleStatus.ACTIVE,
            3L
        );
        PageResponseDTO<EarningRuleResponseDTO> pageResponse = PageResponseDTO.of(List.of(rule), 1, 20, 1, 1);

        when(earningRuleService.getEarningRules(null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/earning-rules").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].id").value(2))
            .andExpect(jsonPath("$.data[0].name").value("Happy Hour Beverages"))
            .andExpect(jsonPath("$.data[0].amountPerPoint").value(5000))
            .andExpect(jsonPath("$.data[0].categoryId").value(1))
            .andExpect(jsonPath("$.data[0].categoryName").value("Beverages"))
            .andExpect(jsonPath("$.data[0].timeFrom").value("14:00"))
            .andExpect(jsonPath("$.data[0].timeTo").value("17:00"))
            .andExpect(jsonPath("$.data[0].validFrom").value("2026-10-01"))
            .andExpect(jsonPath("$.data[0].validTo").value("2026-10-31"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].version").value(3))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(earningRuleService).getEarningRules(null, 1, 20);
    }

    @Test
    void getEarningRules_withStatusAndPaginationParams_passesParamsAndReturns200() throws Exception {
        EarningRuleResponseDTO rule = new EarningRuleResponseDTO(
            5L,
            "Base Whole Invoice",
            BigDecimal.valueOf(10000),
            null,
            null,
            null,
            null,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31),
            RuleStatus.INACTIVE,
            1L
        );
        PageResponseDTO<EarningRuleResponseDTO> pageResponse = PageResponseDTO.of(List.of(rule), 2, 10, 11, 2);

        when(earningRuleService.getEarningRules("INACTIVE", 2, 10)).thenReturn(pageResponse);

        mockMvc
            .perform(
                get("/api/v1/earning-rules")
                    .param("status", "INACTIVE")
                    .param("page", "2")
                    .param("size", "10")
                    .accept(MediaType.APPLICATION_JSON)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(5))
            .andExpect(jsonPath("$.data[0].categoryId").value(nullValue()))
            .andExpect(jsonPath("$.data[0].categoryName").value(nullValue()))
            .andExpect(jsonPath("$.data[0].timeFrom").value(nullValue()))
            .andExpect(jsonPath("$.data[0].timeTo").value(nullValue()))
            .andExpect(jsonPath("$.data[0].status").value("INACTIVE"))
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10))
            .andExpect(jsonPath("$.pagination.totalElements").value(11))
            .andExpect(jsonPath("$.pagination.totalPages").value(2));

        verify(earningRuleService).getEarningRules("INACTIVE", 2, 10);
    }

    @Test
    void getEarningRules_aliasPath_returns200() throws Exception {
        PageResponseDTO<EarningRuleResponseDTO> emptyPage = PageResponseDTO.of(List.of(), 1, 20, 0, 0);
        when(earningRuleService.getEarningRules(null, 1, 20)).thenReturn(emptyPage);

        mockMvc
            .perform(get("/api/earning-rules").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data").isEmpty());

        verify(earningRuleService).getEarningRules(null, 1, 20);
    }

    @Test
    void getEarningRules_invalidStatus_returns400() throws Exception {
        when(earningRuleService.getEarningRules("INVALID", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS)
        );

        mockMvc
            .perform(get("/api/v1/earning-rules").param("status", "INVALID").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_STATUS"))
            .andExpect(jsonPath("$.error.message").value("Invalid status value"));
    }
}
