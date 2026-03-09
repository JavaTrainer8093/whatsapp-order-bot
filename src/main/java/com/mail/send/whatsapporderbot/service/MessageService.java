package com.mail.send.whatsapporderbot.service;

import com.mail.send.whatsapporderbot.order.Order;
import com.mail.send.whatsapporderbot.repository.OrderRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class MessageService {

    private static final String MENU_TEXT = String.join("\n",
            "Menu:",
            "1. Chicken Biryani",
            "2. Veg Biryani",
            "3. Fried Rice"
    );

    private static final Pattern TABLE_ONLY = Pattern.compile("^(?:table\\s*|t\\s*)(\\d{1,3})$");
    private static final Pattern TABLE_WITH_REST = Pattern.compile("^(?:table\\s*|t\\s*)(\\d{1,3})\\s+(.+)$");
    private static final Pattern BARE_NUMBER = Pattern.compile("^(\\d{1,3})$");

    private final OrderRepository orderRepository;
    private final TableSessionService tableSessionService;

    public MessageService(OrderRepository orderRepository, TableSessionService tableSessionService) {
        this.orderRepository = orderRepository;
        this.tableSessionService = tableSessionService;
    }

    public String processMessage(String phone, String message) {
        String safePhone = phone == null ? "" : phone.trim();
        String rawMessage = message == null ? "" : message.trim();
        String normalized = rawMessage.toLowerCase(Locale.ROOT);

        // If the user previously confirmed an item, allow a bare number like "2" to mean table 2.
        if (tableSessionService.getPendingStage(safePhone).orElse(null) == TableSessionService.PendingStage.AWAITING_TABLE) {
            Matcher bare = BARE_NUMBER.matcher(normalized);
            if (bare.matches()) {
                int tableNumber = Integer.parseInt(bare.group(1));
                if (!isValidTableNumber(tableNumber)) {
                    return "Invalid table number. Please send like: 'table 3'.";
                }
                String itemName = tableSessionService.getPendingItem(safePhone).orElse(null);
                if (itemName == null) {
                    tableSessionService.clearPending(safePhone);
                    return "Please choose an item first.\n" + MENU_TEXT;
                }
                tableSessionService.setTable(safePhone, tableNumber);
                tableSessionService.clearPending(safePhone);
                return saveOrder(safePhone, itemName, tableNumber);
            }
        }

        Matcher tableWithRest = TABLE_WITH_REST.matcher(normalized);
        if (tableWithRest.matches()) {
            int tableNumber = Integer.parseInt(tableWithRest.group(1));
            if (!isValidTableNumber(tableNumber)) {
                return "Invalid table number. Please send like: 'table 3'.";
            }
            tableSessionService.setTable(safePhone, tableNumber);

            String rest = tableWithRest.group(2).trim();
            if (rest.equals("hi") || rest.equals("menu")) {
                return "Table " + tableNumber + " selected.\n" + MENU_TEXT;
            }
            // Treat the remainder as the next user message (e.g. "table 3 1").
            return processMessage(safePhone, rest);
        }

        Matcher tableOnly = TABLE_ONLY.matcher(normalized);
        if (tableOnly.matches()) {
            int tableNumber = Integer.parseInt(tableOnly.group(1));
            if (!isValidTableNumber(tableNumber)) {
                return "Invalid table number. Please send like: 'table 3'.";
            }
            tableSessionService.setTable(safePhone, tableNumber);

            // If the user has confirmed an item and we were waiting for the table, save now.
            if (tableSessionService.getPendingStage(safePhone).orElse(null) == TableSessionService.PendingStage.AWAITING_TABLE) {
                String itemName = tableSessionService.getPendingItem(safePhone).orElse(null);
                if (itemName != null) {
                    tableSessionService.clearPending(safePhone);
                    return saveOrder(safePhone, itemName, tableNumber);
                }
                tableSessionService.clearPending(safePhone);
            }
            return "Table " + tableNumber + " selected.\n" + MENU_TEXT;
        }

        // Confirmation step after item selection.
        if (tableSessionService.getPendingStage(safePhone).orElse(null) == TableSessionService.PendingStage.AWAITING_CONFIRMATION) {
            String pendingItem = tableSessionService.getPendingItem(safePhone).orElse(null);
            if (pendingItem == null) {
                tableSessionService.clearPending(safePhone);
                return MENU_TEXT;
            }

            if (isYes(normalized)) {
                tableSessionService.confirmPendingItem(safePhone);
                OptionalInt tableNumber = tableSessionService.getTable(safePhone);
                if (tableNumber.isPresent()) {
                    tableSessionService.clearPending(safePhone);
                    return saveOrder(safePhone, pendingItem, tableNumber.getAsInt());
                }
                return "Confirmed: " + pendingItem + ". Now send your table number (example: 'table 2').";
            }

            if (isNo(normalized)) {
                tableSessionService.clearPending(safePhone);
                return "Cancelled. " + MENU_TEXT;
            }

            return "Please reply 'yes' to confirm or 'no' to cancel.";
        }

        if (normalized.equals("hi") || normalized.equals("menu")) {
            OptionalInt tableNumber = tableSessionService.getTable(safePhone);
            if (tableNumber.isPresent()) {
                return "Table " + tableNumber.getAsInt() + "\n" + MENU_TEXT;
            }
            return MENU_TEXT;
        }

        OptionalInt tableNumber = tableSessionService.getTable(safePhone);
        return handleMenuSelection(safePhone, normalized, tableNumber);
    }

    private String handleMenuSelection(String phone, String normalized, OptionalInt tableNumber) {
        String itemName = itemNameFromSelection(normalized);
        if (itemName == null) {
            // Unknown input: show menu again instead of a dead-end message.
            return MENU_TEXT + "\n\nReply with 1, 2, or 3. (Example: 'table 3 1')";
        }

        // Always ask for confirmation first.
        tableSessionService.startItemConfirmation(phone, itemName);
        return "You selected: " + itemName + ". Reply 'yes' to confirm or 'no' to cancel.";
    }

    private String saveOrder(String phone, String itemName, int tableNumber) {
        Order order = Order.builder()
                .phoneNumber(phone)
                .itemName(itemName)
                .tableNumber(tableNumber)
                .quantity(1)
                .orderTime(Instant.now())
                .build();
        orderRepository.save(order);

        return "Order received for Table " + tableNumber + ": " + itemName + ". Thank you!";
    }

    private static String itemNameFromSelection(String normalized) {
        return switch (normalized) {
            case "1" -> "Chicken Biryani";
            case "2" -> "Veg Biryani";
            case "3" -> "Fried Rice";
            default -> null;
        };
    }

    private static boolean isValidTableNumber(int tableNumber) {
        // Keep it permissive; tune range to your restaurant if needed.
        return tableNumber >= 1 && tableNumber <= 500;
    }

    private static boolean isYes(String normalized) {
        return normalized.equals("yes") || normalized.equals("y") || normalized.equals("ok") || normalized.equals("confirm");
    }

    private static boolean isNo(String normalized) {
        return normalized.equals("no") || normalized.equals("n") || normalized.equals("cancel");
    }
}
