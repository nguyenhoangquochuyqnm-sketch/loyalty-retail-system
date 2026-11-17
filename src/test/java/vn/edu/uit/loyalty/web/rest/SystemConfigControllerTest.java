package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.SystemConfigService;
import vn.edu.uit.loyalty.service.dto.request.UpdateSystemConfigRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.SystemConfigItemResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class SystemConfigControllerTest {

    @Mock
    private SystemConfigService systemConfigService;

    @InjectMocks
    private SystemConfigController systemConfigController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(systemConfigController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void classHasAdminPreAuthorizeAnnotation() {
        PreAuthorize annotation = SystemConfigController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")");
    }

    @Test
    void getAllConfigs_OnV1Endpoint_ReturnsDataList() throws Exception {
        DataResponseDTO<SystemConfigItemResponseDTO> payload = DataResponseDTO.of(
            List.of(
                new SystemConfigItemResponseDTO("voucher.lockTtlMinutes", "15"),
                new SystemConfigItemResponseDTO("points.expiryMonths", "12")
            )
        );
        when(systemConfigService.getAllConfigs()).thenReturn(payload);

        mockMvc
            .perform(get("/api/v1/system-config"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].key").value("voucher.lockTtlMinutes"))
            .andExpect(jsonPath("$.data[0].value").value("15"))
            .andExpect(jsonPath("$.data[1].key").value("points.expiryMonths"))
            .andExpect(jsonPath("$.data[1].value").value("12"));

        verify(systemConfigService).getAllConfigs();
    }

    @Test
    void getAllConfigs_OnAliasEndpoint_ReturnsDataList() throws Exception {
        when(systemConfigService.getAllConfigs()).thenReturn(DataResponseDTO.of(List.of()));

        mockMvc.perform(get("/api/system-config")).andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());

        verify(systemConfigService).getAllConfigs();
    }

    @Test
    void updateConfig_DottedKey_ReturnsUpdatedConfig() throws Exception {
        UpdateSystemConfigRequestDTO request = new UpdateSystemConfigRequestDTO("20");
        when(systemConfigService.updateConfig("voucher.lockTtlMinutes", request)).thenReturn(
            new SystemConfigItemResponseDTO("voucher.lockTtlMinutes", "20")
        );

        mockMvc
            .perform(
                put("/api/v1/system-config/voucher.lockTtlMinutes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.key").value("voucher.lockTtlMinutes"))
            .andExpect(jsonPath("$.value").value("20"));

        verify(systemConfigService).updateConfig("voucher.lockTtlMinutes", request);
    }

    @Test
    void updateConfig_BlankValue_Returns400ValidationError() throws Exception {
        UpdateSystemConfigRequestDTO request = new UpdateSystemConfigRequestDTO("   ");

        mockMvc
            .perform(
                put("/api/v1/system-config/voucher.lockTtlMinutes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void updateConfig_InvalidValue_Returns400ValidationError() throws Exception {
        UpdateSystemConfigRequestDTO request = new UpdateSystemConfigRequestDTO("-5");
        when(systemConfigService.updateConfig(eq("voucher.lockTtlMinutes"), any())).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        mockMvc
            .perform(
                put("/api/v1/system-config/voucher.lockTtlMinutes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));
    }

    @Test
    void updateConfig_UnknownKey_Returns404NotFound() throws Exception {
        UpdateSystemConfigRequestDTO request = new UpdateSystemConfigRequestDTO("20");
        when(systemConfigService.updateConfig(eq("unknown.key"), any())).thenThrow(
            new ResourceNotFoundException("SystemConfig", "key", "unknown.key")
        );

        mockMvc
            .perform(
                put("/api/v1/system-config/unknown.key")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }
}
