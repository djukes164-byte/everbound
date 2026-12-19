package dev.everbound.core.progression;

import dev.everbound.core.EverboundCore;
import net.minecraft.util.Identifier;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;
import org.ladysnake.cca.api.v3.entity.RespawnCopyStrategy;

public final class ProgressionComponents implements EntityComponentInitializer {
    public static final ComponentKey<PlayerProgression> PROGRESSION = ComponentRegistry.getOrCreate(
            Identifier.of(EverboundCore.MOD_ID, "progression"), PlayerProgression.class);

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerForPlayers(PROGRESSION, PlayerProgressionImpl::new, RespawnCopyStrategy.ALWAYS_COPY);
    }
}