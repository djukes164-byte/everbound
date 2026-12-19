package dev.everbound.core;

import dev.everbound.core.cooldown.CooldownInterop;
import dev.everbound.core.progression.ProgressionComponents;
import dev.everbound.core.skill.SkillTree;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public final class EverboundCore implements ModInitializer {
    public static final String MOD_ID = "everbound_core";

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STOPPED.register(CooldownInterop::serverStopped);
        SkillTree.registerCommands();
        SkillTree.registerGathering();
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) {
                ProgressionComponents.PROGRESSION.get(player).recordDeath();
            }
            if (source.getAttacker() instanceof ServerPlayerEntity killer && killer != entity) {
                ProgressionComponents.PROGRESSION.get(killer).recordKill();
                SkillTree.onCreditedKill(killer);
            }
        });
    }
}