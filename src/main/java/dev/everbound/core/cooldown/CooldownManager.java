package dev.everbound.core.cooldown;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.util.Identifier;

/** Transient server-thread cooldowns measured against a caller-supplied monotonic tick clock. */
public final class CooldownManager {
    private final Map<UUID, Map<Identifier, Long>> expirations = new HashMap<>();

    public boolean tryStart(UUID player, Identifier ability, long now, long duration) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        if (duration < 0) throw new IllegalArgumentException("Duration must not be negative");
        if (remaining(player, ability, now) > 0) return false;
        if (duration > 0) {
            long end = Math.addExact(now, duration);
            expirations.computeIfAbsent(player, ignored -> new HashMap<>()).put(ability, end);
        }
        return true;
    }

    public long remaining(UUID player, Identifier ability, long now) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        Map<Identifier, Long> abilities = expirations.get(player);
        if (abilities == null) return 0;
        Long end = abilities.get(ability);
        if (end == null) return 0;
        if (end <= now) {
            abilities.remove(ability);
            if (abilities.isEmpty()) expirations.remove(player);
            return 0;
        }
        long difference = end - now;
        return difference < 0 ? Long.MAX_VALUE : difference;
    }

    public void clear(UUID player, Identifier ability) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ability, "ability");
        Map<Identifier, Long> abilities = expirations.get(player);
        if (abilities != null) {
            abilities.remove(ability);
            if (abilities.isEmpty()) expirations.remove(player);
        }
    }

    public void clearPlayer(UUID player) {
        expirations.remove(Objects.requireNonNull(player, "player"));
    }

    public void clearExpired(long now) {
        Iterator<Map<Identifier, Long>> players = expirations.values().iterator();
        while (players.hasNext()) {
            Map<Identifier, Long> abilities = players.next();
            abilities.values().removeIf(end -> end <= now);
            if (abilities.isEmpty()) players.remove();
        }
    }
}