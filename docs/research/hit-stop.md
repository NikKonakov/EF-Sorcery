# Hit-stop: what other addons do, and what the mod does

As of Dec 26, 2026. Epic Fight 21.17.3 (source commit `48910370`). Read from source; nothing here was seen in game.

**Pick: only the picture is held, on every client, and it catches up by itself. The fight's own clocks never stop.**

1. [What the author asked for](#1-what-the-author-asked-for)
2. [Where the idea comes from](#2-where-the-idea-comes-from)
3. [Why not Epic Fight's pause](#3-why-not-epic-fights-pause)
4. [How ours works](#4-how-ours-works)
5. [The scale](#5-the-scale)
6. [Known limits](#6-known-limits)
7. [Sources](#7-sources)

## 1. What the author asked for

"The stronger the attack, the stronger its impact." Attacks of the black lightning (Black Flash) should have many times the impact of standard ones. His reference was the addon Epic Fight: Indestructible.

## 2. Where the idea comes from

**Indestructible has no hit-stop. Its sister addon Impactful, by the same author, has it.**

| Addon | What it is | Source and licence |
|---|---|---|
| [Epic Fight: Indestructible](https://github.com/Cyber2049/Epic-Fight---Indestructible) | Behaviour of mobs through data packs: guard, stamina, stun shield | Public, the repository's licence file is GPL-3.0, the CurseForge page says LGPL-3.0 |
| [Epic Fight: Impactful](https://github.com/Cyber2049/Epic-Fight-Impactful) | Hit-stop, screen shake, radial blur | Public for Minecraft 1.20.1 (Forge), the CurseForge page says LGPL-3.0. A fork for 1.21.1 on NeoForge exists; its page links the same 1.20.1 repository |

How Impactful does it, from its source at `8c24d3f` (`AttackAnimationMixin`, `ImpactfulCap`):

- A mixin into `AttackAnimation.getPlaySpeed` multiplies the clip's speed by a small number for some calls after a hit.
- The length and the speed are read from a data pack, one entry per weapon category or per attack clip and strike.
- **Only the attacking player is slowed.** The target is not held, and a mob's hit on the player holds nobody.
- The clip really runs slower, so the attack takes longer, on the server too.

None of its code is used here. The mod's code was written from scratch, and it works in another way.

## 3. Why not Epic Fight's pause

`LivingEntityPatch.pauseAnimator(HARD_PAUSE, true)` was the plan in `vfx-guide.md` and in the unbuilt draft `vfx/reference-src/.../HitStop.java`. Reading the code showed four faults:

| Fault | Where |
|---|---|
| The held picture would tremble. A paused `ClientAnimator` skips its tick, but the pose is still blended from the last tick's time to this tick's time in every picture, so the same twentieth of a second plays over and over | `ClientAnimator.tick`, `AnimationPlayer.getCurrentPose` |
| Stuns and the moment the next punch may start are read from the clip's clock. Stopping the clock makes both longer | `ServerAnimator.getEntityState`, `AttackAnimation.bindPhaseState` |
| Knockback goes on: the target slides away in a frozen pose | the pause touches only the clip |
| Somebody has to end the pause. A target that dies, leaves or changes dimension in between can stay frozen | `setHardPause` has no timer |

## 4. How ours works

1. **The server sees the hit** (`combat/hitstop/HitStop`): a player's melee hit from `energy/focus/CursedEnergy.afterHitDealt`, the second impact from `combat/divergent/DivergentFist.strike`, a mob's blow from Epic Fight's `TAKE_DAMAGE_POST`. It names the kind of hit by its place in the weapon's combo list, never by its damage, so a change of balance profile does not change the feel.
2. **It asks for a length** (`combat/hitstop/HitStopRules`) and sends one packet to everyone who sees the target.
3. **The client holds the picture** (`client/hitstop/HitStopClient`): the pose, through the mixin `mixin/client/ClientAnimatorMixin` at the end of `ClientAnimator.getPose(float)`, and the place of the target, through NeoForge's `RenderLivingEvent.Pre`.
4. **It begins when the blow has arrived** (Dec 26). The hit counts at the first touch, and then the arm or leg is still on its way, by up to a tenth of a second. The packet names the attacker's clip and the picture in which the limb is out (`combat/fist/StruckPicture`, worked out from the clip), and the client waits until its own screen shows it. So a delay on a server or a missing tick changes nothing. Until then the target already gives way, but stays in his place. A clip that is broken off on the way holds nobody.
5. **It catches up** in 0.05 to 0.15 seconds (`combat/hitstop/HoldTimeline`), fast at first and gently at the end.

What follows from that:

- Damage, stun length, knockback, the second impact's delay and the combo's input window are untouched. The server only reads the fight and sends a packet. `HitStopGameTests` checks that a hit takes the same health with and without it, and that Epic Fight's clip is neither paused nor moved.
- Nobody can stay frozen. A hold ends by its own clock on the client that draws it: 1 second at most for one hit, 2 for a Black Flash, and 0.15 to catch up.
- Several targets: every one of them is held, the attacker once per swing. Light hits are never added up; a heavier hit during a hold gets its full length.
- Outside battle mode a punch holds nobody, but a second impact it started still holds its target.
- A blocked hit holds nobody; the block has its own recoil.
- The hit that kills is held like any other, then the target falls.

## 5. The scale

Seconds, all in the config section `hitStop`. First guesses for the playtest.

| Hit | Hold | With a charge |
|---|---|---|
| Combo hit | 0.05 | 0.09 |
| A mob's blow on the player | 0.05 | |
| Sprint attack, air attack | 0.08 | 0.12 |
| Last hit of the combo | 0.09 | 0.13 |
| Second impact (only the target is held) | 0.15 | |
| Timed hit (not built yet) | 0.18 | |
| Special move, weapon skill: its last strike | 0.22 | 0.26 |
| Heavy special: Final Blow | 0.32 | 0.36 |
| Black Flash (postponed, only its place is kept) | 0.50 | |

Styles multiply it: Todo 1.3, Itadori 0.8, Mahito and the default style 1.0 (`style.<name>.hitStopStrength`). The first three hits of Todo's series have a number of their own since Dec 26, 2.6 (`style.todo.seriesHitStop`), and the last one is held 0.23 seconds at least (`style.todo.lastHoldSeconds`): his fist goes through the enemy, and the picture stops while it is in him. Specials are the exception: they have one length in every style.

**The heavy special does more than hold the picture** (Dec 25, `combat/special/HeavyImpact`). The target is held a tenth of a second after the touch, so that he is folded over by then, and let go together with the attacker, and his held picture shudders by 0.035 blocks, dying out (`HitStopRules.shudder`). And here the game waits too: the attacker's clip creeps on at a tenth of its speed for as long, the target's fall waits in its first picture, and the push comes when the wait is over. Both waits are a stretch of the clip's own time, worked out on every side from the config, so nobody has to end them. A client that hears of the hit too late plays on without the wait; the server still lets him go at its own time.

A later feature needs one call: `HitStop.play(player, target, HitKind.BLACK_FLASH, false)`.

A weapon whose combo is a single hit (Epic Fight's one-handed spear) counts that hit as the last one.

## 6. Known limits

- The player's own body is not held in place, because the camera moves with it. In third person it can glide a little in a still pose, most in the sprint attack, whose clip moves the player far. Others on a server see it stand still.
- The direction a body faces is not held. Epic Fight turns a stunned target toward the attacker, so one that is hit from behind turns during the hold.
- An entity that Epic Fight does not animate is held in place only; its legs keep moving.
- In first person, clips with a separate first-person version (dodges, bow and crossbow, running with a greatsword, eating) are drawn from another layer and are not held. Attacks are held.
- Damage and sound come at the touch, so at the slowest blows (Mahito's leap down) up to a tenth of a second before the picture stops.
- Only the mod's own blows wait for their picture. A weapon of Epic Fight and a mob's blow are held at the touch.
- A weapon's weight is not read: a dagger and a greatsword have the same scale.
- On a server with delay the hold starts that much later than the hit on the attacker's screen.

## 7. Sources

- Epic Fight at `48910370`: `api/client/animation/ClientAnimator.java`, `api/animation/AnimationPlayer.java`, `api/animation/ServerAnimator.java`, `api/animation/types/AttackAnimation.java`, `client/renderer/patched/entity/PatchedEntityRenderer.java`, `client/renderer/FirstPersonRenderer.java`, `client/events/engine/RenderEngine.java`, `api/event/impl/VanillaEntityEventHooks.java`
- [Indestructible on CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-fight-indestructible), [Impactful on CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful), [the 1.21.1 fork](https://www.curseforge.com/minecraft/mc-mods/epic-fight-impactful-fork)
