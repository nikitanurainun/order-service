package com.nikita.order.dto;

import java.time.LocalDate;

public record CreateOrderRequest(
        Long produkId,
        Long pelangganId,
        LocalDate tanggal,
        Integer jumlah
) {
}