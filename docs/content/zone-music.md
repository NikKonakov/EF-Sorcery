# The music of the Zone, and your own in its place

As of Dec 28, 2026.

1. [Start here](#start-here): the shortest way to your own track
2. [The three slots](#the-three-slots): what plays when
3. [The mod's own piece](#the-mods-own-piece): what is heard without a pack
4. [Details](#details): several tracks, loudness, what the mod does with the game's music
5. [Sources](#sources)

## Start here

**The mod brings a piece of its own. To hear yours in its place, put your `.ogg` files into the template pack and switch the pack on. No code, and no change to the mod.**

- [ ] Copy the folder [`zone-music/template-pack`](zone-music/template-pack) and give it a name of your own
- [ ] Put your track into `assets/epicfight_sorcery/sounds/music/zone/` as `loop.ogg`. This one file is enough
- [ ] In `assets/epicfight_sorcery/sounds.json`, write `"sounds": []` for every slot you have no file for and leave `"replace": true` there. The slot is then silent; taken out, it would play the mod's own piece over yours
- [ ] Move the folder into `resourcepacks` in your game folder, then choose it in Options, Resource Packs

To hear it at once, start the game with `./gradlew runClient`, press F7, choose the step "Black Flash" and switch "Full gauge" on in the row "Black Flash": the next special that delivers one opens the Zone.

## The three slots

**The music lasts exactly as long as the Zone, so the track has to begin with its strongest bar: a short Zone is seven seconds.**

| Slot | File in the template | Plays |
|---|---|---|
| `music.zone.start` | `start.ogg` | Once, in the moment the Zone begins. It lies over the first bar of the loop |
| `music.zone.loop` | `loop.ogg` | From the same moment on, again and again until the Zone is over, then it fades in half a second |
| `music.zone.end` | `end.ogg` | Once, when the Zone is over |

When the Zone is over, everything that still plays fades, also a start that is longer than the Zone. After a death nothing more is heard.

## The mod's own piece

**"Still Point": a torn bass riff in half time, heavy drums, a dark choir and bells. It was written for this mod and made from tones and noise by a script; no recording is in it.**

| File in `sounds/music/zone/` | Length | Size | What is heard |
|---|---|---|---|
| `still_point_start.ogg` | 4.4 s | 61 KB | A deep stroke, a rubbing chord of the choir and a bell, over the first bar |
| `still_point_loop.ogg` | 41.8 s, 24 bars at 138 beats a minute | 709 KB | The riff from the first beat on. A bar ends in silence after 7 and after 14 seconds, as long as a short and a long Zone; a quiet part comes after 21 seconds, then the riff again |
| `still_point_end.ogg` | 4.6 s | 57 KB | One stroke, the choir sinks, two heartbeats |

It is quieter than the blows: the loop measures -22 LUFS, and in every octave between 80 and 2500 Hz a light hit stands 5 to 13 dB over its loudest moments. The loop is seamless to the sample, also after the game's decoder; `SoundFilesTest` decodes it and checks the seam.

## Details

**Everything here is the game's own resource pack system; only the three names are the mod's.**

| Question | Answer |
|---|---|
| Which format | Ogg Vorbis. Stereo is fine |
| Why `"replace": true` | Without it your files are added to those of the mod, and one of them is picked at random |
| What to call your files | As in the template, or any other name that does not begin with `still_point` |
| Why `"stream": true` | A long file is then read bit by bit and not loaded whole |
| Several tracks | Name several files in one slot: one is picked for each Zone |
| A clean loop | The last sample has to lead into the first. A fade at either end is heard as a hole |
| How loud | The Music slider in Options, Music & Sounds |
| Silence in place of music | A pack with `"sounds": []` in all three slots, or the Music slider. While testing: "Zone music" on F7 (tab Fight, row "Zone"), or `/sorcery test show zonemusic` |
| Who hears it | Only the player in the Zone |
| The game's own music | Stops for the Zone and comes back later by itself, as after any piece. With all three slots empty it plays on |
| Sharing your pack | Share only music you made or may pass on |

## Sources

- [NeoForge docs, 1.21.1: Sounds](https://docs.neoforged.net/docs/1.21.1/resources/client/sounds/): `sounds.json`, `replace`, `stream`
- `client/ZoneMusic.java` and `client/ZoneMusicCue.java` in this repository: how and when each slot plays
