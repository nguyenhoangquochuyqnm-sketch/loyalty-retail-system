package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.IdempotencyKeyAsserts.*;
import static vn.edu.uit.loyalty.domain.IdempotencyKeyTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IdempotencyKeyMapperTest {

    private IdempotencyKeyMapper idempotencyKeyMapper;

    @BeforeEach
    void setUp() {
        idempotencyKeyMapper = new IdempotencyKeyMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getIdempotencyKeySample1();
        var actual = idempotencyKeyMapper.toEntity(idempotencyKeyMapper.toDto(expected));
        assertIdempotencyKeyAllPropertiesEquals(expected, actual);
    }
}
