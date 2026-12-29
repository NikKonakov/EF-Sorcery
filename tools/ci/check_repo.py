#!/usr/bin/env python3
"""Static checks for mistakes that compile fine and only show up in game.

Gradle answers one question: does the Java code compile and do the unit tests
pass. It does not open the resource files, so a missing texture, a text key
with a typo or a loot table that names an item that does not exist all pass
the build and fail silently in game. This script reads the repository as plain
files and looks for those mistakes. It does not start Minecraft or Gradle, so
it runs in a few seconds, on any PC and in a cloud session.

Usage:
  python3 tools/ci/check_repo.py            # check this repository
  python3 tools/ci/check_repo.py --list     # print what each check looks for
  python3 tools/ci/check_repo.py --root DIR # check another folder

Exit code 0 means no errors. Warnings never fail the run.

Every check is one function named check_<name> near the bottom of this file.
tools/ci/test_check_repo.py breaks a small fake repository once per check and
makes sure the check notices, so a check cannot quietly stop working.
"""
import argparse
import json
import os
import re
import struct
import subprocess
import sys
import tomllib
from pathlib import Path
from posixpath import dirname, join, normpath
from urllib.parse import unquote

RESOURCE_ROOTS = ("src/main/resources", "src/generated/resources", "src/gametest/resources")
JAVA_ROOT = "src/main/java"
GAMETEST_ROOT = "src/gametest/java"

# Folders that never hold project files. Used only when git cannot list the files.
SKIPPED_FOLDERS = {".git", ".gradle", "build", "run", ".idea", "__pycache__"}

# Text files that are read for conflict markers and non-English text.
TEXT_SUFFIXES = {".java", ".json", ".mcmeta", ".md", ".kts", ".yml", ".yaml", ".toml", ".properties", ".py", ".sh", ".txt"}

# A resource id, the part after "namespace:". Minecraft refuses anything else.
ID_PATH = r"[a-z0-9_./-]+"

# The "sides" rule: client-only classes that one common file may name all the same.
# Epic Fight makes this necessary. Its Skill class is common code, and a skill that draws its
# own HUD icon overrides Skill.drawOnGui(BattleModeGui, SkillContainer, GuiGraphics, ...), so
# the skill's file has to name those client types. That is safe on a server as long as the
# method body only calls a helper in a client package.
# Key: the file's path below src/main/java. Value: the full names of the classes it may name.
# Every entry is added in the pull request that needs it, with the reason, for the author to review.
ALLOWED_CLIENT_USES = {
    # "com/sorcery/epicfightsorcery/skill/DivergentFistSkill.java": {   # overrides Skill.drawOnGui
    #     "net.minecraft.client.gui.GuiGraphics",
    #     "yesman.epicfight.client.gui.BattleModeGui",
    # },
    # Overrides HoldableSkill.gatherHoldArguments(SkillContainer, ControlEngine, CompoundTag), which
    # runs only on a client; its body asks client/GuardPress and nothing else. Overrides Skill.shouldDraw
    # and Skill.drawOnGui too, which only Epic Fight's battle interface calls; they ask client/hud/GuardSign.
    "com/sorcery/epicfightsorcery/combat/guard/CeGuardSkill.java": {
        "net.minecraft.client.gui.GuiGraphics",
        "yesman.epicfight.client.gui.BattleModeGui",
        "com.sorcery.epicfightsorcery.client.hud.GuardSign",
        "yesman.epicfight.client.events.engine.ControlEngine",
        "com.sorcery.epicfightsorcery.client.GuardPress",
    },
    # Overrides Skill.drawOnGui and Skill.gatherArguments(SkillContainer, ControlEngine, CompoundTag),
    # which run only on a client. The one calls client/SpecialSlotIcon and nothing else; the other, as
    # in Epic Fight's own dodge, asks client/HeldKeys and nothing else.
    "com/sorcery/epicfightsorcery/combat/special/StyleSpecialSkill.java": {
        "net.minecraft.client.gui.GuiGraphics",
        "yesman.epicfight.client.gui.BattleModeGui",
        "yesman.epicfight.client.events.engine.ControlEngine",
        "com.sorcery.epicfightsorcery.client.SpecialSlotIcon",
        "com.sorcery.epicfightsorcery.client.HeldKeys",
    },
}

# A comment says what is so, and no date (AGENTS.md, "He must be able to explain every line"). These files read what an
# older version of the mod has written, a save or a settings file, so there the date says which version is meant.
# Key: the file's path below src/. Value: what it reads.
DATED_COMMENTS = {
    "main/java/com/sorcery/epicfightsorcery/client/ui/HudSpots.java": "where a player has put the parts of the HUD",
    "main/java/com/sorcery/epicfightsorcery/core/config/DamageKey.java": "damage numbers under their old keys",
    "main/java/com/sorcery/epicfightsorcery/core/config/HitStopConfig.java": "a config file with keys of the same name",
    "main/java/com/sorcery/epicfightsorcery/core/config/OldConfigKeys.java": "a config file with the old keys",
    "main/java/com/sorcery/epicfightsorcery/core/config/SpecialConfig.java": "a config file with keys of the same name",
    "main/java/com/sorcery/epicfightsorcery/core/data/SorceryData.java": "a player's save",
    "test/java/com/sorcery/epicfightsorcery/client/ui/HudSpotsTest.java": "where a player has put the parts of the HUD",
}

# Two entities with the same id are equal. A respawned player has the id of the dead one, and in single player the one of
# the server and the one of the client share an id, so in a static map or set they are one key. The way without that
# trap is an unsaved attachment (registry/SorceryAttachments). These were looked at, and there it does no harm.
# Key: the file's path below the mod's package. Value: why it does no harm.
ENTITY_KEYS = {
    "client/StyleStepSounds.java": "client only; how he stood last, compared anew in the next tick",
    "client/fx/DodgeCast.java": "client only; how he stood when his dash began, written anew by each dash",
    "client/fx/StoppedShot.java": "client only; shots, and no shot comes back",
    "combat/divergent/DivergentFist.java": "server only; emptied at the respawn by forgetAfterDeath",
    "combat/divergent/TimedHit.java": "server only; each entry holds its time and is old after a moment",
    "combat/fist/SorcererFist.java": "server only; which clips his clients have, sent again when it differs",
    "combat/fist/StyleLadder.java": "server only; a mark names its player and its time; the other map is for the test panel",
    "combat/flash/FlashStep.java": "server only; written and read within one blow",
    "combat/guard/ShotAside.java": "server only; shots, and no shot comes back",
    "combat/special/WaitsForTheFocus.java": "server only; ends with the clip it was asked in",
    "energy/focus/ChargeEffects.java": "server only; when he heard the last knock",
    "energy/focus/CursedEnergy.java": "server only; written and read within one hit",
    "energy/focus/FocusCharge.java": "server only; a death empties the Focus, and the next charge starts a new hold",
    "energy/focus/FocusGain.java": "server only; two moments and two yes or no",
    "energy/focus/FocusSignals.java": "server only; when he was last shown a line, the rest is for tests",
    "energy/focus/HitReport.java": "server only; written and read within one hit",
    "energy/skills/CursedRun.java": "server only; forgotten as soon as the clip is another one",
    "energy/skills/Ricochet.java": "server only; shots, and no shot comes back",
    "energy/skills/StartedSkills.java": "server only; keys that are down, and the time of a press",
}


# --------------------------------------------------------------------------
# Reading the repository
# --------------------------------------------------------------------------

class Report:
    """Collects what the checks find."""

    def __init__(self):
        self.problems = []  # (level, check, path, line, message)
        self.check = ""

    def error(self, path, message, line=0):
        self.problems.append(("error", self.check, str(path), line, message))

    def warning(self, path, message, line=0):
        self.problems.append(("warning", self.check, str(path), line, message))

    def errors(self, check=None):
        return [p for p in self.problems if p[0] == "error" and check in (None, p[1])]

    def warnings(self, check=None):
        return [p for p in self.problems if p[0] == "warning" and check in (None, p[1])]


def split_java(text):
    """Splits Java source into ("code" | "string" | "comment", line, text) pieces.

    The checks must not mistake a key that is only mentioned in a comment for
    one the code uses, and must not look for code inside a string.
    """
    pieces = []
    i, line, n, start = 0, 1, len(text), 0

    def flush(end):
        if end > start:
            pieces.append(("code", line - text.count("\n", start, end), text[start:end]))

    while i < n:
        if text.startswith("//", i):
            flush(i)
            end = text.find("\n", i)
            end = n if end < 0 else end
            pieces.append(("comment", line, text[i:end]))
            i = start = end
        elif text.startswith("/*", i):
            flush(i)
            end = text.find("*/", i + 2)
            end = n if end < 0 else end + 2
            pieces.append(("comment", line, text[i:end]))
            line += text.count("\n", i, end)
            i = start = end
        elif text.startswith('"""', i):
            flush(i)
            end = text.find('"""', i + 3)
            end = n if end < 0 else end
            pieces.append(("string", line, text[i + 3:end]))
            line += text.count("\n", i, end)
            i = start = min(end + 3, n)
        elif text[i] in "\"'":
            flush(i)
            quote, end = text[i], i + 1
            while end < n and text[end] != quote and text[end] != "\n":
                end += 2 if text[end] == "\\" else 1
            if quote == '"':
                pieces.append(("string", line, text[i + 1:end]))
            i = start = min(end + 1, n)
        else:
            if text[i] == "\n":
                line += 1
            i += 1
    flush(n)
    return pieces


class JavaFile:
    def __init__(self, path, text):
        self.path = path
        self.pieces = split_java(text)
        self.strings = [(line, value) for kind, line, value in self.pieces if kind == "string"]
        # The source with comments removed and every string emptied, for searching code.
        self.code = "".join(value if kind == "code" else '""' if kind == "string" else " " for kind, _, value in self.pieces)
        # The source with comments removed and strings kept, for calls such as register("name").
        self.code_with_strings = "".join(
            value if kind == "code" else '"%s"' % value if kind == "string" else " " for kind, _, value in self.pieces)
        self.package = (re.search(r"^\s*package\s+([\w.]+)\s*;", self.code, re.M) or [None, ""])[1]
        self.imports = re.findall(r"^\s*import\s+(?:static\s+)?([\w.]+)", self.code, re.M)

    def line_of(self, needle):
        for kind, line, value in self.pieces:
            if kind != "comment" and needle in value:
                return line + value[:value.index(needle)].count("\n")
        return 0


class Repo:
    """The files of the repository, read once and shared by all checks."""

    def __init__(self, root):
        self.root = Path(root).resolve()
        self.files = self._list_files()
        props = self.read("gradle.properties") or ""
        found = re.search(r"^modId\s*=\s*(\S+)", props, re.M)
        self.mod_id = found.group(1) if found else "epicfight_sorcery"
        self.java = [JavaFile(f, self.read(f)) for f in self.files if f.startswith((JAVA_ROOT + "/", GAMETEST_ROOT + "/")) and f.endswith(".java")]
        self.resources = {}  # path below a resource root -> path in the repository
        for f in self.files:
            for res_root in RESOURCE_ROOTS:
                if f.startswith(res_root + "/"):
                    self.resources[f[len(res_root) + 1:]] = f

    def _list_files(self):
        """Files git tracks, plus new files that are not ignored. Without git: every file."""
        try:
            out = subprocess.run(
                ["git", "-C", str(self.root), "ls-files", "-z", "--cached", "--others", "--exclude-standard"],
                capture_output=True, check=True).stdout.decode("utf-8", "replace")
            files = [f for f in out.split("\0") if f and (self.root / f).is_file()]
            if files:
                return sorted(files)
        except (OSError, subprocess.CalledProcessError):
            pass
        files = []
        for folder, subfolders, names in os.walk(self.root):
            subfolders[:] = [d for d in subfolders if d not in SKIPPED_FOLDERS]
            files += [str((Path(folder) / name).relative_to(self.root)).replace(os.sep, "/") for name in names]
        return sorted(files)

    def read(self, path):
        try:
            return (self.root / path).read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            return None

    def load_json(self, path):
        """The parsed file, or None when it is missing or broken (check_json reports broken files)."""
        try:
            return json.loads(self.read(path))
        except (TypeError, ValueError):
            return None

    def asset(self, path):
        """Repository path of assets/<mod id>/<path>, or None when there is no such file."""
        return self.resources.get("assets/%s/%s" % (self.mod_id, path))

    def lang(self):
        path = self.asset("lang/en_us.json")
        data = self.load_json(path) if path else None
        return data if isinstance(data, dict) else {}

    def registered(self):
        """Names the Java code registers, grouped by registry: {"item": {name: (file, line)}, ...}.

        Reads the usual NeoForge pattern, one registry per field:
            REGISTRY = DeferredRegister.createItems(MOD_ID);
            REGISTRY.register("cursed_relic", ...);
        or a method of the same file that hands its name on, as SorcerySounds has it:
            sound("hit.quick_light");  ...  return REGISTRY.register(name, ...);
        """
        kinds = {}
        declaration = re.compile(
            r"(\w+)\s*=\s*DeferredRegister\s*\.\s*(createItems|createBlocks|create\s*\(\s*(?:\w+\.)?(?:Built[Ii]n)?Registries\s*\.\s*(\w+))")
        for java in self.java:
            for field, call, registry in declaration.findall(java.code_with_strings):
                kind = {"createItems": "item", "createBlocks": "block"}.get(call, registry.lower())
                calls = [r"%s\s*\.\s*register\w*" % re.escape(field)]
                calls += [helper for helper, name in re.findall(r"\b(\w+)\s*\(\s*(?:final\s+)?String\s+(\w+)[^()]*\)\s*\{", java.code)
                          if re.search(r"\b%s\s*\.\s*register\w*\s*\(\s*%s\b" % (re.escape(field), name), java.code)]
                use = re.compile(r"\b(?:%s)\s*\(\s*\"(%s)\"" % ("|".join(calls), ID_PATH))
                for name in use.findall(java.code_with_strings):
                    kinds.setdefault(kind, {})[name] = (java.path, java.line_of('"%s"' % name))
        return kinds


def walk_strings(value):
    """Every string value inside parsed JSON, however deep."""
    if isinstance(value, str):
        yield value
    elif isinstance(value, dict):
        for child in value.values():
            yield from walk_strings(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk_strings(child)


def png_size(path):
    """(width, height) of a PNG file, or None when the file is not a PNG."""
    with open(path, "rb") as f:
        head = f.read(24)
    if len(head) < 24 or head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", head[16:24])


# --------------------------------------------------------------------------
# The checks
# --------------------------------------------------------------------------

def check_json(repo, report):
    """Every .json and .mcmeta file is valid JSON and repeats no key.

    The game skips a broken file and logs one line. A broken lang file turns
    every text of the mod into its raw key. A repeated key silently wins over
    the first one, which is how a merge loses a text.
    """
    def no_repeats(pairs):
        keys = [k for k, _ in pairs]
        repeated = sorted({k for k in keys if keys.count(k) > 1})
        if repeated:
            raise ValueError("the key %s is written twice" % ", ".join('"%s"' % k for k in repeated))
        return dict(pairs)

    for f in repo.files:
        if not f.endswith((".json", ".mcmeta")) or not f.startswith("src/"):
            continue
        text = repo.read(f)
        if text is None:
            report.error(f, "is not UTF-8 text")
            continue
        try:
            json.loads(text, object_pairs_hook=no_repeats)
        except json.JSONDecodeError as e:
            report.error(f, "is not valid JSON: %s" % e.msg, e.lineno)
        except ValueError as e:
            report.error(f, str(e))


def check_file_names(repo, report):
    """Resource files use only a-z, 0-9, _ . - in their names.

    Minecraft refuses any other character in a resource id, so a file named
    Cursed_Relic.png or "relic 2.png" is never found. Windows hides the
    difference in letter case; the built jar and Linux servers do not.
    """
    for below_root, f in sorted(repo.resources.items()):
        if below_root.startswith(("assets/", "data/")) and not re.fullmatch(ID_PATH, below_root):
            report.error(f, "has a character Minecraft does not allow in a resource name (use a-z 0-9 _ . -)")


def check_lang(repo, report):
    """Every text key the code or a registered item, mob or effect needs is in en_us.json.

    A missing key does not break anything; the player just sees
    "item.epicfight_sorcery.cursed_relic" instead of a name.
    """
    lang_path = repo.asset("lang/en_us.json")
    if not lang_path:
        report.error("src/main/resources/assets/%s/lang/en_us.json" % repo.mod_id, "is missing")
        return
    lang = repo.lang()
    for key, text in lang.items():
        if not isinstance(text, str) or not key:
            report.error(lang_path, 'the key "%s" needs a text value' % key)

    mod = re.escape(repo.mod_id)
    whole_key = re.compile(r"([a-z0-9_]+\.)+%s(\.[a-z0-9_]+)*" % mod)
    key_start = re.compile(r"([a-z0-9_]+\.)+%s\.([a-z0-9_]+\.)*" % mod)
    for java in repo.java:
        for line, value in java.strings:
            if whole_key.fullmatch(value) and value not in lang:
                report.error(java.path, 'the text key "%s" is not in en_us.json' % value, line)
            elif key_start.fullmatch(value) and not any(k.startswith(value) for k in lang):
                report.error(java.path, 'no key in en_us.json starts with "%s"' % value, line)

    for kind, prefix in (("item", "item"), ("block", "block"), ("entity_type", "entity"), ("mob_effect", "effect")):
        for name, (path, line) in sorted(repo.registered().get(kind, {}).items()):
            key = "%s.%s.%s" % (prefix, repo.mod_id, name)
            if key not in lang:
                report.error(path, 'the %s "%s" has no name: add "%s" to en_us.json' % (prefix, name, key), line)

    for below_root, f in sorted(repo.resources.items()):
        if re.fullmatch(r"assets/%s/lang/(?!en_us)[a-z_]+\.json" % mod, below_root):
            extra = sorted(set(repo.load_json(f) or {}) - set(lang))
            if extra:
                report.warning(f, "has %d key(s) that en_us.json does not have, for example %s" % (len(extra), extra[0]))


def check_models(repo, report):
    """Every registered item has a model, and a model's parent and textures exist.

    A missing model or texture shows in game as the purple and black cube.
    """
    def own(reference):
        """The path part of "modid:path" when the id belongs to this mod."""
        return reference.split(":", 1)[1] if reference.startswith(repo.mod_id + ":") else None

    for name, (path, line) in sorted(repo.registered().get("item", {}).items()):
        if not repo.asset("models/item/%s.json" % name):
            report.error(path, 'the item "%s" has no model file assets/%s/models/item/%s.json' % (name, repo.mod_id, name), line)

    for below_root, f in sorted(repo.resources.items()):
        if not below_root.startswith("assets/%s/models/" % repo.mod_id) or not f.endswith(".json"):
            continue
        model = repo.load_json(f)
        if not isinstance(model, dict):
            continue
        parents = [model.get("parent")] + [o.get("model") for o in model.get("overrides", []) if isinstance(o, dict)]
        for parent in parents:
            if isinstance(parent, str) and own(parent) and not repo.asset("models/%s.json" % own(parent)):
                report.error(f, 'points at the model "%s", which does not exist' % parent)
        textures = model.get("textures", {})
        for texture in textures.values() if isinstance(textures, dict) else []:
            if isinstance(texture, str) and own(texture) and not repo.asset("textures/%s.png" % own(texture)):
                report.error(f, 'points at the texture "%s", which does not exist' % texture)


def check_textures(repo, report):
    """Textures are real PNG files, animated ones have whole frames, and textures named in code exist.

    An animated texture is a strip of square frames. If its height is not a
    multiple of its width the game shows the purple and black cube instead.
    """
    for below_root, f in sorted(repo.resources.items()):
        if not below_root.startswith("assets/"):
            continue
        if f.endswith(".png.mcmeta"):
            png = f[:-len(".mcmeta")]
            if png not in repo.files:
                report.error(f, "has no texture next to it (%s)" % os.path.basename(png))
                continue
            meta, size = repo.load_json(f), png_size(repo.root / png)
            animation = meta.get("animation") if isinstance(meta, dict) else None
            if size and isinstance(animation, dict) and "width" not in animation and "height" not in animation:
                width, height = size
                if height % width:
                    report.error(png, "is animated, so its height (%d) must be a multiple of its width (%d)" % (height, width))
        elif f.endswith(".png") and png_size(repo.root / f) is None:
            report.error(f, "is not a PNG image")

    # A whole file name is ours however it is handed on, unless the call before it gives it to the game or to another mod.
    in_code = re.compile(r"(withDefaultNamespace\s*\(\s*|fromNamespaceAndPath\s*\(\s*\"(?!%s\")[^\"]*\"\s*,\s*)?\"(textures/[^\"]+\.png)\"" % re.escape(repo.mod_id))
    for java in repo.java:
        for not_ours, texture in in_code.findall(java.code_with_strings):
            if not not_ours and not repo.asset(texture):
                report.error(java.path, 'uses the texture "%s", which does not exist' % texture, java.line_of(texture))


def check_animations(repo, report):
    """Every Epic Fight clip the code registers has its file, and every clip has the shape Epic Fight reads.

    Epic Fight loads clips when the game starts, after the build. A clip that
    is missing or has an unsorted "time" list plays wrong or not at all.

    A name in quotes and a constant ending in _FILE are files of ours. A constant ending in _ID is
    Epic Fight's own clip under a new name, and a name built from parts is read by the game only.
    """
    folder = "animmodels/animations/"
    for java in repo.java:
        files = dict(re.findall(r"\b(\w+_FILE)\s*=\s*\"([^\"]+)\"", java.code_with_strings))
        clips = re.findall(r"nextAccessor\s*\(\s*\"([^\"]+)\"", java.code_with_strings)
        clips += [files[name] for name in re.findall(r"nextAccessor\s*\(\s*(\w+)\s*,", java.code) if name in files]
        for clip in clips:
            if not repo.asset(folder + clip + ".json"):
                report.error(java.path, 'registers the clip "%s", but assets/%s/%s%s.json does not exist'
                             % (clip, repo.mod_id, folder, clip), java.line_of('"%s"' % clip))

    for below_root, f in sorted(repo.resources.items()):
        if not below_root.startswith("assets/%s/%s" % (repo.mod_id, folder)) or not f.endswith(".json"):
            continue
        # Files in "data" and "pov" folders are side files of a clip, with their own layout.
        if {"data", "pov"} & set(below_root.split("/")[:-1]):
            continue
        clip = repo.load_json(f)
        tracks = clip.get("animation") if isinstance(clip, dict) else None
        if not isinstance(tracks, list) or not tracks:
            report.error(f, 'has no "animation" list of joint tracks')
            continue
        for track in tracks:
            name = track.get("name") if isinstance(track, dict) else None
            times = track.get("time") if isinstance(track, dict) else None
            poses = track.get("transform") if isinstance(track, dict) else None
            if not isinstance(name, str) or not isinstance(times, list) or not isinstance(poses, list) or not times:
                report.error(f, 'a track needs "name", "time" and "transform" (track: %s)' % name)
            elif len(times) != len(poses):
                report.error(f, 'the track "%s" has %d times but %d poses' % (name, len(times), len(poses)))
            elif any(later < earlier for earlier, later in zip(times, times[1:])):
                report.error(f, 'the times of the track "%s" are not in ascending order; run tools/clean_animations.py' % name)
        lowest = lowest_hips(tracks)
        if lowest is not None and lowest < LOWEST_HIPS:
            report.error(f, "the hips go down to %.2f blocks: the whole body would be in the floor. A track \"Root\" next to a \"Coord\" "
                            "holds the real height, not the way from the first picture" % lowest)


# Even somebody who lies on his back has his hips higher than this, in blocks.
LOWEST_HIPS = 0.05


def lowest_hips(tracks):
    """The lowest height of the joint Root, in blocks. None for a clip without a track "Coord": Epic Fight reads Root another way then."""
    by_name = {track["name"]: track for track in tracks if isinstance(track, dict) and isinstance(track.get("name"), str)}
    poses = by_name.get("Root", {}).get("transform")
    if "Coord" not in by_name or not isinstance(poses, list):
        return None
    heights = [pose["loc"][1] if isinstance(pose, dict) else pose[7] for pose in poses
               if isinstance(pose, dict) and len(pose.get("loc", [])) == 3 or isinstance(pose, list) and len(pose) == 16]
    return min(heights, default=None)


def check_sounds_and_particles(repo, report):
    """Registered sounds and particles have their resource files.

    A sound event that is missing from sounds.json plays nothing, with no
    error. A particle without its json file is invisible.
    """
    registered = repo.registered()
    sounds_path = repo.asset("sounds.json")
    sounds = repo.load_json(sounds_path) if sounds_path else None
    sounds = sounds if isinstance(sounds, dict) else {}
    for name, (path, line) in sorted(registered.get("sound_event", {}).items()):
        if name not in sounds:
            report.error(path, 'the sound "%s" is not in assets/%s/sounds.json, so it would be silent' % (name, repo.mod_id), line)
    for event, entry in sounds.items():
        for sound in entry.get("sounds", []) if isinstance(entry, dict) else []:
            file_id = sound.get("name") if isinstance(sound, dict) else sound
            is_event = isinstance(sound, dict) and sound.get("type") == "event"
            if isinstance(file_id, str) and file_id.startswith(repo.mod_id + ":") and not is_event:
                ogg = "sounds/%s.ogg" % file_id.split(":", 1)[1]
                if not repo.asset(ogg):
                    report.error(sounds_path, 'the sound "%s" points at %s, which does not exist' % (event, ogg))

    for name, (path, line) in sorted(registered.get("particle_type", {}).items()):
        if not repo.asset("particles/%s.json" % name):
            report.error(path, 'the particle "%s" has no file assets/%s/particles/%s.json' % (name, repo.mod_id, name), line)
    for below_root, f in sorted(repo.resources.items()):
        if below_root.startswith("assets/%s/particles/" % repo.mod_id) and f.endswith(".json"):
            particle = repo.load_json(f)
            for texture in particle.get("textures", []) if isinstance(particle, dict) else []:
                if isinstance(texture, str) and texture.startswith(repo.mod_id + ":"):
                    png = "textures/particle/%s.png" % texture.split(":", 1)[1]
                    if not repo.asset(png):
                        report.error(f, "points at %s, which does not exist" % png)


def check_data_ids(repo, report):
    """Ids inside data files (tags, loot tables, loot modifiers, recipes) point at something that exists.

    Data files name each other and the mod's items and mobs by id. A typo is
    not an error anywhere: the game just skips the entry, and a Cursed mob
    drops nothing or stops being undead.
    """
    mod = repo.mod_id
    registered = repo.registered()
    # Everything an id may point at: any name written in the Java code, and any data file of the mod.
    known = set()
    for java in repo.java:
        for _, value in java.strings:
            known.add(value.split(":", 1)[1] if value.startswith(mod + ":") else value)
    tag_files = set()
    for below_root in repo.resources:
        if below_root.startswith("data/%s/" % mod):
            parts = below_root[len("data/%s/" % mod):].rsplit(".", 1)[0].split("/")
            known.update("/".join(parts[i:]) for i in range(len(parts)))
            if parts[0] == "tags":
                tag_files.update("/".join(parts[i:]) for i in range(1, len(parts)))

    own_id = re.compile(r"(#?)%s:(%s)" % (re.escape(mod), ID_PATH))
    for below_root, f in sorted(repo.resources.items()):
        if not below_root.startswith("data/") or not f.endswith(".json"):
            continue
        data = repo.load_json(f)
        if data is None:
            continue
        parts = below_root.split("/")
        is_tag = len(parts) > 3 and parts[2] == "tags"
        if is_tag and parts[1] != mod and isinstance(data, dict) and data.get("replace") is True:
            report.error(f, 'has "replace": true, which throws away the entries of %s and of other mods in this tag' % parts[1])
        # In data/<namespace>/tags/entity_type/... every entry must be a registered entity type, and so on.
        tag_kind = parts[3] if is_tag else None
        for value in walk_strings(data):
            found = own_id.fullmatch(value)
            if not found:
                continue
            is_tag_reference, path = found.group(1) == "#", found.group(2)
            if is_tag_reference:
                if path not in tag_files:
                    report.error(f, 'points at the tag "%s", but no tag file with that name exists' % value)
            elif tag_kind in registered and path not in registered[tag_kind]:
                report.error(f, '"%s" is not a registered %s (registered: %s)'
                             % (value, tag_kind, ", ".join(sorted(registered[tag_kind])) or "none"))
            elif path not in known:
                report.error(f, 'points at "%s", but nothing with that name exists in the code or in the data files' % value)


def check_sides(repo, report):
    """Code outside a "client" package does not use client-only classes.

    A dedicated server has no screens, keys or renderer. Common code that
    uses one of those classes crashes the server, while single player keeps
    working, so it is easy to miss. The mod's own classes in a client package
    count as client-only too. ALLOWED_CLIENT_USES, at the top of this file,
    lists the reviewed exceptions.
    """
    client_only = ("net.minecraft.client.", "com.mojang.blaze3d.", "net.neoforged.neoforge.client.",
                   "yesman.epicfight.client.", "yesman.epicfight.api.client.")
    # Finds a client-only class wherever the code names it: in an import, a wildcard import or
    # written out in full. The last part matches the mod's own client packages.
    anywhere = re.compile(r"\b(?:%s|com\.sorcery\.\w+\.client\.)[\w.]*"
                          % "|".join(re.escape(prefix) for prefix in client_only))
    for java in repo.java:
        if ".client." in java.package + ".":
            continue
        allowed = ALLOWED_CLIENT_USES.get(java.path.removeprefix(JAVA_ROOT + "/"), set())
        for used in sorted(set(anywhere.findall(java.code)) - set(allowed)):
            report.error(java.path, "uses the client-only class %s; move this code into a client package "
                         "(or, for a method Epic Fight makes you override, add the class to ALLOWED_CLIENT_USES "
                         "in tools/ci/check_repo.py)" % used.rstrip("."), java.line_of(used))


def check_known_traps(repo, report):
    """The traps listed in AGENTS.md are not repeated.

    Each one cost a session before and compiles without complaint.
    """
    traps = (
        (r"\bsetModifiedDamage\s*\(", "calls setModifiedDamage, which Epic Fight never reads back; use attachDamageModifier(...)"),
        (r"\bcom\.example\b", 'still uses the placeholder package "com.example"; the mod\'s package is com.sorcery.epicfightsorcery'),
    )
    # Every damage number is in the config. These files strike with one of those; a blow somewhere else has a clip,
    # and its number comes with it.
    # Thorns and Pierce give on a share of a blow: that share is a config value, and what arrives is no blow (energy/skills/Prick).
    strikes = ("combat/rules/FloorWave.java", "combat/divergent/DivergentFist.java", "energy/skills/Prick.java")
    for java in repo.java:
        found = re.search(r"\.hurt\s*\(\s*[^)\s]|\.attack\s*\([^;]*InteractionHand", java.code)
        if found and not java.path.startswith(GAMETEST_ROOT + "/") and not java.path.endswith(strikes):
            report.error(java.path, "deals damage by itself; give the blow a number in core/config/DamageKey and strike through "
                         "combat/rules/FloorWave.hit (AGENTS.md, \"A damage number\")", java.code.count("\n", 0, found.start()) + 1)
        for pattern, message in traps:
            found = re.search(pattern, java.code)
            if found:
                report.error(java.path, message, java.line_of(found.group(0).split("(")[0].strip()))
        for line, value in java.strings:
            if re.search(r"\befsorcery\b", value):
                report.error(java.path, 'uses the placeholder namespace "efsorcery"; ids use "%s"' % repo.mod_id, line)
    for below_root, f in sorted(repo.resources.items()):
        if re.match(r"(assets|data)/efsorcery/", below_root):
            report.error(f, 'is in the placeholder namespace "efsorcery"; move it to "%s"' % repo.mod_id)


def check_comment_dates(repo, report):
    """A comment in the code carries no date.

    A date tells how the code came to be, and Git has that. DATED_COMMENTS, at
    the top of this file, lists the reviewed exceptions: code that reads old files.
    """
    months = "January|February|March|April|May|June|July|August|September|October|November|December|Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sept|Sep|Oct|Nov|Dec"
    date = re.compile(r"\b20\d\d-\d\d-\d\d\b|\b(?:%s)\.? \d{1,2}\b(?!\.\d)|\b\d{1,2}(?:st|nd|rd|th)?(?: of)? (?:%s)\b" % (months, months))
    # The unit tests are read here only: no other check asks for them.
    tests = [f for f in repo.files if f.startswith("src/test/java/") and f.endswith(".java")]
    for path, pieces in [(java.path, java.pieces) for java in repo.java] + [(f, split_java(repo.read(f) or "")) for f in tests]:
        if path.removeprefix("src/") in DATED_COMMENTS:
            continue
        for kind, line, value in pieces:
            for found in date.finditer(value) if kind == "comment" else ():
                report.error(path, 'has the date "%s" in a comment; say what is so and why, without when (AGENTS.md, "He must be '
                             'able to explain every line")' % found.group(0), line + value.count("\n", 0, found.start()))


def check_entity_keys(repo, report):
    """No static map or set has a player or another entity as its key.

    Minecraft compares entities by their id, so a respawned player is handed
    the dead one's entry, and in single player the server's and the client's
    player share one. ENTITY_KEYS, at the top of this file, lists the reviewed exceptions.
    """
    keyed = re.compile(r"\bstatic\b[^;={}()]*\b\w*(?:Map|Set|Cache)\s*<\s*(\w*(?:Player|Entity|Mob|Projectile|Arrow))\s*[,>]")
    below = "src/main/java/com/sorcery/epicfightsorcery/"
    for java in repo.java:
        if java.path.startswith(GAMETEST_ROOT + "/"):
            continue
        found = keyed.search(java.code)
        reviewed = java.path.removeprefix(below) in ENTITY_KEYS
        if found and not reviewed:
            report.error(java.path, "keeps something in a static map or set by %s, and two entities with the same id are one key there; use an "
                         "unsaved attachment (registry/SorceryAttachments), or give the reason why it does no harm in ENTITY_KEYS in "
                         "tools/ci/check_repo.py" % found.group(1), java.code.count("\n", 0, found.start(1)) + 1)
        elif reviewed and not found:
            report.error(java.path, "has no such map any more; take it out of ENTITY_KEYS in tools/ci/check_repo.py")


def check_mod_metadata(repo, report):
    """neoforge.mods.toml and pack.mcmeta are readable.

    The build copies them without reading them. NeoForge reads them when the
    game starts and refuses to load the mod when the file is broken.
    """
    toml_path = repo.resources.get("META-INF/neoforge.mods.toml")
    if not toml_path:
        report.error("src/main/resources/META-INF/neoforge.mods.toml", "is missing")
    else:
        try:
            mods = tomllib.loads(repo.read(toml_path) or "").get("mods", [])
            if not mods or not all(isinstance(m, dict) and m.get("modId") for m in mods):
                report.error(toml_path, "needs a [[mods]] block with a modId")
        except tomllib.TOMLDecodeError as e:
            report.error(toml_path, "is not valid TOML: %s" % e)
    pack_path = repo.resources.get("pack.mcmeta")
    pack = repo.load_json(pack_path) if pack_path else None
    if not isinstance(pack, dict) or not isinstance(pack.get("pack", {}).get("pack_format"), int):
        report.error(pack_path or "src/main/resources/pack.mcmeta", 'needs "pack": {"pack_format": <number>}')


def check_committed_files(repo, report):
    """Nothing personal, generated or half-merged is in the repository.

    Looks for local-only files (CLAUDE.local.md, .claude/, run/, build/, IDE
    and log files), files over 5 MB, leftover merge conflict markers, and
    Russian text in files that AGENTS.md says are English.
    """
    local_only = (
        (r"(^|/)CLAUDE\.local\.md$", "personal Claude instructions"),
        (r"(^|/)\.claude/", "the local Claude Code folder"),
        (r"^(run|build|\.gradle|\.idea|out|bin)/", "a folder the game, Gradle or the IDE creates"),
        (r"(^|/)(crash-reports|logs)/", "game logs"),
        (r"\.(log|class|pyc|iml)$|(^|/)(\.DS_Store|Thumbs\.db|desktop\.ini)$", "a generated or system file"),
        (r"(^|/)\.env(\..*)?$|\.(pem|key|jks|keystore)$", "a file that usually holds secrets"),
        (r"\.jar$", "a jar (only gradle/wrapper/gradle-wrapper.jar belongs in the repository)"),
    )
    for f in repo.files:
        if f == "gradle/wrapper/gradle-wrapper.jar":
            continue
        for pattern, what in local_only:
            if re.search(pattern, f):
                report.error(f, "must not be committed: %s" % what)
                break
        size = (repo.root / f).stat().st_size
        if size > 5 * 1024 * 1024:
            report.error(f, "is %.1f MB; files over 5 MB do not belong in the repository" % (size / 1024 / 1024))

        if Path(f).suffix not in TEXT_SUFFIXES or size > 1024 * 1024:
            continue
        text = repo.read(f)
        if text is None:
            continue
        for number, line in enumerate(text.splitlines(), 1):
            if re.match(r"(<<<<<<<|>>>>>>>)( |$)", line):
                report.error(f, "has a leftover merge conflict marker", number)
                break
        # A Russian word, not a single letter: docs may show one letter as an example.
        # docs/agents/ai-notes.md is the author's own notebook, and other lang files are translations.
        if f != "docs/agents/ai-notes.md" and "/lang/" not in f:
            for number, line in enumerate(text.splitlines(), 1):
                if re.search(r"[\u0400-\u04FF]{3}", line):
                    report.error(f, "has Russian text; everything committed is English (AGENTS.md)", number)
                    break


CODE_MAP = "docs/agents/code-map.md"


def check_layout(repo, report):
    """Every package of the mod has its line in the project layout of docs/agents/code-map.md, and the other way round.

    People and agents look there to see where code belongs. In the layout, a
    package is a line such as "├── registry/   # items, skills" below the path
    of the mod's root package. A folder without classes of its own, such as
    combat/, only groups packages: each package in it needs a line too, one step
    further in. Below a package that has classes, a line is free to be left out.
    """
    entry = next((java.path for java in repo.java if java.path.endswith("/EpicFightSorcery.java")), None)
    if not entry:
        report.error(JAVA_ROOT, "has no EpicFightSorcery.java, so the mod's root package cannot be found")
        return
    root = entry[:entry.rindex("/") + 1]
    # "combat/fist" for every folder with a class in it, and every folder above one.
    with_classes = {java.path[len(root):].rpartition("/")[0] for java in repo.java if java.path.startswith(root)} - {""}
    packages = {"/".join(parts[:depth]) for parts in (name.split("/") for name in with_classes)
                for depth in range(1, len(parts) + 1)}

    def needs_a_line(package):
        above = package.split("/")[:-1]
        return not any("/".join(above[:depth]) in with_classes for depth in range(1, len(above) + 1))

    tree = re.search(r"^%s\n((?:(?:[├└│]|    ).*\n)+)" % re.escape(root), repo.read(CODE_MAP) or "", re.M)
    if not tree:
        report.error(CODE_MAP, 'has no project layout: a line with only "%s", then the tree of packages' % root)
        return
    named, above = set(), []
    for indent, name, description in re.findall(r"^((?:│   |    )*)[├└]── (\w+)/( +# *\S)?", tree.group(1), re.M):
        above = above[:len(indent) // 4] + [name]
        if description:  # Only a line with a description counts.
            named.add("/".join(above))
    for package in sorted(filter(needs_a_line, packages - named)):
        report.error(CODE_MAP, 'the project layout has no line for the package "%s"; add one that says what it is for' % package)
    for package in sorted(named - packages):
        report.error(CODE_MAP, 'the project layout names the package "%s", which does not exist' % package)


def markdown_lines(text):
    """(line number, line) of a Markdown text, without its code blocks."""
    fence = None
    for number, line in enumerate(text.splitlines(), 1):
        mark = re.match(r" *(```+|~~~+)", line)
        if mark and fence is None:
            fence = mark.group(1)
        elif fence is not None:
            if mark and mark.group(1).startswith(fence):
                fence = None
        else:
            yield number, line


def heading_anchors(text):
    """The names GitHub gives the headings of a Markdown text, for links such as file.md#a-heading."""
    anchors = set(re.findall(r"<a (?:id|name)=\"([^\"]+)\"", text))
    for _, line in markdown_lines(text):
        heading = re.match(r"#{1,6} +(.*?)[ #]*$", line)
        if heading:
            words = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", heading.group(1))
            name = re.sub(r"[^\w\- ]", "", words.lower()).replace(" ", "-")
            anchor, again = name, 0
            while anchor in anchors:
                again += 1
                anchor = "%s-%d" % (name, again)
            anchors.add(anchor)
    return anchors


def check_links(repo, report):
    """A link in a Markdown file leads to a file that is there, and to a heading that is there.

    A document that moves leaves links behind, and nothing else notices. Links
    to web pages are not followed: the check needs no network.
    """
    files = set(repo.files)
    folders = {"."} | {f[:i] for f in files for i, letter in enumerate(f) if letter == "/"}
    anchors = {}
    for f in repo.files:
        if not f.endswith(".md"):
            continue
        for number, line in markdown_lines(repo.read(f) or ""):
            line = re.sub(r"(`+).+?\1", "", line)
            targets = re.findall(r"\]\(<?([^)\s>]+)", line) + re.findall(r"^ {0,3}\[[^\]]+\]: +<?([^\s>]+)", line)
            for target in targets:
                if re.match(r"[a-zA-Z][\w+.-]*:|//", target):
                    continue
                path, _, anchor = target.partition("#")
                path = normpath(join(dirname(f), unquote(path))) if path else f
                if path not in files and path not in folders:
                    report.error(f, 'links to "%s", which does not exist' % target, number)
                elif anchor and path.endswith(".md"):
                    if path not in anchors:
                        anchors[path] = heading_anchors(repo.read(path) or "")
                    if unquote(anchor) not in anchors[path]:
                        report.error(f, 'links to "%s", but %s has no such heading' % (target, path), number)


CHECKS = (
    ("json", check_json),
    ("file-names", check_file_names),
    ("lang", check_lang),
    ("models", check_models),
    ("textures", check_textures),
    ("animations", check_animations),
    ("sounds-particles", check_sounds_and_particles),
    ("data-ids", check_data_ids),
    ("sides", check_sides),
    ("known-traps", check_known_traps),
    ("comment-dates", check_comment_dates),
    ("entity-keys", check_entity_keys),
    ("mod-metadata", check_mod_metadata),
    ("committed-files", check_committed_files),
    ("layout", check_layout),
    ("links", check_links),
)


# --------------------------------------------------------------------------
# Running and printing
# --------------------------------------------------------------------------

def run_checks(root):
    repo, report = Repo(root), Report()
    for name, check in CHECKS:
        report.check = name
        check(repo, report)
    return report


def first_line(check):
    return check.__doc__.strip().splitlines()[0]


def print_report(report):
    for name, check in CHECKS:
        errors, warnings = report.errors(name), report.warnings(name)
        print("%-4s %-17s %s" % ("FAIL" if errors else "ok", name, first_line(check)))
        for level, _, path, line, message in errors + warnings:
            print("       %s: %s%s: %s" % (level, path, ":%d" % line if line else "", message))
    errors, warnings = report.errors(), report.warnings()
    print()
    print("%d checks, %d error(s), %d warning(s)" % (len(CHECKS), len(errors), len(warnings)))

    if os.environ.get("GITHUB_ACTIONS") == "true":
        # GitHub shows these lines as notes on the pull request, next to the file.
        for level, name, path, line, message in errors + warnings:
            clean = message.replace("%", "%25").replace("\r", " ").replace("\n", " ")
            print("::%s file=%s%s,title=%s::%s" % (level, path, ",line=%d" % line if line else "", name, clean))
    summary_file = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as out:
            out.write("### Static checks: %s\n\n" % ("%d problem(s) found" % len(errors) if errors else "all passed"))
            out.write("| Check | Result | What it looks for |\n|---|---|---|\n")
            for name, check in CHECKS:
                failed = len(report.errors(name))
                out.write("| `%s` | %s | %s |\n" % (name, "**%d problem(s)**" % failed if failed else "passed", first_line(check)))
            if errors:
                out.write("\n" + "".join("- `%s%s`: %s\n" % (p[2], ":%d" % p[3] if p[3] else "", p[4]) for p in errors))
            out.write("\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--root", default=Path(__file__).resolve().parents[2], help="repository folder (default: this one)")
    parser.add_argument("--list", action="store_true", help="print what each check looks for and stop")
    args = parser.parse_args()
    if args.list:
        for name, check in CHECKS:
            print("%-17s %s" % (name, first_line(check)))
        return 0
    report = run_checks(args.root)
    print_report(report)
    return 1 if report.errors() else 0


if __name__ == "__main__":
    sys.exit(main())
