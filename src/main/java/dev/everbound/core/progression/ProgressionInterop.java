package dev.everbound.core.progression;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class ProgressionInterop implements Function<Map<String, Object>, Map<String, Object>> {
    @Override
    public Map<String, Object> apply(Map<String, Object> request) {
        if (request == null
                || !(request.get("operation") instanceof String operation)
                || !(request.get("player") instanceof ServerPlayerEntity player)
                || !(request.get("track") instanceof String track)
                || track.indexOf(':') <= 0) {
            throw new IllegalArgumentException("Expected operation, server player and namespaced track");
        }

        Identifier id = Identifier.tryParse(track);
        if (id == null) throw new IllegalArgumentException("Invalid identifier: " + track);
        PlayerProgression progression = ProgressionComponents.PROGRESSION.get(player);
        if (operation.equals("set")) {
            if (!(request.get("level") instanceof Integer level)
                    || !(request.get("progress") instanceof Long progress)) {
                throw new IllegalArgumentException("Set requires an Integer level and Long progress");
            }
            progression.setTrack(id, new ProgressionTrack(level, progress));
        } else if (!operation.equals("get")) {
            throw new IllegalArgumentException("Unknown progression operation: " + operation);
        }

        ProgressionTrack result = progression.track(id);
        return Map.of("level", result.level(), "progress", result.progress());
    }
}