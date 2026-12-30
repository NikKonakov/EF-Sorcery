package com.sorcery.epicfightsorcery.effects.moments;

/**
 * What has just happened, for the picture of it ({@link SpecialFxPayload}). A new one goes to the end,
 * gets its method in {@link SpecialFx} and raises the version in {@code core/network/SorceryPayloads}: a
 * packet carries the place in this list.
 */
public enum FxMoment {
    /** A parry has moved cursed energy into the Focus. The strength is how much of a whole Focus it was. */
    FOCUS_FILLED,
    /**
     * A foot has pushed off so hard that the floor cracks under it. The place lies in the block under the foot, and the
     * reach is how many blocks crack. The one moment here without cursed energy.
     */
    FLOOR_CRACKED,
    /** The stance is complete, also one that charged nothing: the energy round his body runs into his fists. */
    ENERGY_GATHERED,
    /** Cursed energy bursts out of both fists, on the plain style's way into the stance. */
    ENERGY_BREAKS_OUT,
    /** A player has reached a new step of his style. */
    NEW_STEP,
    /** The hold of a Black Flash is over and the first target flies far. */
    FLASH_THROWS,
    /** The hold is over and the first target is too heavy to fly: the energy stays in him. The direction is that of the blow. */
    FLASH_STAYS_IN,
    /** The hold is over and the first target is a body that nothing moves: the energy goes through it. The direction is that of the blow, the reach how far. */
    FLASH_GOES_THROUGH,
    /** The hold is over and the ground breaks under the first target, who stays where he is. The reach is how far. */
    FLASH_BREAKS_GROUND,
    /** The first target carries the mark of a Black Flash from now on, for the length of the moment; 0 = he carries none. */
    FLASH_MARKS,
    /** A dash or a dodge was a perfect one. The first target is whose blow went past. */
    DODGED_IN_TIME,
    /** The energy of a blow leaves the back of whom it met. The place is his middle; direction, reach and both widths are those of the rule. */
    BURSTS_THROUGH,
    /** The energy key went on for a blow that will really carry energy; heard at the same time. */
    FOCUS_CALLED,
    /** A skill of cursed energy with a wind-up begins; the energy is on its way into the limb. */
    SKILL_BEGINS,
    /** An Outburst has landed. The place is the middle of its floor, the reach that of the rule, the targets whom it meets. */
    OUTBURST,
    /** The thorns in his guard have hurt the first target. */
    THORNS,
    /** He has broken free of a stun; for the length of the moment no blow stuns him. */
    BROKE_FREE,
    /** His dash is the quick one. */
    QUICK_LEGS,
    /** His parry has led the blow of the first target into the second. For the length of the moment those two fight each other. */
    BLOW_LED_AWAY,
    /** A wall sends the first target back to him. The direction is the one in which he flew into it. */
    CAME_BACK,
    /**
     * He lives on borrowed time. The first target is whom he owes, the blow how many blows, the strength how much of his bar is left
     * and the length how long it lasts; sent again as long as that goes on. With 0 blows the debt is paid.
     */
    OWES_BLOWS,
    /** The floor cracks widely and stones fly out of it. The place lies in the block under the middle, the reach is that of the cracks. */
    FLOOR_BURSTS,
    /** A blow has gone through the first target and scratched the others. */
    PIERCED,
    /** A parried shot, the first target, stops at his arm and flies off into the second one in a moment. The place is where his arm meets it, the direction the way to that one and the reach how fast it will fly. */
    SHOT_TURNS_ROUND,
    /** A wave of energy runs over the floor from the place to the reach, and is there at the end of the moment. */
    ENERGY_RUNS_OUT,
    /** Energy stands on the floor at this reach from the place for the length of the moment: the edge of something that still counts there. */
    ENERGY_STANDS,
    /** His raised arms have stopped a blow of the first target. The strength is 1 when cursed energy has paid for it; there is none in the next two. */
    BLOW_BLOCKED,
    /** He has parried a blow of the first target. The strength is 1 when it goes past him and no arm meets it. */
    BLOW_PARRIED,
    /** He has stopped a shot, the first target. The place is where an arm meets it and the direction where it is sent, none when he gets out of its way; the strength is 1 for a parry and 0 for a block. */
    SHOT_STOPPED,
    /** In the cursed jump the sole of one leg meets the air and throws him up. The blow is 0 for the right leg and 1 for the left. */
    AIR_PUSH,
    /** A blow goes through the first target, a tiny mob, who is taken out of the world right after it. The direction is that of the blow; the blow is 0 for a fist and 1 for a foot. */
    TORN_APART,
    /** He winds up for a heavy special that can still be broken off. The action is its clip and the length is until the blow begins. */
    WINDS_UP,
    /** The blow of a special begins, whether it meets somebody or not. The action is its clip, the shape says what it does to the air, and the reach is that of the dust where he comes down after a leap, 0 for none. */
    BLOW_GOES,
    /** The first target tears off and flies away from a blow, when the length is over. */
    IS_THROWN,
    /** The first target is stopped by a wall. The place is on the face of the wall and the direction leads away from it. */
    HITS_WALL,
    /** He drives the first target before him for the length of the moment. */
    DRIVES_AHEAD,
    /** He has waited for a blow, and the first target has struck. The blow is 0 when his body takes it and 1 when it goes past him. */
    WAS_READY,
    /** The guard has kept a part of the blow of the first target. */
    BLOW_KEPT,
    /** What the guard had kept bursts out ahead: the reach is how far, the end width how wide it is there. */
    PULSE_BURSTS,
    /** The first target has struck the guard and is slow from now on. */
    IS_SLOWED,
    /** A blow with energy closes round the first target and wears down what he holds against it. */
    IS_CRUSHED,
    /** His fist grows beyond his arm and meets the first target. */
    FIST_GROWS,
    /** An Implosion pulls the targets to the place; the reach is how far it goes. */
    PULLED_TOGETHER,
    /** He breaks free and goes through bodies for a moment: an image of him stays behind. */
    SLIPS_AWAY,
    /** A seal in the air behind the first target sends him back; the direction is the way he flew. */
    SEAL_THROWS_BACK,
    /** A wall holds the first target for the ticks of the moment; the direction is the way he flew into it. */
    PINNED_TO_WALL,
    /** The first target is a shot he has parried: it stops at his arm, the place, and waits at his shoulder for the rest of the moment. */
    SHOT_KEPT,
    /** That shot flies off with his blow. It is a new one, the first target, and it starts at the place; the direction is its way. */
    KEPT_SHOT_GOES,
    /** A shot that turned round at his arm leaves with these others beside it, all from the place. */
    SHOT_SCATTERS,
    /** The player has drawn a ring on the ground: the place is its middle, the reach its edge, and it lies there for the whole moment. */
    RING_DRAWN,
    /** That ring has parried something, at the place on its edge; the direction is the way out. From here on it only keeps effects off. */
    RING_PARRIES,
    /** A shroud of cursed energy lies round the player for the ticks of the moment; 0 = it is taken back. */
    SHROUDED,
    /**
     * Only for his own game: he senses the targets through walls for the ticks of the moment. The place is the nearest Cursed mob and the reach how far
     * away it is, 0 when there is none.
     */
    SENSES,
    /** The ground round the place has become a mire that holds enemies, as far as the reach and for the ticks of the moment. */
    MIRE,
    /** He leaves an image that enemies go for. The target is the decoy, and the image stands as long as that is there. */
    LEAVES_AN_IMAGE
}
