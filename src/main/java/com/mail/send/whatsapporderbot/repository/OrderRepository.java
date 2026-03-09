package com.mail.send.whatsapporderbot.repository;

import com.mail.send.whatsapporderbot.order.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
