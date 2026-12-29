package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own sounds, the author's picks. Which files an event plays, one of them at random,
 * is in {@code assets/epicfight_sorcery/sounds.json}.
 * <p>
 * Epic Fight plays a hit always at the same volume and pitch, so what varies has to be the files: an
 * event that comes often has two or three. The files are as loud as Epic Fight's own, so they need no volume.
 * <p>
 * Every file was made from scratch, in code: no recording, no library, nothing out of the anime.
 */
public final class SorcerySounds {

    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, EpicFightSorcery.MOD_ID);

    // Blows. "Quick" is the set of the light, fast styles and "massive" that of the heavy ones: effects/sound/BlowSounds.
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_LIGHT = sound("hit.quick_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_HEAVY = sound("hit.quick_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_SPECIAL = sound("hit.quick_special");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_LIGHT = sound("hit.massive_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_HEAVY = sound("hit.massive_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_SPECIAL = sound("hit.massive_special");
    /** One special only: Braced has taken a blow and answers with his fist into the belly. Dense, and the weight sinks in after it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_BODY = sound("hit.massive_body");
    /** One special only: Braced's whole arm goes across the chest of everyone at his side. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_SWEEP = sound("hit.massive_sweep");
    /** A heavy kick, whatever the style: the sole, and the body behind it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_KICK = sound("hit.massive_kick");
    /** A shin that whips in: the leaps of Folding's chase. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_KICK = sound("hit.quick_kick");
    /** The heavy kicks of the light styles: a dry slap of the sole and the shin bone behind it. Shorter and higher than the kick of the heavy styles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_SOLE = sound("hit.quick_sole");
    /** A fist of the light styles with a whole leap or run behind it: the crack of the knuckles, and a body that gives way. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_SMASH = sound("hit.quick_smash");
    /** The Trickster's forehead: bone on bone, hardly any low end. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_QUICK_BONE = sound("hit.quick_bone");
    /** A blow of the heavy styles from above, into the floor: the enemy has nowhere to go, so all of it goes into the stone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_SMASH = sound("hit.massive_smash");
    /** Base's crossed forearms and the body behind them: two bodies meet, broad and dull. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_MASSIVE_RAM = sound("hit.massive_ram");
    /** Final Blow alone: a crack, the shock and a second of depth. Nothing else is as long. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_FINAL = sound("hit.final");
    /** Under the hit of a heavy special: depth in two pushes, and no hit in it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT_WEIGHT = sound("impact.weight");
    /** Under a strong special that throws nobody off his feet by itself: one deep push into the ground. Kin to the weight, and shorter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT_DEPTH = sound("impact.depth");
    /** Whoever a heavy special throws tears off: a soft gust. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT_THROWN = sound("impact.thrown");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_QUICK_LIGHT = sound("swing.quick_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_QUICK_HEAVY = sound("swing.quick_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_MASSIVE_LIGHT = sound("swing.massive_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_MASSIVE_HEAVY = sound("swing.massive_heavy");
    /** The same arm on its way: slow, deep air. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_MASSIVE_SWEEP = sound("swing.massive_sweep");
    /** He runs up for an attack out of a run, whatever the style: low air and cloth, over when the blow lands. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_RUSH = sound("swing.rush");

    // A special can be broken off in its wind-up and not in its blow, and one hears which it is: combat/special/WindUpSound.
    /** Breath and cloth rise for 0.3 seconds and stop dead. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDUP_SHORT = sound("windup.short");
    /** The same for 0.75 seconds, with more weight in it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDUP_LONG = sound("windup.long");
    /** Two seconds for the one blow that nothing breaks off from the press on: a dense hum with a heartbeat in it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDUP_FINAL = sound("windup.final");
    /**
     * Over that hum, which is too deep for small speakers: a tone that rises and a breath that grows. It ends a tenth of a second
     * before the hum's file does, the moment of silence before the blow.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDUP_FINAL_CHARGE = sound("windup.final_charge");
    /** And a heart in that tone that quickens. The agent's idea, so it has a switch of its own. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDUP_FINAL_HEART = sound("windup.final_heart");
    /** The blow begins: air that is loudest at once. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_BLOW_LIGHT = sound("swing.blow_light");
    /** The same for a blow with weight: lower and longer. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_BLOW_HEAVY = sound("swing.blow_heavy");
    /** The same moment for a leg: cloth cracks, and the air is torn over a longer way than by a fist. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_LEG_LIGHT = sound("swing.leg_light");
    /** The same for a kick with weight. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING_LEG_HEAVY = sound("swing.leg_heavy");

    // He comes down again after a special that has lifted him: combat/special/ComesDownSound. In the times of a clip nobody else can know it.
    /** A light style on his feet: two dry soles, one after the other. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LAND_QUICK = sound("land.quick");
    /** A heavy style on his feet: both at once, and grit under them. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LAND_MASSIVE = sound("land.massive");
    /** Any style on his back or his side: cloth and a body. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LAND_BODY = sound("land.body");

    /** The second impact of three cells or more, as a heavy special has: one drum with a long tail. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SECOND_IMPACT_WHOLE = sound("second_impact.whole");
    /** The second impact of about half a Focus: a burst from inside. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SECOND_IMPACT_HALF = sound("second_impact.half");
    /** The same burst, shorter, for a third or a quarter: several of them follow each other closely. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SECOND_IMPACT_PART = sound("second_impact.part");

    /** The floor cracks under a blow, less than 1.5 blocks wide. It lies under the hit and is quieter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLOOR_CRACK_SMALL = sound("floor.crack_small");
    /** The same from 1.5 blocks on: lower, and the crumbs fall longer. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLOOR_CRACK_BIG = sound("floor.crack_big");

    // The Zone of two styles, one sound for the whole move, also when nobody stands near. The enemies have their hits on top.
    /** The heavy style claps his palms together, and the air rolls outwards. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_CLAP = sound("zone.clap");
    /** The aggressive style drives his fist into the floor, and the slab gives way under it. The crack itself is {@link #FLOOR_CRACK_SMALL}. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_FLOOR = sound("zone.floor");

    /** Bare forearms stop a blow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_PLAIN = sound("block.plain");
    /** The same, and cursed energy pays for it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_CHARGED = sound("block.charged");
    /** A raised guard is broken: the knock of the block, and thick glass that cracks and falls in ever fewer, lower shards. The author's pick. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_BROKEN = sound("block.broken");
    /** The plain style's answer stance catches a blow: the knock of the block, a little lower, and the dry grind of both soles as the blow pushes him back. No ring. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK_ANSWER_CATCH = sound("block.answer_catch");

    /** A parry that has worked: wood and iron. It rings, and nothing else in a guard does. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY_HIT = sound("parry.hit");
    /** The same, small and dry, for an arrow or another shot. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY_SHOT = sound("parry.shot");
    /**
     * The Trickster's parry of what comes from far: he gets out of its line and nothing meets his arm, so nothing rings. Air that rushes past,
     * its pitch rising until it is cut off, and a soft snap of cloth. Unlike the clicks of a perfect dodge, so the two are told apart by ear.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY_SLIP = sound("parry.slip");
    /** The same for a shot. An event of its own, so that the test menu can bring back the sound that belongs to a parried shot. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY_SLIP_SHOT = sound("parry.slip_shot");

    /** Epic Fight's own Step, when a Sorcerer has it on. The dash and the dodges of his style have the sounds of the feet below. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DASH_STEP = sound("dash.step");
    /** A movement too fast to follow, such as the leap that ends behind the enemy. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DASH_SWIFT = sound("dash.swift");

    // The feet in a dash or dodge, light and heavy styles: effects/sound/FootSounds.
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE_QUICK_PUSH = sound("dodge.quick_push");
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE_QUICK_LAND = sound("dodge.quick_land");
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE_MASSIVE_PUSH = sound("dodge.massive_push");
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE_MASSIVE_LAND = sound("dodge.massive_land");
    /**
     * A perfect dodge, the author's pick of two: the blow rattles through the white plates, five dry ticks that come ever sooner,
     * and a soft knock as they come home to him. One for all styles; as loud as the feet of the dodge and far below a parry, because
     * the Trickster hears it at every blow he dodges. The clients play it with the picture ({@code client/fx/SpecialFxClient}).
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE_PERFECT = sound("dodge.perfect");

    /** The stance on entering battle mode begins. Drawn for its usual 1.5 seconds. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BATTLE_MODE_ENTER = sound("battle_mode.enter");
    /** The stance is complete. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BATTLE_MODE_READY = sound("battle_mode.ready");

    /** The energy key goes on and the next blow really carries Focus: a small bowl. Heard very often, so it is short and soft. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FOCUS_ON = sound("focus.on");
    /** The same bowl once more, as the short second impact lands: by itself that one is close to a heavy fist. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SECOND_IMPACT_FOCUS = sound("second_impact.focus");
    /** The energy key goes on and the next blow will carry nothing: a quiet dull knock in place of silence, for him alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FOCUS_REFUSED = sound("focus.refused");
    /**
     * The special key is pressed and that special still waits for its cooldown: two dull knocks, the second lower, for him alone. Kin to
     * the knock of the energy key, and told from it by its rhythm: one knock is "no Focus", two are "the special is not ready".
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECIAL_NOT_READY = sound("special.not_ready");

    // The voice of cursed energy, the same wherever it is spent (effects/sound/EnergyVoice): two low tones that grind on each other, in smoke.
    // Lower than the bowl of the Focus and without its ring: the author wants the two to be told apart.
    /** At a guard, or as it holds a shot: it is there at once and sinks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_HOLD = sound("energy.voice_hold");
    /** It flares up, as the quick dash begins or energy goes into a stone, through an enemy or into the sweep of an Outburst. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_FLARE = sound("energy.voice_flare");
    /** Focus goes into a special in the middle of it and makes it another one: the voice closes like a fist. It lies under the blow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_STRIKE = sound("energy.voice_strike");
    /** A short breath under a foot, where a print of energy stays. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_PUFF = sound("energy.voice_puff");
    /** It bursts out: an Outburst lands, he breaks free. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_BURST = sound("energy.voice_burst");
    /** His skill key lights the energy on his forearms: a short rise of the voice. For him alone, played by his client. The author's pick of three. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_KEY_ON = sound("energy.key_on");
    /** His skill key puts that energy out: the same voice, falling. For him alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_KEY_OFF = sound("energy.key_off");
    /** A deep push under the burst of the cursed jump. The game plays it louder and lower the fuller the charge ({@code energy/skills/CursedJumpRules}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_JUMP_LOW = sound("energy.jump_low");
    /** The same burst in the way into the plain style's stance. Its own name, because a game with the voice switched off plays the bowl of the Focus there. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENERGY_VOICE_STANCE = sound("energy.voice_stance");

    /** The gauge of Black Flash has locked and its moves are ready: air is drawn in and cut off, then two dry knocks. For him alone. The author's pick. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_READY = sound("flash.ready");
    /** A Black Flash lands: one dry crack, and thunder that breaks apart into pieces, each later and lower, with a heavy low end under it. The author's pick. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_HIT = sound("flash.hit");
    /**
     * One of the sparks that strike over the picture just before a Black Flash: a short crack and the buzz of a discharge. One file for all of
     * them; each is played a little higher than the one before, and the last one always the same, whatever their number.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_SPARK = sound("flash.spark");

    // The second set, in the manner of the show. The client puts it in the place of the first one, or into its silence (client/fx/SoundMoment).
    /** A spark before a Black Flash: a torn snap. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_SPARK = sound("set2.spark");
    /** A Black Flash lands: a breath in reverse, a moment of near silence, then a dry crack, one very low blow and a crackle that breaks off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_HIT = sound("set2.hit");
    /** Its rings snap open, one after the other. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_RINGS = sound("set2.rings");
    /** Whoever it has struck tears off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_THROW = sound("set2.throw");
    /** The world draws back, a heart beats once, and the air is cold and clear. For the player in the Zone alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_ZONE_BEGINS = sound("set2.zone_begins");
    /** The world comes back. For him alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_ZONE_ENDS = sound("set2.zone_ends");
    /** A special has its Focus: the energy is pulled in and closes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_FOCUS_GOES_IN = sound("set2.focus_goes_in");
    /** The last blow of a special with Focus lands: over the blow's own sound. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SET2_FOCUS_LANDS = sound("set2.focus_lands");

    // The music of the Zone after a Black Flash: client/ZoneMusic. The mod's own piece; a resource pack may put another in its place (docs/content/zone-music.md).
    /** Once, when the Zone begins. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_MUSIC_START = sound("music.zone.start");
    /** From the same moment on, again and again while it lasts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_MUSIC_LOOP = sound("music.zone.loop");
    /** Once, when it is over. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_MUSIC_END = sound("music.zone.end");

    private SorcerySounds() {
    }

    /** "Variable range": heard for 16 blocks, the game's usual distance. */
    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return REGISTRY.register(name, SoundEvent::createVariableRangeEvent);
    }
}
