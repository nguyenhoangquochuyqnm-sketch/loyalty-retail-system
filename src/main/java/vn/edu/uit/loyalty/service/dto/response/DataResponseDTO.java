package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import java.util.List;

public record DataResponseDTO<T>(List<T> data) implements Serializable {
    public static <T> DataResponseDTO<T> of(List<T> data) {
        return new DataResponseDTO<>(data);
    }
}
