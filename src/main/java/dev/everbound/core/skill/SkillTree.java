package dev.everbound.core.skill;

import dev.everbound.core.progression.PlayerProgression;
import dev.everbound.core.progression.ProgressionComponents;
import dev.everbound.core.progression.ProgressionTrack;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

public final class SkillTree {
    public static final Identifier VITALITY = Identifier.of("everbound_core", "skill/vitality");
    public static final Identifier MOMENTUM = Identifier.of("everbound_core", "skill/momentum");
    public static final Identifier SUSTENANCE = Identifier.of("everbound_core", "skill/sustenance");
    public static final Identifier MINER = Identifier.of("everbound_core", "skill/miner");
    public static final Identifier FORAGER = Identifier.of("everbound_core", "skill/forager");
    public static final Identifier SPELUNKER = Identifier.of("everbound_core", "skill/spelunker");
    public static final Identifier HARVESTS = Identifier.of("everbound_core", "skill_progress/harvests");

    private SkillTree() {}

    public static boolean unlocked(PlayerProgression progression, Identifier skill) {
        return progression.track(skill).level() > 0;
    }

    public static int availablePoints(PlayerProgression progression) {
        int earned = (int) Math.min(3L, progression.kills() / 5L) + Math.min(3, progression.track(HARVESTS).level());
        int spent = (unlocked(progression, VITALITY) ? 1 : 0)
                + (unlocked(progression, MOMENTUM) ? 1 : 0)
                + (unlocked(progression, SUSTENANCE) ? 1 : 0)
                + (unlocked(progression, MINER) ? 1 : 0)
                + (unlocked(progression, FORAGER) ? 1 : 0)
                + (unlocked(progression, SPELUNKER) ? 1 : 0);
        return Math.max(0, earned - spent);
    }

    public static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("everbound_skill")
                        .then(CommandManager.literal("vitality").executes(context -> unlock(context.getSource().getPlayerOrThrow(), VITALITY)))
                        .then(CommandManager.literal("momentum").executes(context -> unlock(context.getSource().getPlayerOrThrow(), MOMENTUM)))
                        .then(CommandManager.literal("sustenance").executes(context -> unlock(context.getSource().getPlayerOrThrow(), SUSTENANCE)))
                        .then(CommandManager.literal("miner").executes(context -> unlock(context.getSource().getPlayerOrThrow(), MINER)))
                        .then(CommandManager.literal("forager").executes(context -> unlock(context.getSource().getPlayerOrThrow(), FORAGER)))
                        .then(CommandManager.literal("spelunker").executes(context -> unlock(context.getSource().getPlayerOrThrow(), SPELUNKER)))));
    }

    public static void registerGathering() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || player.getGameMode() != GameMode.SURVIVAL) return;
            PlayerProgression progression = ProgressionComponents.PROGRESSION.get(serverPlayer);
            if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                ProgressionTrack harvests = progression.track(HARVESTS);
                if (harvests.level() < 3) {
                    long next = harvests.progress() + 1;
                    progression.setTrack(HARVESTS, next >= 10
                            ? new ProgressionTrack(harvests.level() + 1, 0L)
                            : new ProgressionTrack(harvests.level(), next));
                }
                if (unlocked(progression, FORAGER)) serverPlayer.getHungerManager().add(1, 0.1f);
            }
            if (state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.BASE_STONE_NETHER)) {
                if (unlocked(progression, MINER)) serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 120, 0));
                if (unlocked(progression, SPELUNKER)) serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 240, 0));
            }
        });
    }

    private static int unlock(ServerPlayerEntity player, Identifier skill) {
        PlayerProgression progression = ProgressionComponents.PROGRESSION.get(player);
        if (unlocked(progression, skill)) {
            player.sendMessage(Text.literal("That skill is already unlocked."), false);
            return 0;
        }
        if ((skill.equals(MOMENTUM) || skill.equals(SUSTENANCE)) && !unlocked(progression, VITALITY)) {
            player.sendMessage(Text.literal("Unlock Vitality first."), false);
            return 0;
        }
        if (skill.equals(SPELUNKER) && !unlocked(progression, MINER)) {
            player.sendMessage(Text.literal("Unlock Miner first."), false);
            return 0;
        }
        if (availablePoints(progression) < 1) {
            player.sendMessage(Text.literal("No skill point available. Earn points from kills or mature crop harvests."), false);
            return 0;
        }
        progression.setTrack(skill, new ProgressionTrack(1, 0L));
        player.sendMessage(Text.literal("Everbound skill unlocked: " + skill.getPath().substring("skill/".length())), false);
        return 1;
    }

    public static void onCreditedKill(ServerPlayerEntity player) {
        PlayerProgression progression = ProgressionComponents.PROGRESSION.get(player);
        if (unlocked(progression, VITALITY)) player.heal(2.0f);
        if (unlocked(progression, MOMENTUM)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 0));
        }
        if (unlocked(progression, SUSTENANCE)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 1, 0));
        }
    }
}