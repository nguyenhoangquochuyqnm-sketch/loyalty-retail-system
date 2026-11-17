package vn.edu.uit.loyalty.service.dto.request;

import jakarta.annotation.Nullable;
import java.io.Serializable;

public record AssignStoreManagerRequestDTO(@Nullable Long storeId) implements Serializable {}
