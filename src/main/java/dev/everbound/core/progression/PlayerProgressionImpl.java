package dev.everbound.core.progression;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Identifier;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

public final class PlayerProgressionImpl implements PlayerProgression, AutoSyncedComponent {
    private final PlayerEntity player;
    private int level = 1;
    private long experience;
    private long kills;
    private long deaths;
    private final Map<Identifier, ProgressionTrack> tracks = new HashMap<>();
    private final Map<Identifier, RewardClaim> rewardClaims = new HashMap<>();

    public PlayerProgressionImpl(PlayerEntity player) {
        this.player = player;
    }

    @Override
    public int level() {
        return level;
    }

    @Override
    public long experience() {
        return experience;
    }

    @Override
    public long kills() {
        return kills;
    }

    @Override
    public long deaths() {
        return deaths;
    }

    @Override
    public void setLevel(int level) {
        requireServer();
        if (level < 1) throw new IllegalArgumentException("Level must be at least 1");
        if (this.level != level) {
            this.level = level;
            sync();
        }
    }

    @Override
    public void setExperience(long experience) {
        requireServer();
        if (experience < 0) throw new IllegalArgumentException("Experience must not be negative");
        if (this.experience != experience) {
            this.experience = experience;
            sync();
        }
    }

    @Override
    public ProgressionTrack track(Identifier id) {
        return tracks.getOrDefault(Objects.requireNonNull(id), ProgressionTrack.INITIAL);
    }

    @Override
    public void setTrack(Identifier id, ProgressionTrack progress) {
        requireServer();
        Objects.requireNonNull(id);
        Objects.requireNonNull(progress);
        if (track(id).equals(progress)) return;
        if (progress.equals(ProgressionTrack.INITIAL)) {
            tracks.remove(id);
        } else {
            tracks.put(id, progress);
        }
        sync();
    }

    @Override
    public Optional<RewardClaim> rewardClaim(Identifier rewardId) {
        return Optional.ofNullable(rewardClaims.get(Objects.requireNonNull(rewardId)));
    }

    @Override
    public boolean tryClaimReward(Identifier rewardId, Identifier choiceId) {
        requireServer();
        Objects.requireNonNull(rewardId);
        Objects.requireNonNull(choiceId);
        if (rewardClaims.containsKey(rewardId)) return false;
        rewardClaims.put(rewardId, new RewardClaim(choiceId, false));
        sync();
        return true;
    }

    @Override
    public boolean tryRetractReward(Identifier rewardId) {
        requireServer();
        Objects.requireNonNull(rewardId);
        RewardClaim claim = rewardClaims.get(rewardId);
        if (claim == null || claim.retracted()) return false;
        rewardClaims.put(rewardId, new RewardClaim(claim.choiceId(), true));
        sync();
        return true;
    }

    @Override
    public void recordKill() {
        requireServer();
        if (kills != Long.MAX_VALUE) {
            kills++;
            sync();
        }
    }

    @Override
    public void recordDeath() {
        requireServer();
        if (deaths != Long.MAX_VALUE) {
            deaths++;
            sync();
        }
    }

    private void requireServer() {
        if (!(player instanceof ServerPlayerEntity)) {
            throw new IllegalStateException("Player progression may only be changed on the server");
        }
    }

    private void sync() {
        ProgressionComponents.PROGRESSION.sync(player);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return recipient == player;
    }

    @Override
    public void readData(ReadView view) {
        level = Math.max(1, view.getInt("level", 1));
        experience = Math.max(0L, view.getLong("experience", 0L));
        kills = Math.max(0L, view.getLong("kills", 0L));
        deaths = Math.max(0L, view.getLong("deaths", 0L));
        tracks.clear();
        view.getOptionalListReadView("tracks").ifPresent(entries -> {
            for (ReadView entry : entries) {
                String rawId = entry.getString("id", "");
                Identifier id = rawId.isEmpty() ? null : Identifier.tryParse(rawId);
                int trackLevel = entry.getInt("level", 0);
                long progress = entry.getLong("progress", 0L);
                if (id == null || trackLevel < 0 || trackLevel > ProgressionTrack.MAX_LEVEL
                        || progress < 0 || (trackLevel == ProgressionTrack.MAX_LEVEL && progress != 0)) {
                    continue;
                }
                ProgressionTrack track = new ProgressionTrack(trackLevel, progress);
                if (!track.equals(ProgressionTrack.INITIAL)) tracks.put(id, track);
            }
        });
        rewardClaims.clear();
        view.getOptionalListReadView("reward_claims").ifPresent(entries -> {
            for (ReadView entry : entries) {
                String rawId = entry.getString("id", "");
                String rawChoice = entry.getString("choice", "");
                Identifier id = rawId.isEmpty() ? null : Identifier.tryParse(rawId);
                Identifier choice = rawChoice.isEmpty() ? null : Identifier.tryParse(rawChoice);
                if (id != null && choice != null) {
                    rewardClaims.putIfAbsent(id, new RewardClaim(choice, entry.getBoolean("retracted", false)));
                }
            }
        });
    }

    @Override
    public void writeData(WriteView view) {
        view.putInt("level", level);
        view.putLong("experience", experience);
        view.putLong("kills", kills);
        view.putLong("deaths", deaths);
        WriteView.ListView entries = view.getList("tracks");
        tracks.forEach((id, track) -> {
            WriteView entry = entries.add();
            entry.putString("id", id.toString());
            entry.putInt("level", track.level());
            entry.putLong("progress", track.progress());
        });
        WriteView.ListView claims = view.getList("reward_claims");
        rewardClaims.forEach((id, claim) -> {
            WriteView entry = claims.add();
            entry.putString("id", id.toString());
            entry.putString("choice", claim.choiceId().toString());
            entry.putBoolean("retracted", claim.retracted());
        });
    }
}