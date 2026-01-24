package sde.ma.structured.concurrency.model;

import lombok.Builder;
import lombok.extern.jackson.Jacksonized;

@Builder
@Jacksonized
public record ResponseModel(
        int fanOut,
        int success,
        int payloadBytes,
        long durationMs
) {
}
