package com.nikita.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nikita.order.entity.Order;

public interface OrderCommandRepository
        extends JpaRepository<Order, Long> {
}
