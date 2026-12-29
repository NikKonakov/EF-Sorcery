#!/usr/bin/env python3
"""Tests for check_repo.py: every check must notice the mistake it exists for.

A check that never fails is worse than no check, because everyone trusts it.
Each test below builds a small, correct fake mod in a temporary folder, breaks
one thing, and expects exactly that check to report it.

Run:  python3 tools/ci/test_check_repo.py
"""
import json
import struct
import sys
import tempfile
import unittest
import zlib
from pathlib import Path

sys.dont_write_bytecode = True  # keep __pycache__ out of the repository folder
sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_repo  # noqa: E402

MOD = "epicfight_sorcery"
ASSETS = "src/main/resources/assets/%s/" % MOD
DATA = "src/main/resources/data/%s/" % MOD
JAVA = "src/main/java/com/sorcery/epicfightsorcery/"

# The project layout as docs/agents/code-map.md draws it. The folders below docs/ are not packages.
LAYOUT = ("```\n" + JAVA + "\n├── EpicFightSorcery.java  # entry point\n├── registry/  # items\n├── book/  # the book\n"
          "└── client/  # screens\n    └── book/  # pages\ndocs/\n└── research/  # notes\n```\n")


def png(width, height):
    """A real, empty PNG image of the given size."""
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    rows = zlib.compress(b"".join(b"\x00" + b"\x00" * width * 4 for _ in range(height)))
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", rows) + chunk(b"IEND", b""))


def correct_mod():
    """Path -> content of a tiny mod with one of everything, all of it correct."""
    track = {"name": "Root", "time": [0.0, 0.5], "transform": [[1.0] * 16, [1.0] * 16]}
    return {
        "gradle.properties": "modId=%s\n" % MOD,
        "README.md": "# A mod\n",
        "docs/agents/code-map.md": LAYOUT,
        JAVA + "EpicFightSorcery.java": "package com.sorcery.epicfightsorcery;\npublic class EpicFightSorcery { }",
        "src/main/resources/pack.mcmeta": json.dumps({"pack": {"description": "test", "pack_format": 34}}),
        "src/main/resources/META-INF/neoforge.mods.toml": 'modLoader = "javafml"\n[[mods]]\nmodId = "${modId}"\n',
        ASSETS + "lang/en_us.json": json.dumps({
            "item.%s.cursed_relic" % MOD: "Cursed Relic",
            "entity.%s.cursed_zombie" % MOD: "Cursed Zombie",
            "book.%s.title" % MOD: "Sorcery",
            "book.%s.tab.path" % MOD: "Path",
            "subtitles.%s.black_flash" % MOD: "Black Flash",
        }),
        ASSETS + "models/item/cursed_relic.json": json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/cursed_relic" % MOD}}),
        ASSETS + "textures/item/cursed_relic.png": png(16, 32),
        ASSETS + "textures/item/cursed_relic.png.mcmeta": json.dumps({"animation": {"frametime": 2}}),
        ASSETS + "animmodels/animations/biped/combat/jab.json": json.dumps({"animation": [track]}),
        ASSETS + "sounds.json": json.dumps({"black_flash": {"sounds": ["%s:black_flash" % MOD]}}),
        ASSETS + "sounds/black_flash.ogg": b"OggS",
        ASSETS + "particles/ce_ember.json": json.dumps({"textures": ["%s:ce_ember" % MOD]}),
        ASSETS + "textures/particle/ce_ember.png": png(8, 8),
        DATA + "tags/entity_type/cursed_mobs.json": json.dumps({"values": ["%s:cursed_zombie" % MOD]}),
        DATA + "loot_table/gameplay/relic_drop.json": json.dumps(
            {"pools": [{"entries": [{"type": "minecraft:item", "name": "%s:cursed_relic" % MOD}]}]}),
        DATA + "loot_modifiers/relic_drop.json": json.dumps(
            {"type": "neoforge:add_table", "table": "%s:gameplay/relic_drop" % MOD, "tag": "#%s:cursed_mobs" % MOD}),
        "src/main/resources/data/minecraft/tags/entity_type/zombies.json": json.dumps(
            {"replace": False, "values": ["%s:cursed_zombie" % MOD]}),
        JAVA + "registry/SorceryItems.java": '''package com.sorcery.epicfightsorcery.registry;
            public final class SorceryItems {
                public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(MOD_ID);
                public static final Object RELIC = REGISTRY.register("cursed_relic", () -> null);
            }''',
        JAVA + "registry/SorceryEntities.java": '''package com.sorcery.epicfightsorcery.registry;
            public final class SorceryEntities {
                public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
                public static final Object ZOMBIE = REGISTRY.register("cursed_zombie", () -> null);
            }''',
        JAVA + "registry/SorcerySounds.java": '''package com.sorcery.epicfightsorcery.registry;
            public final class SorcerySounds {
                public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, MOD_ID);
                public static final Object FLASH = SOUNDS.register("black_flash", () -> null);
                public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);
                public static final Object EMBER = PARTICLES.register("ce_ember", () -> null);
            }''',
        JAVA + "registry/SorceryAnimations.java": '''package com.sorcery.epicfightsorcery.registry;
            public final class SorceryAnimations {
                static void build(Object builder) { JAB = builder.nextAccessor("biped/combat/jab", null); }
            }''',
        JAVA + "book/Book.java": '''package com.sorcery.epicfightsorcery.book;
            // A key in a comment is not used: "book.epicfight_sorcery.only_in_a_comment"
            public final class Book {
                static final String TITLE = "book.epicfight_sorcery.title";
                static String tab(String id) { return "book.epicfight_sorcery.tab." + id; }
            }''',
        JAVA + "client/book/ClientBookState.java": '''package com.sorcery.epicfightsorcery.client.book;
            public final class ClientBookState { }''',
        JAVA + "client/book/BookScreen.java": '''package com.sorcery.epicfightsorcery.client.book;
            import net.minecraft.client.gui.screens.Screen;
            public final class BookScreen {
                static final Object ICON = ResourceLocation.fromNamespaceAndPath(
                        EpicFightSorcery.MOD_ID, "textures/item/cursed_relic.png");
            }''',
    }


class CheckRepoTest(unittest.TestCase):

    def run_on(self, changes=None, removed=()):
        """Writes the correct mod plus the given changes to a folder and runs every check on it."""
        files = correct_mod()
        files.update(changes or {})
        for path in removed:
            del files[path]
        with tempfile.TemporaryDirectory() as folder:
            for path, content in files.items():
                target = Path(folder) / path
                target.parent.mkdir(parents=True, exist_ok=True)
                if isinstance(content, bytes):
                    target.write_bytes(content)
                else:
                    target.write_text(content, encoding="utf-8")
            return check_repo.run_checks(folder)

    def expect(self, check, text, changes=None, removed=()):
        """The named check, and no other, must report an error that contains the text."""
        report = self.run_on(changes, removed)
        messages = ["%s: %s" % (p[2], p[4]) for p in report.errors(check)]
        self.assertTrue(any(text in m for m in messages), "the %s check did not report '%s'; it reported %s" % (check, text, messages))
        others = [p for p in report.errors() if p[1] != check]
        self.assertEqual([], others, "another check fired too")

    def expect_clean(self, changes=None):
        """No check may report anything."""
        report = self.run_on(changes)
        self.assertEqual([], report.errors())
        self.assertEqual([], report.warnings())

    def test_the_correct_mod_passes_every_check(self):
        self.expect_clean()

    def test_json_broken_file(self):
        self.expect("json", "not valid JSON", {DATA + "loot_table/gameplay/relic_drop.json": '{"pools": [}'})

    def test_json_key_written_twice(self):
        lang = '{"book.%s.title": "A", "book.%s.title": "B", "book.%s.tab.path": "P", ' % (MOD, MOD, MOD)
        lang += '"item.%s.cursed_relic": "R", "entity.%s.cursed_zombie": "Z"}' % (MOD, MOD)
        self.expect("json", "written twice", {ASSETS + "lang/en_us.json": lang})

    def test_file_name_with_a_capital_letter(self):
        self.expect("file-names", "does not allow", {ASSETS + "textures/item/Spare.png": png(16, 16)})

    def test_lang_key_used_in_code_is_missing(self):
        code = 'package com.sorcery.epicfightsorcery.book;\nclass Extra { String s = "book.epicfight_sorcery.missing"; }'
        self.expect("lang", '"book.epicfight_sorcery.missing" is not in en_us.json', {JAVA + "book/Extra.java": code})

    def test_lang_no_key_for_a_prefix_the_code_builds_on(self):
        code = 'package com.sorcery.epicfightsorcery.book;\nclass Extra { String s = "book.epicfight_sorcery.stage." + 1; }'
        self.expect("lang", "starts with", {JAVA + "book/Extra.java": code})

    def test_lang_registered_item_has_no_name(self):
        lang = {"entity.%s.cursed_zombie" % MOD: "Z", "book.%s.title" % MOD: "S", "book.%s.tab.path" % MOD: "P"}
        self.expect("lang", "has no name", {ASSETS + "lang/en_us.json": json.dumps(lang)})

    def test_lang_registered_effect_has_no_name(self):
        code = ("package com.sorcery.epicfightsorcery.registry;\nclass SorceryEffects {\n"
                " static final DeferredRegister<MobEffect> REGISTRY = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);\n"
                " static final Object MARK = REGISTRY.register(\"flash_mark\", () -> null);\n}")
        self.expect("lang", 'add "effect.%s.flash_mark"' % MOD, {JAVA + "registry/SorceryEffects.java": code})

    def test_lang_value_that_is_no_text(self):
        lang = json.loads(correct_mod()[ASSETS + "lang/en_us.json"])
        self.expect("lang", "needs a text value", {ASSETS + "lang/en_us.json": json.dumps(dict(lang, extra=3))})

    def test_lang_file_is_gone(self):
        self.expect("lang", "is missing", removed=[ASSETS + "lang/en_us.json"])

    def test_models_parent_does_not_exist(self):
        self.expect("models", "points at the model", {ASSETS + "models/item/egg.json": json.dumps({"parent": "%s:item/gone" % MOD})})

    def test_models_registered_item_has_no_model(self):
        self.expect("models", "has no model file", removed=[ASSETS + "models/item/cursed_relic.json"])

    def test_models_texture_does_not_exist(self):
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/cursed_relik" % MOD}}
        self.expect("models", "cursed_relik", {ASSETS + "models/item/cursed_relic.json": json.dumps(model)})

    def test_textures_animated_strip_with_a_cut_frame(self):
        self.expect("textures", "multiple of its width", {ASSETS + "textures/item/cursed_relic.png": png(16, 40)})

    def test_textures_file_is_not_a_png(self):
        self.expect("textures", "not a PNG", {ASSETS + "textures/particle/ce_ember.png": b"GIF89a"})

    def test_textures_named_in_code_does_not_exist(self):
        code = correct_mod()[JAVA + "client/book/BookScreen.java"].replace("cursed_relic.png", "book_icon.png")
        self.expect("textures", "book_icon.png", {JAVA + "client/book/BookScreen.java": code})

    def test_textures_named_in_code_and_handed_on(self):
        code = "package com.sorcery.epicfightsorcery.client.book;\nclass Extra { static final Object PAGE = %s; }"
        self.expect("textures", "gui/page.png", {JAVA + "client/book/Extra.java": code % 'picture("textures/gui/page.png")'})
        for not_ours in ('ResourceLocation.withDefaultNamespace("textures/gui/page.png")',
                         'ResourceLocation.fromNamespaceAndPath("epicfight", "textures/gui/page.png")'):
            self.expect_clean({JAVA + "client/book/Extra.java": code % not_ours})

    def test_textures_animation_without_its_picture(self):
        self.expect("textures", "has no texture next to it", {ASSETS + "textures/item/gone.png.mcmeta": "{}"})

    def test_animations_registered_clip_has_no_file(self):
        self.expect("animations", "registers the clip", removed=[ASSETS + "animmodels/animations/biped/combat/jab.json"])

    def test_animations_clip_whose_name_is_a_constant(self):
        code = ('package com.sorcery.epicfightsorcery.registry;\nclass Extra {\n static final String BENT_%s = "biped/skill/bent";\n'
                " void build(Object builder) { BENT = builder.nextAccessor(BENT_%s, null); }\n}")
        self.expect("animations", 'registers the clip "biped/skill/bent"', {JAVA + "registry/Extra.java": code % ("FILE", "FILE")})
        self.expect_clean({JAVA + "registry/Extra.java": code % ("ID", "ID")})

    def test_animations_clip_of_another_shape(self):
        clip = ASSETS + "animmodels/animations/biped/combat/jab.json"
        self.expect("animations", 'has no "animation" list', {clip: json.dumps({"animation": []})})
        self.expect("animations", 'a track needs "name"', {clip: json.dumps({"animation": [{"name": "Root", "time": [0.0]}]})})
        track = {"name": "Root", "time": [0.0, 0.5], "transform": [[1.0] * 16]}
        self.expect("animations", "has 2 times but 1 poses", {clip: json.dumps({"animation": [track]})})

    def test_animations_times_out_of_order(self):
        clip = {"animation": [{"name": "Root", "time": [0.5, 0.0], "transform": [[1.0] * 16, [1.0] * 16]}]}
        self.expect("animations", "ascending", {ASSETS + "animmodels/animations/biped/combat/jab.json": json.dumps(clip)})

    def test_animations_body_in_the_floor(self):
        track = {"name": "Coord", "time": [0.0], "transform": [[0.0] * 16]}
        clip = {"animation": [track, dict(track, name="Root")]}
        self.expect("animations", "in the floor", {ASSETS + "animmodels/animations/biped/combat/jab.json": json.dumps(clip)})

    def test_sounds_registered_sound_is_not_in_sounds_json(self):
        self.expect("sounds-particles", "would be silent", {ASSETS + "sounds.json": "{}"})

    def test_sounds_registered_through_a_method(self):
        code = ("package com.sorcery.epicfightsorcery.registry;\nclass Extra {\n"
                " static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);\n"
                " static final Object HIT = sound(\"hit.light\");\n"
                " private static Object sound(String name) {\n  return REGISTRY.register(name, () -> null);\n }\n}")
        self.expect("sounds-particles", 'the sound "hit.light" is not in', {JAVA + "registry/Extra.java": code})

    def test_sounds_file_does_not_exist(self):
        self.expect("sounds-particles", "black_flash.ogg", removed=[ASSETS + "sounds/black_flash.ogg"])

    def test_particles_registered_particle_has_no_file(self):
        self.expect("sounds-particles", "has no file", removed=[ASSETS + "particles/ce_ember.json"])

    def test_particles_texture_does_not_exist(self):
        self.expect("sounds-particles", "textures/particle/ce_ember.png", removed=[ASSETS + "textures/particle/ce_ember.png"])

    def test_data_ids_typo_in_a_tag(self):
        tag = {"values": ["%s:cursed_zombi" % MOD]}
        self.expect("data-ids", "not a registered entity_type", {DATA + "tags/entity_type/cursed_mobs.json": json.dumps(tag)})

    def test_data_ids_loot_table_names_an_unknown_item(self):
        table = {"pools": [{"entries": [{"type": "minecraft:item", "name": "%s:cursed_relik" % MOD}]}]}
        self.expect("data-ids", "nothing with that name", {DATA + "loot_table/gameplay/relic_drop.json": json.dumps(table)})

    def test_data_ids_modifier_names_a_tag_without_a_file(self):
        modifier = {"table": "%s:gameplay/relic_drop" % MOD, "tag": "#%s:cursed_mob" % MOD}
        self.expect("data-ids", "no tag file", {DATA + "loot_modifiers/relic_drop.json": json.dumps(modifier)})

    def test_data_ids_replacing_a_vanilla_tag(self):
        tag = {"replace": True, "values": ["%s:cursed_zombie" % MOD]}
        self.expect("data-ids", "replace", {"src/main/resources/data/minecraft/tags/entity_type/zombies.json": json.dumps(tag)})

    def test_sides_common_code_imports_a_client_class(self):
        code = "package com.sorcery.epicfightsorcery.book;\nimport net.minecraft.client.Minecraft;\nclass Extra { }"
        self.expect("sides", "client-only class net.minecraft.client.Minecraft", {JAVA + "book/Extra.java": code})

    def test_sides_common_code_names_a_client_class_in_full(self):
        code = "package com.sorcery.epicfightsorcery.book;\nclass Extra { Object mc = net.minecraft.client.Minecraft.getInstance(); }"
        self.expect("sides", "client-only class net.minecraft.client.Minecraft", {JAVA + "book/Extra.java": code})

    def test_sides_common_code_imports_the_mods_own_client_class(self):
        code = "package com.sorcery.epicfightsorcery.book;\nimport com.sorcery.epicfightsorcery.client.book.BookScreen;\nclass Extra { }"
        self.expect("sides", "client-only class com.sorcery.epicfightsorcery.client.book.BookScreen", {JAVA + "book/Extra.java": code})

    def test_sides_common_code_imports_a_whole_client_package(self):
        code = "package com.sorcery.epicfightsorcery.book;\nimport com.sorcery.epicfightsorcery.client.book.*;\nclass Extra { }"
        self.expect("sides", "client-only class com.sorcery.epicfightsorcery.client.book", {JAVA + "book/Extra.java": code})

    def test_sides_common_code_imports_epic_fights_client_api(self):
        code = "package com.sorcery.epicfightsorcery.book;\nimport yesman.epicfight.api.client.model.Meshes;\nclass Extra { }"
        self.expect("sides", "client-only class yesman.epicfight.api.client.model.Meshes", {JAVA + "book/Extra.java": code})

    def test_sides_a_reviewed_exception_passes_and_nothing_else_in_that_file_does(self):
        skill = "com/sorcery/epicfightsorcery/book/DemoSkill.java"
        code = ("package com.sorcery.epicfightsorcery.book;\nimport net.minecraft.client.gui.GuiGraphics;\n"
                "class DemoSkill { void drawOnGui(GuiGraphics graphics) { } }")
        allowed_before = dict(check_repo.ALLOWED_CLIENT_USES)
        check_repo.ALLOWED_CLIENT_USES[skill] = {"net.minecraft.client.gui.GuiGraphics"}
        try:
            self.assertEqual([], self.run_on({"src/main/java/" + skill: code}).errors())
            more = code.replace("class DemoSkill {", "class DemoSkill { Object mc = net.minecraft.client.Minecraft.getInstance();")
            self.expect("sides", "client-only class net.minecraft.client.Minecraft", {"src/main/java/" + skill: more})
        finally:
            check_repo.ALLOWED_CLIENT_USES.clear()
            check_repo.ALLOWED_CLIENT_USES.update(allowed_before)

    def test_known_traps_set_modified_damage(self):
        code = "package com.sorcery.epicfightsorcery.book;\nclass Extra { void hit(Object e) { e.setModifiedDamage(2.0F); } }"
        self.expect("known-traps", "setModifiedDamage", {JAVA + "book/Extra.java": code})

    def test_known_traps_damage_past_the_config(self):
        code = "package com.sorcery.epicfightsorcery.book;\nclass Extra {\n void hit(E e) { e.hurt(source, 5.0F); } }"
        self.expect("known-traps", "deals damage by itself", {JAVA + "book/Extra.java": code})
        code = "package com.sorcery.epicfightsorcery.book;\nclass Extra {\n void hit(P p) { p.attack(a, b, InteractionHand.MAIN_HAND); } }"
        self.expect("known-traps", "deals damage by itself", {JAVA + "book/Extra.java": code})

    def test_known_traps_placeholder_package_and_folder(self):
        code = "package com.sorcery.epicfightsorcery.book;\nimport com.example.efsorcery.Flash;\nclass Extra { }"
        self.expect("known-traps", 'placeholder package "com.example"', {JAVA + "book/Extra.java": code})
        self.expect("known-traps", "is in the placeholder namespace", {"src/main/resources/assets/efsorcery/notes.txt": "x"})

    def test_known_traps_placeholder_namespace(self):
        code = 'package com.sorcery.epicfightsorcery.book;\nclass Extra { String id = "efsorcery:black_flash"; }'
        self.expect("known-traps", "placeholder namespace", {JAVA + "book/Extra.java": code})

    def test_comment_dates(self):
        for comment in ("// so since Dec 27", "/** Moved on 2026-12-22. */", "/**\n * The review of 20 December.\n */", "// (the author, 3rd of May)"):
            self.expect("comment-dates", "in a comment", {JAVA + "book/Extra.java": "package com.sorcery.epicfightsorcery.book;\n%s\nclass Extra { }" % comment})
        test = "src/test/java/com/sorcery/epicfightsorcery/book/ExtraTest.java"
        self.expect("comment-dates", 'the date "Dec 27"', {test: "package com.sorcery.epicfightsorcery.book;\n// new on Dec 27\nclass ExtraTest { }"})

    def test_comment_dates_leaves_other_numbers_and_strings_alone(self):
        code = 'package com.sorcery.epicfightsorcery.book;\n// Decision 2.8: 27 decibels. It may 3 times.\nclass Extra { String day = "Dec 27"; }'
        self.expect_clean({JAVA + "book/Extra.java": code})

    def test_comment_dates_where_an_old_save_is_read(self):
        self.expect_clean({"docs/agents/code-map.md": LAYOUT.replace("├── book/", "├── core/  # core\n│   └── data/  # data\n├── book/"),
                           JAVA + "core/data/SorceryData.java": "package com.sorcery.epicfightsorcery.core.data;\n// A save from before Dec 26.\nclass SorceryData { }"})

    def test_entity_keys(self):
        for field in ("private static final Map<ServerPlayer, String> SEEN = new WeakHashMap<>();", "static final Set<LivingEntity> MET = new HashSet<>();",
                      "private static final java.util.Map<\n Player, Integer> TIMES = new HashMap<>();"):
            self.expect("entity-keys", "two entities with the same id are one key",
                        {JAVA + "book/Extra.java": "package com.sorcery.epicfightsorcery.book;\nclass Extra { %s }" % field})

    def test_entity_keys_leaves_other_maps_alone(self):
        code = ("package com.sorcery.epicfightsorcery.book;\nclass Extra {\n private static final Map<UUID, ServerPlayer> BY_ID = new HashMap<>();\n"
                " private final Set<LivingEntity> met = new HashSet<>();\n static void meets(Set<LivingEntity> all) { }\n static final Map<EntityType<?>, Integer> KINDS = Map.of();\n}")
        self.expect_clean({JAVA + "book/Extra.java": code})

    def test_entity_keys_a_reason_nobody_needs(self):
        self.expect("entity-keys", "take it out of ENTITY_KEYS",
                    {JAVA + "client/StyleStepSounds.java": "package com.sorcery.epicfightsorcery.client;\nclass StyleStepSounds { }"})

    def test_mod_metadata_broken_toml(self):
        self.expect("mod-metadata", "not valid TOML", {"src/main/resources/META-INF/neoforge.mods.toml": "[[mods]\nmodId = "})

    def test_mod_metadata_that_names_nothing(self):
        self.expect("mod-metadata", "needs a [[mods]] block", {"src/main/resources/META-INF/neoforge.mods.toml": 'modLoader = "javafml"\n'})
        self.expect("mod-metadata", "pack_format", {"src/main/resources/pack.mcmeta": json.dumps({"pack": {}})})

    def test_committed_files_that_do_not_belong(self):
        for path, what in (("bin/options.txt", "Gradle or the IDE creates"), ("notes/logs/a.txt", "game logs"), ("a.log", "generated or system file"),
                           (".env", "holds secrets"), ("libs/other.jar", "a jar"), (".claude/settings.json", "local Claude Code folder")):
            self.expect("committed-files", what, {path: "x"})
        self.expect("committed-files", "files over 5 MB", {"docs/film.bin": b"0" * (5 * 1024 * 1024 + 1)})

    def test_committed_files_personal_instructions(self):
        self.expect("committed-files", "personal Claude instructions", {"CLAUDE.local.md": "my notes"})

    def test_committed_files_merge_conflict_marker(self):
        self.expect("committed-files", "merge conflict marker", {"docs/notes.md": "<<<<<<< HEAD\none\n=======\ntwo\n>>>>>>> branch\n"})

    def test_committed_files_russian_text(self):
        code = "package com.sorcery.epicfightsorcery.book;\n// \u0443\u0434\u0430\u0440 \u043a\u0443\u043b\u0430\u043a\u043e\u043c\nclass Extra { }"
        self.expect("committed-files", "Russian text", {JAVA + "book/Extra.java": code})

    def test_links_to_a_file_that_is_gone(self):
        self.expect("links", '"b.md", which does not exist', {"docs/a.md": "Read [the plan](b.md).\n"})
        self.expect("links", '"b.md", which does not exist', {"docs/a.md": "Read [the plan].\n\n[the plan]: b.md\n"})

    def test_links_to_a_heading_that_is_gone(self):
        self.expect("links", "docs/b.md has no such heading",
                    {"docs/a.md": "[Old](b.md#2-old-name)\n", "docs/b.md": "## 2. New name\n"})
        self.expect("links", "docs/a.md has no such heading", {"docs/a.md": "[Below](#below)\n"})

    def test_links_that_are_right(self):
        self.expect_clean({
            "docs/a.md": "[File](plan/b.md) [heading](plan/b.md#2-the-files-name-x) [twice](plan/b.md#again-1)\n"
                         "[folder](plan/) [up](../README.md) [web](https://example.com/x.md#y) [here](#top)\n# Top\n",
            "docs/plan/b.md": "## 2. The file's `name`, x\n## Again\n## Again\n"})

    def test_links_in_code_are_not_links(self):
        self.expect_clean({"docs/a.md": "Write `[text](gone.md)`.\n```\n[text](gone.md)\n# No heading\n```\n"})

    def test_layout_new_package_has_no_line(self):
        code = "package com.sorcery.epicfightsorcery.combat;\nclass Extra { }"
        self.expect("layout", 'no line for the package "combat"', {JAVA + "combat/Extra.java": code})

    def test_layout_a_package_in_a_group_needs_its_line(self):
        code = "package com.sorcery.epicfightsorcery.combat.fist;\nclass Extra { }"
        group = LAYOUT.replace("├── book/", "├── combat/  # the fight\n├── book/")
        self.expect("layout", 'no line for the package "combat/fist"',
                    {"docs/agents/code-map.md": group, JAVA + "combat/fist/Extra.java": code})
        described = group.replace("├── book/", "│   └── fist/  # bare hands\n├── book/")
        self.expect_clean({"docs/agents/code-map.md": described, JAVA + "combat/fist/Extra.java": code})

    def test_layout_a_package_below_one_with_classes_needs_none(self):
        self.expect_clean({JAVA + "book/pages/Extra.java":
                           "package com.sorcery.epicfightsorcery.book.pages;\nclass Extra { }"})

    def test_layout_names_a_package_in_the_wrong_group(self):
        self.expect("layout", '"registry/relics", which does not exist',
                    {"docs/agents/code-map.md": LAYOUT.replace("├── book/", "│   └── relics/  # relics\n├── book/")})

    def test_layout_line_without_a_description(self):
        self.expect("layout", 'no line for the package "book"', {"docs/agents/code-map.md": LAYOUT.replace("book/  # the book", "book/")})

    def test_layout_is_missing(self):
        self.expect("layout", "has no project layout", {"docs/agents/code-map.md": "# A mod\n"})

    def test_layout_without_the_entry_class(self):
        self.expect("layout", "EpicFightSorcery", removed=[JAVA + "EpicFightSorcery.java"])

    def test_layout_names_a_package_that_is_gone(self):
        self.expect("layout", '"relics", which does not exist', {"docs/agents/code-map.md": LAYOUT.replace("├── book/", "├── relics/  # relics\n├── book/")})


if __name__ == "__main__":
    unittest.main(verbosity=1)
