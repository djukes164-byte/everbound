package dev.everbound.core.progression;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ProgressionSnapshotInterop implements Function<Map<String, Object>, Map<String, Object>> {
    @Override
    public Map<String, Object> apply(Map<String, Object> request) {
        if (request == null || !(request.get("player") instanceof ServerPlayerEntity player)) {
            throw new IllegalArgumentException("Expected a server player");
        }

        PlayerProgression progression = ProgressionComponents.PROGRESSION.get(player);
        return Map.of("level", progression.level(), "experience", progression.experience(),
                "kills", progression.kills(), "deaths", progression.deaths());
    }
}