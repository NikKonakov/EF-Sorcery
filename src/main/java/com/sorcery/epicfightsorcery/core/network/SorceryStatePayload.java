package com.sorcery.epicfightsorcery.core.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.FlashShown;
import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The one packet that carries Sorcery state from the server to clients (roadmap step 1.3), the
 * stance and "in combat" included.
 * <p>
 * A payload is a record plus a {@link StreamCodec}, which says how to write the record into the
 * network buffer and read it back. Reading must take the values in exactly the order they were
 * written; that is why {@link #write} and {@link #read} sit next to each other.
 *
 * @param entityId which player the state belongs to (the network id of the player entity)
 * @param view     the state itself
 */
public record SorceryStatePayload(int entityId, SorceryView view) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:state}. */
    public static final CustomPacketPayload.Type<SorceryStatePayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "state"));

    public static final StreamCodec<FriendlyByteBuf, SorceryStatePayload> STREAM_CODEC =
        StreamCodec.ofMember(SorceryStatePayload::write, SorceryStatePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeEnum(view.path());
        buffer.writeEnum(view.techniqueStage());
        buffer.writeBoolean(view.divergentFist());
        buffer.writeEnum(view.fightingStyle());
        buffer.writeEnum(view.styleStep());
        buffer.writeVarInt(view.entry());
        buffer.writeEnum(view.energy());
        buffer.writeEnum(view.flashShown());
        ZoneView zone = view.zone();
        buffer.writeBoolean(zone.isOn());
        if (zone.isOn()) {
            buffer.writeVarLong(zone.until());
            buffer.writeVarLong(zone.standsUntil());
            buffer.writeVarInt(zone.whole());
            buffer.writeEnum(zone.look());
        }
        buffer.writeBoolean(view.skillKey());
        buffer.writeBoolean(view.energyPays());
        JumpShown jump = view.jump();
        buffer.writeBoolean(!jump.equals(JumpShown.NONE));
        if (!jump.equals(JumpShown.NONE)) {
            buffer.writeVarInt(jump.pushesLeft());
            buffer.writeInt(jump.aimsAt());
            buffer.writeFloat(jump.chargedBefore());
        }
        // The two parts for the player's own client are optional: one boolean each says whether it follows.
        buffer.writeBoolean(view.own().isPresent());
        if (view.own().isPresent()) {
            SorceryView.Own own = view.own().get();
            buffer.writeFloat(own.cursedEnergy());
            buffer.writeFloat(own.focus());
            buffer.writeBoolean(own.inCombat());
            buffer.writeVarInt(own.opponents());
            FlashView flash = own.flash();
            buffer.writeFloat(flash.gauge());
            buffer.writeVarLong(flash.lockedUntil());
            buffer.writeVarInt(flash.lockTicks());
            buffer.writeBoolean(flash.asleep());
            EnumSet<FlashMove> usedUp = EnumSet.noneOf(FlashMove.class);
            usedUp.addAll(flash.usedUp());
            buffer.writeEnumSet(usedUp, FlashMove.class);
        }
        buffer.writeBoolean(view.progress().isPresent());
        if (view.progress().isPresent()) {
            SorceryView.Progress progress = view.progress().get();
            buffer.writeCollection(progress.ceSteps(), FriendlyByteBuf::writeEnum);
            buffer.writeCollection(progress.feats(), FriendlyByteBuf::writeResourceLocation);
            buffer.writeBoolean(progress.relicEaten());
            buffer.writeBoolean(progress.pathChosen());
            buffer.writeBoolean(progress.unseenProgress());
            buffer.writeBoolean(progress.awakeningUnseen());
            SorceryView.Style style = progress.style();
            buffer.writeVarInt(style.count());
            buffer.writeVarInt(style.goal());
            buffer.writeVarInt(style.combatMinutes());
            buffer.writeVarInt(style.combatMinutesGoal());
            buffer.writeBoolean(style.showAll());
            buffer.writeBoolean(style.chosen());
            buffer.writeCollection(style.specials(), (buf, special) -> {
                buf.writeUtf(special.specialId());
                buf.writeVarInt(special.done());
                buf.writeVarInt(special.goal());
            });
            writeTree(buffer, progress.skillTree());
        }
    }

    private static void writeTree(FriendlyByteBuf buffer, SkillTree tree) {
        EnumSet<SkillNode> nodes = EnumSet.noneOf(SkillNode.class);
        nodes.addAll(tree.nodes());
        buffer.writeEnumSet(nodes, SkillNode.class);
        EnumSet<SkillVariation> variations = EnumSet.noneOf(SkillVariation.class);
        variations.addAll(tree.variations());
        buffer.writeEnumSet(variations, SkillVariation.class);
        EnumSet<AncientVow> vows = EnumSet.noneOf(AncientVow.class);
        vows.addAll(tree.vows().found());
        buffer.writeEnumSet(vows, AncientVow.class);
        buffer.writeOptional(tree.vows().kept(), FriendlyByteBuf::writeEnum);
        buffer.writeBoolean(tree.firstReshuffleUsed());
    }

    private static SkillTree readTree(FriendlyByteBuf buffer) {
        return new SkillTree(buffer.readEnumSet(SkillNode.class), buffer.readEnumSet(SkillVariation.class),
            new Vows(buffer.readEnumSet(AncientVow.class), buffer.readOptional(in -> in.readEnum(AncientVow.class))), buffer.readBoolean());
    }

    private static SorceryStatePayload read(FriendlyByteBuf buffer) {
        int entityId = buffer.readVarInt();
        SorceryPath path = buffer.readEnum(SorceryPath.class);
        TechniqueStage stage = buffer.readEnum(TechniqueStage.class);
        boolean divergentFist = buffer.readBoolean();
        FightingStyle fightingStyle = buffer.readEnum(FightingStyle.class);
        StyleStep styleStep = buffer.readEnum(StyleStep.class);
        int entry = buffer.readVarInt();
        EnergyShown energy = buffer.readEnum(EnergyShown.class);
        FlashShown flashShown = buffer.readEnum(FlashShown.class);
        ZoneView zone = buffer.readBoolean() ? new ZoneView(buffer.readVarLong(), buffer.readVarLong(), buffer.readVarInt(), buffer.readEnum(ZoneLook.class)) : ZoneView.NONE;
        boolean skillKey = buffer.readBoolean();
        boolean energyPays = buffer.readBoolean();
        JumpShown jump = buffer.readBoolean() ? new JumpShown(buffer.readVarInt(), buffer.readInt(), buffer.readFloat()) : JumpShown.NONE;
        Optional<SorceryView.Own> own = buffer.readBoolean()
            // Java works arguments out from left to right, so they are read in the order they were written.
            ? Optional.of(new SorceryView.Own(buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(), buffer.readVarInt(),
                new FlashView(buffer.readFloat(), buffer.readVarLong(), buffer.readVarInt(), buffer.readBoolean(), buffer.readEnumSet(FlashMove.class))))
            : Optional.empty();
        Optional<SorceryView.Progress> progress = Optional.empty();
        if (buffer.readBoolean()) {
            List<CeStep> stepList = buffer.readList(buf -> buf.readEnum(CeStep.class));
            List<ResourceLocation> featList = buffer.readList(FriendlyByteBuf::readResourceLocation);
            boolean relicEaten = buffer.readBoolean();
            boolean pathChosen = buffer.readBoolean();
            boolean unseenProgress = buffer.readBoolean();
            boolean awakeningUnseen = buffer.readBoolean();
            SorceryView.Style style = new SorceryView.Style(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readList(buf -> new SorceryView.SpecialCount(buf.readUtf(), buf.readVarInt(), buf.readVarInt())));
            EnumSet<CeStep> steps = EnumSet.noneOf(CeStep.class);
            steps.addAll(stepList);
            progress = Optional.of(new SorceryView.Progress(steps, new LinkedHashSet<>(featList), relicEaten, pathChosen,
                unseenProgress, awakeningUnseen, style, readTree(buffer)));
        }
        return new SorceryStatePayload(entityId, new SorceryView(path, stage, divergentFist, fightingStyle, styleStep, entry, energy, flashShown, zone, skillKey, energyPays, jump, own, progress));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
