package dev.everbound.core.client;

import dev.everbound.core.progression.PlayerProgression;
import dev.everbound.core.progression.ProgressionComponents;
import dev.everbound.core.progression.ProgressionTrack;
import dev.everbound.core.skill.SkillTree;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class SkillTreeScreen extends BaseOwoScreen<FlowLayout> {
    private static final Identifier EMBLEM = Identifier.of("everbound_core", "textures/gui/survivor_emblem.png");
    private final List<SkillButton> skills = new ArrayList<>();
    private LabelComponent points;
    private LabelComponent progress;
    private int ticks;

    public SkillTreeScreen() {
        super(Text.literal("Everbound Skills"));
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, UIContainers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout root) {
        skills.clear();
        root.surface(Surface.flat(0xC0080C14));
        root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
        FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(280), Sizing.fill(90));
        card.padding(Insets.of(8));
        card.gap(4);
        card.surface((graphics, c) -> {
            graphics.drawGradientRect(c.x(), c.y(), c.width(), c.height(), 0xF0203040, 0xF0203040, 0xF009111A, 0xF009111A);
            graphics.drawRectOutline(c.x(), c.y(), c.width(), c.height(), 0xFF70C8B6);
        });

        FlowLayout header = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.fixed(36));
        header.gap(8);
        header.verticalAlignment(VerticalAlignment.CENTER);
        var emblem = UIComponents.texture(EMBLEM, 0, 0, 64, 64, 64, 64).blend(true);
        emblem.sizing(Sizing.fixed(32), Sizing.fixed(32));
        header.child(emblem);
        FlowLayout heading = UIContainers.verticalFlow(Sizing.expand(), Sizing.content());
        heading.gap(2);
        LabelComponent title = UIComponents.label(Text.literal("PATH OF THE SURVIVOR"));
        title.color(Color.ofRgb(0x70C8B6));
        title.shadow(true);
        heading.child(title);
        points = UIComponents.label(Text.literal("Waiting for player data..."));
        heading.child(points);
        header.child(heading);
        card.child(header);
        progress = UIComponents.label(Text.literal(""));
        progress.maxWidth(255);
        progress.color(Color.ofRgb(0xD8C993));
        card.child(progress);

        FlowLayout body = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content());
        body.gap(4);
        body.margins(Insets.right(5));
        section(body, "COMBAT  |  Vitality > Momentum / Sustenance");
        skill(body, "Vitality", "Heal one heart on a credited kill.", "vitality", SkillTree.VITALITY, null, null);
        skill(body, "Momentum", "Speed I for 8 seconds on a credited kill.", "momentum", SkillTree.MOMENTUM, SkillTree.VITALITY, "Vitality");
        skill(body, "Sustenance", "Restore hunger on a credited kill.", "sustenance", SkillTree.SUSTENANCE, SkillTree.VITALITY, "Vitality");
        section(body, "GATHERING  |  Miner > Spelunker; Forager");
        skill(body, "Miner", "Breaking base stone grants Haste I for 6 seconds.", "miner", SkillTree.MINER, null, null);
        skill(body, "Spelunker", "Breaking base stone grants Night Vision for 12 seconds.", "spelunker", SkillTree.SPELUNKER, SkillTree.MINER, "Miner");
        skill(body, "Forager", "Harvesting a mature crop restores 1 hunger.", "forager", SkillTree.FORAGER, null, null);
        card.child(UIContainers.verticalScroll(Sizing.fill(100), Sizing.expand(), body));
        card.child(UIComponents.button(Text.literal("Close"), button -> this.close()));
        root.child(card);
        refresh();
    }

    private void section(FlowLayout body, String name) {
        LabelComponent label = UIComponents.label(Text.literal(name));
        label.color(Color.ofRgb(0xE2C979));
        label.maxWidth(240);
        body.child(label);
    }

    private void skill(FlowLayout body, String name, String description, String command, Identifier id, Identifier prerequisite, String prerequisiteName) {
        LabelComponent detail = UIComponents.label(Text.literal(description));
        detail.maxWidth(240);
        detail.color(Color.ofRgb(0xB2C6C5));
        body.child(detail);
        ButtonComponent button = UIComponents.button(Text.literal(name), b -> {
            var network = MinecraftClient.getInstance().getNetworkHandler();
            if (network != null) network.sendChatCommand("everbound_skill " + command);
        });
        button.renderer(ButtonComponent.Renderer.flat(0xFF275B52, 0xFF397D6C, 0xFF29383C));
        button.horizontalSizing(Sizing.fill(100));
        body.child(button);
        skills.add(new SkillButton(button, name, id, prerequisite, prerequisiteName));
    }

    @Override
    public void tick() {
        super.tick();
        if (points != null && ++ticks % 5 == 0) refresh();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void refresh() {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        PlayerProgression data = ProgressionComponents.PROGRESSION.get(player);
        ProgressionTrack harvests = data.track(SkillTree.HARVESTS);
        setText(points, "Available points: " + SkillTree.availablePoints(data));
        setText(progress, "Kills: " + data.kills() + " (1 point / 5, max 3)\nHarvest points: "
                + Math.min(3, harvests.level()) + "/3" + (harvests.level() >= 3 ? " (max)" : " | next: " + harvests.progress() + "/10 crops"));
        for (SkillButton skill : skills) {
            boolean unlocked = SkillTree.unlocked(data, skill.id());
            boolean ready = skill.prerequisite() == null || SkillTree.unlocked(data, skill.prerequisite());
            skill.button().active(!unlocked && ready && SkillTree.availablePoints(data) > 0);
            String text = skill.name() + (unlocked ? "  -  UNLOCKED" : !ready ? "  -  REQUIRES " + skill.prerequisiteName() : SkillTree.availablePoints(data) > 0 ? "  -  UNLOCK (1 POINT)" : "  -  NEEDS 1 POINT");
            if (!skill.button().getMessage().getString().equals(text)) skill.button().setMessage(Text.literal(text));
        }
    }

    private static void setText(LabelComponent label, String text) {
        if (!label.text().getString().equals(text)) label.text(Text.literal(text));
    }

    private record SkillButton(ButtonComponent button, String name, Identifier id, Identifier prerequisite, String prerequisiteName) {}
}