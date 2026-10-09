package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.OtpVerification;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;

/**
 * Mapper for the entity {@link OtpVerification} and its DTO {@link OtpVerificationDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OtpVerificationMapper extends EntityMapper<OtpVerificationDTO, OtpVerification> {}
