package com.mail.send.whatsapporderbot.service;

import com.mail.send.whatsapporderbot.order.Order;
import com.mail.send.whatsapporderbot.repository.OrderRepository;
import java.time.Instant;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class MessageService {

    private static final String MENU_TEXT = String.join("\n",
            "Menu:",
            "1. Chicken Biryani",
            "2. Veg Biryani",
            "3. Fried Rice"
    );

    private final OrderRepository orderRepository;

    public MessageService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public String processMessage(String phone, String message) {
        String normalized = message == null ? "" : message.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("hi") || normalized.equals("menu")) {
            return MENU_TEXT;
        }

        String itemName = null;
        switch (normalized) {
            case "1":
                itemName = "Chicken Biryani";
                break;
            case "2":
                itemName = "Veg Biryani";
                break;
            case "3":
                itemName = "Fried Rice";
                break;
            default:
                return "Please reply with 1, 2, or 3, or type 'menu'.";
        }

        Order order = Order.builder()
                .phoneNumber(phone.trim())
                .itemName(itemName)
                .quantity(1)
                .orderTime(Instant.now())
                .build();
        orderRepository.save(order);

        return "Order received: " + itemName + ". Thank you!";
    }
}
