# Breaking blocks in battle mode

As of: 2026-12-25

1. [Start here](#1-start-here): the switch, how to try it
2. [Why a block does not break](#2-why-a-block-does-not-break): two gates, by item
3. [How the switch works](#3-how-the-switch-works): one decision, few lines
4. [What a click does](#4-what-a-click-does): every situation, one answer
5. [What nobody has seen yet](#5-what-nobody-has-seen-yet): only the game can show it
6. [Sources](#6-sources)

Related: [AGENTS.md](../../AGENTS.md), [docs/agents/ci.md](../agents/ci.md).

## 1. Start here

**`/sorcery test blocks` makes the left button break the block under the crosshair in battle mode. Type it again to switch it off.**

It is a test switch: it exists only in the development run, starts off, and is off again after the game is restarted.

**Without the switch, a Sorcerer's bare hands never dig in battle mode** (the author, Dec 25): a tap on a block is a punch, a held button the special. To dig, leave battle mode (R) or take anything in the main hand, a tool or a torch.

- [ ] In battle mode (R), sword in hand, look at dirt and hold the left button: nothing breaks
- [ ] Type `/sorcery test blocks` and hold the button again: the dirt breaks

## 2. Why a block does not break

**Epic Fight has two gates between the click and the block, and both are on the player's own computer.**

| Gate | Where | What it stops |
|---|---|---|
| 1. Hit or dig? | `LocalPlayerPatch.canPlayAttackAnimation()` | The dig, whenever the answer is "hit" |
| 2. May this item dig here? | `ControlEngine`, listener of `InputEvent.InteractionKeyMappingTriggered` | An item of the combat list on every block it is no faster on than a bare hand |

What that means in Epic Fight itself, with its settings as they come (Player Behavior Strategy: Adaptive), in battle mode with the crosshair on a block:

| In the hand | Not locked on | Locked on a mob |
|---|---|---|
| Nothing | Digs. With the mod a Sorcerer's fists hit | Hits |
| Pickaxe, axe, shovel, hoe | Digs | Hits |
| Sword or another weapon | Hits; digs only what it is the right tool for, such as cobweb | Hits |

With the setting on Switching Mode, a click in battle mode always hits, whatever is in the hand.

Epic Fight can do part of this without the switch. In the Mods list open Epic Fight, Config, Controls:

- **Player Behavior Strategy** on Adaptive gives the table above.
- **Item Category** moves one item, for example the iron sword, from Combat to Mining. That item then digs as a pickaxe does and keeps its moves.

## 3. How the switch works

**One changed answer at gate 1, and gate 2 is told to let that click through.** The rule for a Sorcerer's bare hands changes the same answer the other way.

Gate 1, `mixin/client/LocalPlayerPatchMixin`:

```java
@Inject(method = "canPlayAttackAnimation", at = @At("RETURN"), cancellable = true, require = 0)
private void sorcery$hitOrDig(CallbackInfoReturnable<Boolean> callback) {
    LocalPlayerPatch patch = (LocalPlayerPatch) (Object) this;   // true = hit, false = dig
    if (callback.getReturnValue() ? BattleDig.digsNow(patch) : BattleDig.strikesNow(patch)) {
        callback.setReturnValue(!callback.getReturnValue());
    }
}
```

- **Why here:** Epic Fight's attack, its lock on the plain left button, the crosshair's sign and the block's outline all ask this one method. Change the answer once and they all agree.
- **Why a mixin:** there is no event at this place. The event `CAST_SKILL` can stop the hit, but the block would still not break.
- **"Hit" to "dig":** only while the switch is on.
- **"Dig" to "hit":** only in battle mode, with a Sorcerer's bare hands, the crosshair on a block and the switch off. Epic Fight starts to count how long the button is held only after a "hit", and out of that count comes the special. The crosshair's sign shows the fight then and the block has no outline.
- **On an item frame** or another thing that is neither a mob nor a block, Epic Fight's own answer stands.

Gate 2, `client/dig/BattleDig.letTheDigThrough`: a listener that runs last and also gets cancelled events. When `digsNow` says "dig", it takes the cancel back. This needs no mixin.

Looked at and not taken:

- **Removing the item from `ClientConfig.combatCategorizedItems`:** opens both gates with no mixin, but it edits the player's own Epic Fight list, which the settings screen would then save.
- **Digging by hand from `CAST_SKILL`:** a second copy of the plain game's digging code.

**What a server sees:** the plain game's packets for a dig. Epic Fight's server side has no rule about digging, so the mod sends nothing. `BattleDigGameTests` proves it with a player in battle mode.

## 4. What a click does

**Crosshair on a block: dig. On a mob or in the air: hit. A fight that is under way stays a fight.**

| Situation, switch on | The click |
|---|---|
| A mob stands in front of the block | Hits: the crosshair is on the mob |
| A tap on a block | One stroke of digging, as in the plain game. No punch |
| During a combo, a dodge or a stagger, and 0.8 seconds after it | Epic Fight's own answer: a weapon hits, also when the crosshair slid onto the ground |
| While guarding or holding a skill, and 0.8 seconds after it | Epic Fight's own answer: a weapon hits |
| Locked on a mob | Hits |
| Focus is charging | Follows the crosshair like any other click |
| Third-person camera of Epic Fight | The block under the crosshair, when the character can reach it |
| Creative mode | Breaks at once. A sword breaks nothing in creative, so it hits |
| The weapon's special move (hold the left button) | Needs the crosshair off blocks, unless locked on or in the middle of a combo |

Three things to know when testing:

- **The first click of a fight:** with the crosshair on the ground next to a mob it digs.
- **After the last hit:** let go, wait two seconds, press again. The hit's clip has to end, then 0.8 seconds pass (16 ticks, how long Epic Fight itself lets a combo go on). A button still held from a hit never starts to dig.
- **Tools and a Human's bare hands:** Epic Fight's own answer for them is "dig" on every block, also in the middle of a combo, with the switch on or off.
- **A Sorcerer's bare hands:** with the switch on they dig like that too, so there is no special while the crosshair is on a block. With it off they strike: a fist combo whose crosshair slides onto the ground goes on.

## 5. What nobody has seen yet

**No agent can start a game client. The checks prove the rule, the method's name and the server's half, not the click.**

The mixin has `require = 0`: if a later Epic Fight renames the method, the game still starts and only the switch stops working. `LocalPlayerPatchMixinTest` turns red when that happens to the version the mod builds with.

One thing is Epic Fight's own and stays: in 21.17.3 gate 2 also works outside battle mode, so a sword does not break stone in mining mode either. Epic Fight fixed that on Dec 21 for its next version (its issue 2062).

## 6. Sources

Read in Epic Fight's source, branch `1.21.1`, on Dec 23, 2026; what is said here about them is the same in 21.17.3 and on that day, apart from the fix named in section 5.

- [LocalPlayerPatch.java](https://github.com/Epic-Fight/epicfight/blob/1.21.1/src/main/java/yesman/epicfight/client/world/capabilites/entitypatch/player/LocalPlayerPatch.java): `canPlayAttackAnimation`
- [ControlEngine.java](https://github.com/Epic-Fight/epicfight/blob/1.21.1/src/main/java/yesman/epicfight/client/events/engine/ControlEngine.java): `maybeAttack`, `shouldDisableVanillaAttack`, `epicfight$interactionKeyMappingTriggered`
- [MixinMinecraft.java](https://github.com/Epic-Fight/epicfight/blob/1.21.1/src/main/java/yesman/epicfight/mixin/client/MixinMinecraft.java): where the plain left button is switched off
