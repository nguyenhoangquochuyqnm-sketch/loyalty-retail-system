package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import vn.edu.uit.loyalty.service.dto.request.CreateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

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

    @Test
    void createEarningRule_v1_success_returns201() throws Exception {
        EarningRuleResponseDTO created = new EarningRuleResponseDTO(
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
            0L
        );

        when(earningRuleService.createEarningRule(any(CreateEarningRuleRequestDTO.class))).thenReturn(created);

        String payload = """
        {
          "name": "  Happy Hour Beverages  ",
          "amountPerPoint": 5000,
          "categoryId": 1,
          "timeFrom": "14:00",
          "timeTo": "17:00",
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31"
        }
        """;

        mockMvc
            .perform(post("/api/v1/earning-rules").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.name").value("Happy Hour Beverages"))
            .andExpect(jsonPath("$.amountPerPoint").value(5000))
            .andExpect(jsonPath("$.categoryId").value(1))
            .andExpect(jsonPath("$.categoryName").value("Beverages"))
            .andExpect(jsonPath("$.timeFrom").value("14:00"))
            .andExpect(jsonPath("$.timeTo").value("17:00"))
            .andExpect(jsonPath("$.validFrom").value("2026-10-01"))
            .andExpect(jsonPath("$.validTo").value("2026-10-31"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.version").value(0));

        ArgumentCaptor<CreateEarningRuleRequestDTO> captor = ArgumentCaptor.forClass(CreateEarningRuleRequestDTO.class);
        verify(earningRuleService).createEarningRule(captor.capture());
        CreateEarningRuleRequestDTO captured = captor.getValue();
        assertThat(captured.name()).isEqualTo("Happy Hour Beverages");
        assertThat(captured.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(captured.categoryId()).isEqualTo(1L);
        assertThat(captured.timeFrom()).isEqualTo(LocalTime.of(14, 0));
        assertThat(captured.timeTo()).isEqualTo(LocalTime.of(17, 0));
        assertThat(captured.validFrom()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(captured.validTo()).isEqualTo(LocalDate.of(2026, 10, 31));
    }

    @Test
    void createEarningRule_aliasPath_wholeInvoiceAllDay_returns201() throws Exception {
        EarningRuleResponseDTO created = new EarningRuleResponseDTO(
            3L,
            "Base Whole Invoice",
            BigDecimal.valueOf(10000),
            null,
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 12, 31),
            RuleStatus.ACTIVE,
            0L
        );

        when(earningRuleService.createEarningRule(any(CreateEarningRuleRequestDTO.class))).thenReturn(created);

        String payload = """
        {
          "name": "Base Whole Invoice",
          "amountPerPoint": 10000,
          "categoryId": null,
          "timeFrom": null,
          "timeTo": null,
          "validFrom": "2026-10-01",
          "validTo": "2026-12-31"
        }
        """;

        mockMvc
            .perform(post("/api/earning-rules").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.categoryId").value(nullValue()))
            .andExpect(jsonPath("$.categoryName").value(nullValue()))
            .andExpect(jsonPath("$.timeFrom").value(nullValue()))
            .andExpect(jsonPath("$.timeTo").value(nullValue()))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.version").value(0));

        verify(earningRuleService).createEarningRule(any(CreateEarningRuleRequestDTO.class));
    }

    @Test
    void createEarningRule_validationErrors_returns400() throws Exception {
        String negativeAmountPayload = """
        {
          "name": "",
          "amountPerPoint": 0,
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31"
        }
        """;

        mockMvc
            .perform(post("/api/v1/earning-rules").contentType(MediaType.APPLICATION_JSON).content(negativeAmountPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        String missingDatesPayload = """
        {
          "name": "Missing Dates Rule",
          "amountPerPoint": 10000
        }
        """;

        mockMvc
            .perform(post("/api/v1/earning-rules").contentType(MediaType.APPLICATION_JSON).content(missingDatesPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(earningRuleService);
    }

    @Test
    void createEarningRule_serviceValidationError_returns400() throws Exception {
        when(earningRuleService.createEarningRule(any(CreateEarningRuleRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        String invertedDatePayload = """
        {
          "name": "Invalid Date Rule",
          "amountPerPoint": 10000,
          "validFrom": "2026-10-31",
          "validTo": "2026-10-01"
        }
        """;

        mockMvc
            .perform(post("/api/v1/earning-rules").contentType(MediaType.APPLICATION_JSON).content(invertedDatePayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.message").value("Validation error"));

        verify(earningRuleService).createEarningRule(any(CreateEarningRuleRequestDTO.class));
    }

    @Test
    void createEarningRule_overlappingRule_returns409() throws Exception {
        when(earningRuleService.createEarningRule(any(CreateEarningRuleRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.OVERLAPPING_RULE)
        );

        String payload = """
        {
          "name": "Overlapping Rule",
          "amountPerPoint": 5000,
          "categoryId": 1,
          "timeFrom": "14:00",
          "timeTo": "17:00",
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31"
        }
        """;

        mockMvc
            .perform(post("/api/v1/earning-rules").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("OVERLAPPING_RULE"))
            .andExpect(jsonPath("$.error.message").value("An active rule with identical conditions overlaps in date and time"));
    }

    @Test
    void updateEarningRule_v1_success_returns200() throws Exception {
        EarningRuleResponseDTO updated = new EarningRuleResponseDTO(
            2L,
            "Happy Hour Beverages Updated",
            BigDecimal.valueOf(4000),
            1L,
            "Beverages",
            LocalTime.of(15, 0),
            LocalTime.of(18, 0),
            LocalDate.of(2026, 10, 5),
            LocalDate.of(2026, 10, 25),
            RuleStatus.ACTIVE,
            4L
        );

        when(earningRuleService.updateEarningRule(eq(2L), any(UpdateEarningRuleRequestDTO.class))).thenReturn(updated);

        String payload = """
        {
          "name": "  Happy Hour Beverages Updated  ",
          "amountPerPoint": 4000,
          "categoryId": 1,
          "timeFrom": "15:00",
          "timeTo": "18:00",
          "validFrom": "2026-10-05",
          "validTo": "2026-10-25",
          "version": 3
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.name").value("Happy Hour Beverages Updated"))
            .andExpect(jsonPath("$.amountPerPoint").value(4000))
            .andExpect(jsonPath("$.categoryId").value(1))
            .andExpect(jsonPath("$.categoryName").value("Beverages"))
            .andExpect(jsonPath("$.timeFrom").value("15:00"))
            .andExpect(jsonPath("$.timeTo").value("18:00"))
            .andExpect(jsonPath("$.validFrom").value("2026-10-05"))
            .andExpect(jsonPath("$.validTo").value("2026-10-25"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.version").value(4));

        ArgumentCaptor<UpdateEarningRuleRequestDTO> captor = ArgumentCaptor.forClass(UpdateEarningRuleRequestDTO.class);
        verify(earningRuleService).updateEarningRule(eq(2L), captor.capture());
        UpdateEarningRuleRequestDTO captured = captor.getValue();
        assertThat(captured.name()).isEqualTo("Happy Hour Beverages Updated");
        assertThat(captured.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(4000));
        assertThat(captured.categoryId()).isEqualTo(1L);
        assertThat(captured.timeFrom()).isEqualTo(LocalTime.of(15, 0));
        assertThat(captured.timeTo()).isEqualTo(LocalTime.of(18, 0));
        assertThat(captured.validFrom()).isEqualTo(LocalDate.of(2026, 10, 5));
        assertThat(captured.validTo()).isEqualTo(LocalDate.of(2026, 10, 25));
        assertThat(captured.version()).isEqualTo(3L);
    }

    @Test
    void updateEarningRule_aliasPath_wholeInvoiceAllDay_returns200() throws Exception {
        EarningRuleResponseDTO updated = new EarningRuleResponseDTO(
            3L,
            "Base Whole Invoice Updated",
            BigDecimal.valueOf(12000),
            null,
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 12, 31),
            RuleStatus.INACTIVE,
            1L
        );

        when(earningRuleService.updateEarningRule(eq(3L), any(UpdateEarningRuleRequestDTO.class))).thenReturn(updated);

        String payload = """
        {
          "name": "Base Whole Invoice Updated",
          "amountPerPoint": 12000,
          "categoryId": null,
          "timeFrom": null,
          "timeTo": null,
          "validFrom": "2026-10-01",
          "validTo": "2026-12-31",
          "version": 0
        }
        """;

        mockMvc
            .perform(put("/api/earning-rules/3").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.categoryId").value(nullValue()))
            .andExpect(jsonPath("$.categoryName").value(nullValue()))
            .andExpect(jsonPath("$.timeFrom").value(nullValue()))
            .andExpect(jsonPath("$.timeTo").value(nullValue()))
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.version").value(1));

        verify(earningRuleService).updateEarningRule(eq(3L), any(UpdateEarningRuleRequestDTO.class));
    }

    @Test
    void updateEarningRule_validationErrors_returns400() throws Exception {
        String missingVersionPayload = """
        {
          "name": "Missing Version Rule",
          "amountPerPoint": 5000,
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31"
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(missingVersionPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        String blankNameNonPositiveAmountPayload = """
        {
          "name": "   ",
          "amountPerPoint": 0,
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31",
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(blankNameNonPositiveAmountPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        String missingDatesPayload = """
        {
          "name": "Missing Dates Rule",
          "amountPerPoint": 10000,
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(missingDatesPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(earningRuleService);
    }

    @Test
    void updateEarningRule_serviceValidationError_returns400() throws Exception {
        when(earningRuleService.updateEarningRule(eq(2L), any(UpdateEarningRuleRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        String equalTimePayload = """
        {
          "name": "Equal Time Rule",
          "amountPerPoint": 10000,
          "timeFrom": "14:00",
          "timeTo": "14:00",
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31",
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(equalTimePayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.message").value("Validation error"));

        verify(earningRuleService).updateEarningRule(eq(2L), any(UpdateEarningRuleRequestDTO.class));
    }

    @Test
    void updateEarningRule_notFound_returns404() throws Exception {
        when(earningRuleService.updateEarningRule(eq(999L), any(UpdateEarningRuleRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("EarningRule", 999L)
        );

        String payload = """
        {
          "name": "Missing Rule",
          "amountPerPoint": 5000,
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31",
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/999").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateEarningRule_versionConflict_returns409() throws Exception {
        when(earningRuleService.updateEarningRule(eq(2L), any(UpdateEarningRuleRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT)
        );

        String payload = """
        {
          "name": "Stale Update",
          "amountPerPoint": 5000,
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31",
          "version": 2
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("VERSION_CONFLICT"))
            .andExpect(jsonPath("$.error.message").value("Record version conflict, please reload"));
    }

    @Test
    void updateEarningRule_overlappingRule_returns409() throws Exception {
        when(earningRuleService.updateEarningRule(eq(2L), any(UpdateEarningRuleRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.OVERLAPPING_RULE)
        );

        String payload = """
        {
          "name": "Overlapping Update",
          "amountPerPoint": 5000,
          "categoryId": 1,
          "timeFrom": "14:00",
          "timeTo": "17:00",
          "validFrom": "2026-10-01",
          "validTo": "2026-10-31",
          "version": 3
        }
        """;

        mockMvc
            .perform(put("/api/v1/earning-rules/2").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("OVERLAPPING_RULE"))
            .andExpect(jsonPath("$.error.message").value("An active rule with identical conditions overlaps in date and time"));
    }

    @Test
    void updateEarningRuleStatus_v1_success_returns200() throws Exception {
        when(earningRuleService.updateEarningRuleStatus(eq(2L), any(UpdateEarningRuleStatusRequestDTO.class))).thenReturn(
            new EarningRuleStatusResponseDTO(2L, RuleStatus.INACTIVE)
        );

        String payload = """
        {
          "status": "INACTIVE"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/earning-rules/2/status").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        verify(earningRuleService).updateEarningRuleStatus(2L, new UpdateEarningRuleStatusRequestDTO(RuleStatus.INACTIVE));
    }

    @Test
    void updateEarningRuleStatus_aliasPath_success_returns200() throws Exception {
        when(earningRuleService.updateEarningRuleStatus(eq(2L), any(UpdateEarningRuleStatusRequestDTO.class))).thenReturn(
            new EarningRuleStatusResponseDTO(2L, RuleStatus.ACTIVE)
        );

        String payload = """
        {
          "status": "ACTIVE"
        }
        """;

        mockMvc
            .perform(patch("/api/earning-rules/2/status").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(earningRuleService).updateEarningRuleStatus(2L, new UpdateEarningRuleStatusRequestDTO(RuleStatus.ACTIVE));
    }

    @Test
    void updateEarningRuleStatus_missingOrInvalidStatus_returns400ValidationError() throws Exception {
        mockMvc
            .perform(patch("/api/v1/earning-rules/2/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        String invalidStatusPayload = """
        {
          "status": "ARCHIVED"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/earning-rules/2/status").contentType(MediaType.APPLICATION_JSON).content(invalidStatusPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(earningRuleService);
    }

    @Test
    void updateEarningRuleStatus_notFound_returns404() throws Exception {
        when(earningRuleService.updateEarningRuleStatus(eq(999L), any(UpdateEarningRuleStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("EarningRule", 999L)
        );

        String payload = """
        {
          "status": "INACTIVE"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/earning-rules/999/status").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateEarningRuleStatus_overlappingRule_returns409() throws Exception {
        when(earningRuleService.updateEarningRuleStatus(eq(2L), any(UpdateEarningRuleStatusRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.OVERLAPPING_RULE)
        );

        String payload = """
        {
          "status": "ACTIVE"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/earning-rules/2/status").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("OVERLAPPING_RULE"))
            .andExpect(jsonPath("$.error.message").value("An active rule with identical conditions overlaps in date and time"));
    }

    @Test
    void deleteEarningRule_success_returns204() throws Exception {
        doNothing().when(earningRuleService).deleteEarningRule(2L);

        mockMvc.perform(delete("/api/v1/earning-rules/2")).andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/earning-rules/2")).andExpect(status().isNoContent());

        verify(earningRuleService, times(2)).deleteEarningRule(2L);
    }

    @Test
    void deleteEarningRule_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("EarningRule", 999L)).when(earningRuleService).deleteEarningRule(999L);

        mockMvc
            .perform(delete("/api/v1/earning-rules/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void deleteEarningRule_hasHistory_returns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_HISTORY))
            .when(earningRuleService)
            .deleteEarningRule(2L);

        mockMvc
            .perform(delete("/api/v1/earning-rules/2"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("HAS_HISTORY"))
            .andExpect(jsonPath("$.error.message").value("Earning rule has invoice history and cannot be deleted. Deactivate instead"));
    }
}
