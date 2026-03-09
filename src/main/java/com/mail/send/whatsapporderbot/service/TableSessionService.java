package com.mail.send.whatsapporderbot.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Lightweight in-memory "conversation state" so a customer can set their table once
 * (e.g. "table 3") and then place menu orders ("1", "2", ...).
 *
 * Note: This resets on app restart. If you need persistence across restarts / multi-instance,
 * store it in the database instead.
 */
@Service
public class TableSessionService {
    private static final Duration SESSION_TTL = Duration.ofHours(6);

    private final ConcurrentHashMap<String, Session> sessions = new ConcurrentHashMap<>();
    private final Clock clock;

    enum PendingStage {
        AWAITING_CONFIRMATION,
        AWAITING_TABLE
    }

    public TableSessionService() {
        this(Clock.systemUTC());
    }

    TableSessionService(Clock clock) {
        this.clock = clock;
    }

    public void setTable(String phone, int tableNumber) {
        String key = normalizePhone(phone);
        sessions.compute(key, (k, existing) -> {
            Instant now = Instant.now(clock);
            if (existing == null || isExpired(existing, now)) {
                return new Session(tableNumber, null, null, now);
            }
            return new Session(tableNumber, existing.pendingItemName, existing.pendingStage, now);
        });
    }

    public OptionalInt getTable(String phone) {
        String key = normalizePhone(phone);
        Session session = getValidSession(key);
        if (session == null) {
            return OptionalInt.empty();
        }
        return session.tableNumber == null ? OptionalInt.empty() : OptionalInt.of(session.tableNumber);
    }

    public void startItemConfirmation(String phone, String itemName) {
        String key = normalizePhone(phone);
        sessions.compute(key, (k, existing) -> {
            Instant now = Instant.now(clock);
            if (existing == null || isExpired(existing, now)) {
                return new Session(null, itemName, PendingStage.AWAITING_CONFIRMATION, now);
            }
            return new Session(existing.tableNumber, itemName, PendingStage.AWAITING_CONFIRMATION, now);
        });
    }

    public Optional<String> getPendingItem(String phone) {
        String key = normalizePhone(phone);
        Session session = getValidSession(key);
        if (session == null || session.pendingItemName == null) {
            return Optional.empty();
        }
        return Optional.of(session.pendingItemName);
    }

    public Optional<PendingStage> getPendingStage(String phone) {
        String key = normalizePhone(phone);
        Session session = getValidSession(key);
        if (session == null || session.pendingStage == null) {
            return Optional.empty();
        }
        return Optional.of(session.pendingStage);
    }

    public boolean confirmPendingItem(String phone) {
        String key = normalizePhone(phone);
        Session session = getValidSession(key);
        if (session == null || session.pendingItemName == null || session.pendingStage != PendingStage.AWAITING_CONFIRMATION) {
            return false;
        }
        sessions.computeIfPresent(key, (k, existing) -> {
            Instant now = Instant.now(clock);
            if (isExpired(existing, now)) {
                return null;
            }
            return new Session(existing.tableNumber, existing.pendingItemName, PendingStage.AWAITING_TABLE, now);
        });
        return true;
    }

    public void clearPending(String phone) {
        String key = normalizePhone(phone);
        sessions.computeIfPresent(key, (k, existing) -> {
            Instant now = Instant.now(clock);
            if (isExpired(existing, now)) {
                return null;
            }
            return new Session(existing.tableNumber, null, null, now);
        });
    }

    private static String normalizePhone(String phone) {
        return phone == null ? "" : phone.trim();
    }

    private Session getValidSession(String key) {
        Session session = sessions.get(key);
        if (session == null) {
            return null;
        }
        Instant now = Instant.now(clock);
        if (isExpired(session, now)) {
            sessions.remove(key, session);
            return null;
        }
        return session;
    }

    private static boolean isExpired(Session session, Instant now) {
        return session.updatedAt.plus(SESSION_TTL).isBefore(now);
    }

    private record Session(Integer tableNumber, String pendingItemName, PendingStage pendingStage, Instant updatedAt) {
    }
}
