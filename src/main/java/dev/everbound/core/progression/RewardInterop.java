package dev.everbound.core.progression;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class RewardInterop implements Function<Map<String, Object>, Map<String, Object>> {
    @Override
    public Map<String, Object> apply(Map<String, Object> request) {
        if (request == null
                || !(request.get("operation") instanceof String operation)
                || !(request.get("player") instanceof ServerPlayerEntity player)) {
            throw new IllegalArgumentException("Expected operation and server player");
        }
        Identifier reward = identifier(request.get("reward"));
        PlayerProgression progression = ProgressionComponents.PROGRESSION.get(player);
        return switch (operation) {
            case "get" -> progression.rewardClaim(reward)
                    .<Map<String, Object>>map(claim -> Map.of(
                            "exists", true, "choice", claim.choiceId().toString(),
                            "retracted", claim.retracted()))
                    .orElseGet(() -> Map.of("exists", false));
            case "claim" -> {
                Identifier choice = identifier(request.get("choice"));
                yield Map.of("changed", progression.tryClaimReward(reward, choice));
            }
            case "retract" -> Map.of("changed", progression.tryRetractReward(reward));
            default -> throw new IllegalArgumentException("Unknown reward operation: " + operation);
        };
    }

    private static Identifier identifier(Object value) {
        if (!(value instanceof String text) || text.indexOf(':') <= 0) {
            throw new IllegalArgumentException("Expected explicitly namespaced identifier");
        }
        Identifier id = Identifier.tryParse(text);
        if (id == null) throw new IllegalArgumentException("Invalid identifier: " + text);
        return id;
    }
}