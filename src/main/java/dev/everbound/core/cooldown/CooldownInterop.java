package dev.everbound.core.cooldown;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;

public final class CooldownInterop implements Function<Map<String, Object>, Map<String, Object>> {
    private static final Map<MinecraftServer, CooldownManager> MANAGERS = new WeakHashMap<>();

    public static void serverStopped(MinecraftServer server) {
        MANAGERS.remove(server);
    }

    @Override
    public Map<String, Object> apply(Map<String, Object> request) {
        if (request == null || !(request.get("operation") instanceof String operation)
                || !(request.get("server") instanceof MinecraftServer server)) {
            throw new IllegalArgumentException("Expected operation and server");
        }

        if (operation.equals("clear_expired")) {
            if (!(request.get("now") instanceof Long now)) {
                throw new IllegalArgumentException("clear_expired requires Long now");
            }
            MANAGERS.computeIfAbsent(server, ignored -> new CooldownManager()).clearExpired(now);
            return Map.of();
        }

        if (!(request.get("player") instanceof UUID player)) {
            throw new IllegalArgumentException("Expected player UUID");
        }
        if (operation.equals("clear_player")) {
            MANAGERS.computeIfAbsent(server, ignored -> new CooldownManager()).clearPlayer(player);
            return Map.of();
        }
        if (!operation.equals("try_start") && !operation.equals("remaining") && !operation.equals("clear")) {
            throw new IllegalArgumentException("Unknown cooldown operation: " + operation);
        }
        if (!(request.get("ability") instanceof String ability) || ability.indexOf(':') <= 0) {
            throw new IllegalArgumentException("Expected namespaced ability identifier");
        }
        Identifier id = Identifier.tryParse(ability);
        if (id == null) throw new IllegalArgumentException("Invalid ability identifier: " + ability);
        if (operation.equals("clear")) {
            MANAGERS.computeIfAbsent(server, ignored -> new CooldownManager()).clear(player, id);
            return Map.of();
        }
        if (!(request.get("now") instanceof Long now)) {
            throw new IllegalArgumentException("Expected Long now");
        }
        if (operation.equals("try_start")) {
            if (!(request.get("duration") instanceof Long duration) || duration < 0) {
                throw new IllegalArgumentException("Expected nonnegative Long duration");
            }
            boolean started = MANAGERS.computeIfAbsent(server, ignored -> new CooldownManager())
                    .tryStart(player, id, now, duration);
            return Map.of("started", started);
        }
        long remaining = MANAGERS.computeIfAbsent(server, ignored -> new CooldownManager())
                .remaining(player, id, now);
        return Map.of("remaining", remaining);
    }
}