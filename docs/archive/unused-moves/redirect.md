# Redirect

As of: December 27, 2026.

**A parry with cursed energy leads the blow into the enemy beside the attacker. It is built, tested and switched off: the author keeps it as an idea.** Back to [the list](README.md).

1. [What it is](#what-it-is)
2. [Why it went](#why-it-went)
3. [How it comes back](#how-it-comes-back)
4. [Where it is](#where-it-is)

## What it is

**One of the skills of the skill key.** He parries a blow while the skill key is held, and a second enemy stands beside the attacker.

| | |
|---|---|
| What happens | The blow goes into the second enemy, with the attacker's own strength. He staggers for 0.6 seconds |
| Then | The two fight each other for 4 seconds and leave the player alone |
| Price | A quarter of the bar. Such a parry does not fill the Focus |
| Nobody beside him, or too little energy | The plain parry, and nothing is paid |
| Not led | Bosses, golems, creepers. An arrow neither: its archer is far away |

## Why it went

**The author, December 26: it is very like [Pierce](../../../src/main/java/com/sorcery/epicfightsorcery/energy/skills/Pierce.java), which also hurts the enemies beside the one he deals with, and it is hard to do in a fight.** It needs a parry in time, the key and a second enemy in the right place at once. A day later: "It can stay as a concept. Do not delete the work."

## How it comes back

**One setting: `energySkills.redirect.redirectOn = true` in the server config.** A config file from before December 27 still says `true`: there it is on until the value is reset, and the test switch takes it away. To try it for one player: test menu (F7), tab Skills, row "Skill key", or `/sorcery test redirect`.

## Where it is

| What | Where |
|---|---|
| The rule | `energy/skills/Redirect.java`, called from the parry in `combat/guard/CeGuardSkill.java` |
| Its numbers | Config section `energySkills.redirect` |
| Its test | `DefenseGameTests.aParryWithEnergyLeadsTheBlowIntoTheEnemyBeside` |
| The decisions | [Roadmap](../../plan/steps.md), questions 291, 296 and 316 |
