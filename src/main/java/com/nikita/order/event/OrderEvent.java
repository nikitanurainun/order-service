package com.nikita.order.event;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record OrderEvent(
        String eventId,
        int schemaVersion,
        String eventType,
        Long orderId,
        long version,
        Long produkId,
        Long pelangganId,
        LocalDate tanggal,
        Integer jumlah,
        BigDecimal total
) {
    public void validate() {
        if (eventId == null || eventId.isBlank()
                || schemaVersion != 1
                || eventType == null
                || !Set.of("CREATED", "UPDATED", "DELETED")
                       .contains(eventType)
                || orderId == null || orderId <= 0
                || version < 1
                || produkId == null || produkId <= 0
                || pelangganId == null || pelangganId <= 0
                || tanggal == null
                || jumlah == null || jumlah <= 0
                || total == null || total.signum() < 0) {
            throw new IllegalArgumentException(
                    "Format event order tidak valid");
        }
    }
}