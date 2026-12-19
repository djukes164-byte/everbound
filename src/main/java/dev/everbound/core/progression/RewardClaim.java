package dev.everbound.core.progression;

import java.util.Objects;
import net.minecraft.util.Identifier;

public record RewardClaim(Identifier choiceId, boolean retracted) {
    public RewardClaim {
        Objects.requireNonNull(choiceId);
    }
}