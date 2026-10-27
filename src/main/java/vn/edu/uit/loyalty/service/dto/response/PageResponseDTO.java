package vn.edu.uit.loyalty.service.dto.response;

import java.util.List;

public record PageResponseDTO<T>(List<T> data, PaginationDTO pagination) {
    public static <T> PageResponseDTO<T> of(List<T> data, int page, int size, long totalElements, int totalPages) {
        return new PageResponseDTO<>(data, new PaginationDTO(page, size, totalElements, totalPages));
    }
}
