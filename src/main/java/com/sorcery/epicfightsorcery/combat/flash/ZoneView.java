package com.sorcery.epicfightsorcery.combat.flash;

/**
 * What everybody who sees a player is told about his Zone: how long it still lasts. It travels in {@code SorceryView}, also to the
 * other players, because what is seen of the Zone on his body counts its seconds for all of them.
 * <p>
 * It holds moments and not the ticks that are left: that number would be another one every tick, and the state would be sent
 * twenty times a second. So a message goes out only when something happens: the Zone begins, a blow takes time from it, a further
 * Black Flash lengthens it, its clock goes on after that one's picture, it ends. In between every game counts by itself with
 * the clock of the level ({@code level.getGameTime()}).
 * <p>
 * No Minecraft import.
 *
 * @param until       the game time at which the Zone ends; 0 when he is not in it
 * @param standsUntil the game time until which its clock stands, because the picture of a further Black Flash does; 0 when it runs, {@link #NEVER} when
 *                    it stands for good, for a tester
 * @param whole       what the time that is left is measured against, in ticks ({@link ZoneModel#whole})
 * @param look        what it looks like on his body, as he chose
 */
public record ZoneView(long until, long standsUntil, int whole, ZoneLook look) {

    /** He is in no Zone. */
    public static final ZoneView NONE = new ZoneView(0L, 0L, 0);

    /** A Zone with the look of somebody who never chose one. */
    public ZoneView(long until, long standsUntil, int whole) {
        this(until, standsUntil, whole, ZoneLook.SPIKES);
    }

    /** A game time that no world reaches: 1700 years. A picture still counts in parts of a tick from it. */
    static final long NEVER = 1L << 40;

    static ZoneView of(ZoneState zone, long now) {
        if (!zone.isIn()) {
            return NONE;
        }
        if (zone.isEndless()) {
            return new ZoneView(NEVER + zone.ticksLeft(), NEVER, zone.whole());
        }
        int stands = zone.standsTicks();
        return new ZoneView(now + stands + zone.ticksLeft(), stands > 0 ? now + stands : 0L, zone.whole());
    }

    /** The same Zone with this look. Outside the Zone there is none to tell about. */
    ZoneView with(ZoneLook chosen) {
        return isOn() ? new ZoneView(until, standsUntil, whole, chosen) : this;
    }

    /** Is he in the Zone, as far as this game was told? */
    public boolean isOn() {
        return until > 0L;
    }

    /** Does it last until a tester takes it away? */
    public boolean isEndless() {
        return standsUntil == NEVER;
    }

    /**
     * Seconds until the Zone ends. They stay the same while its clock stands.
     *
     * @param now the game time of the level, with the part of the tick that has passed when a picture asks
     */
    public float secondsLeft(double now) {
        return (float) (ticksLeft(now) / FlashModel.TICKS);
    }

    /** The share of the Zone that is left, 1 when it has just begun or a further Black Flash has filled it again, and 0 outside it. */
    public float left(double now) {
        return ZoneModel.left(ticksLeft(now), whole);
    }

    private double ticksLeft(double now) {
        return isOn() ? Math.max(0.0, until - Math.max(now, standsUntil)) : 0.0;
    }
}
