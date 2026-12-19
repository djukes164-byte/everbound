package dev.everbound.core.progression;

import java.util.Optional;
import net.minecraft.util.Identifier;
import org.ladysnake.cca.api.v3.component.Component;

public interface PlayerProgression extends Component {
    int level();

    long experience();

    long kills();

    long deaths();

    void setLevel(int level);

    void setExperience(long experience);

    ProgressionTrack track(Identifier id);

    void setTrack(Identifier id, ProgressionTrack progress);

    Optional<RewardClaim> rewardClaim(Identifier rewardId);

    boolean tryClaimReward(Identifier rewardId, Identifier choiceId);

    boolean tryRetractReward(Identifier rewardId);

    void recordKill();

    void recordDeath();
}