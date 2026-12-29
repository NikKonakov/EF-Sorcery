package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Reads the mod's mixins and the classes they are woven into as compiled files, without loading them: a mixin cannot be
 * loaded like another class, and most of the targets need a running game.
 */
final class CompiledMixins {
    static final String MIXIN = "org.spongepowered.asm.mixin.";
    static final String AT = MIXIN + "injection.At";
    private static final Path SOURCES = Path.of("src/main/java");
    private static final String PACKAGE = "com/sorcery/epicfightsorcery/mixin";

    private CompiledMixins() {}

    /** The class file of this name, with "/" between the packages. */
    static ClassNode read(String name) {
        try (InputStream file = CompiledMixins.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(file, "there is no class " + name);
            ClassNode node = new ClassNode();
            new ClassReader(file).accept(node, ClassReader.SKIP_DEBUG);
            return node;
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    /** One mixin of the mod by the name the mixin list gives it, such as "client.GuiMixin". */
    static ClassNode mixin(String name) {
        return read(PACKAGE + "/" + name.replace('.', '/'));
    }

    /** The name of every class of the mixin package that is a mixin, as the mixin list writes it. */
    static List<String> names() throws IOException {
        Path folder = SOURCES.resolve(PACKAGE);
        List<String> names;
        try (Stream<Path> files = Files.walk(folder)) {
            names = files.filter(file -> file.toString().endsWith(".java"))
                .map(file -> folder.relativize(file).toString().replace(".java", "").replace('\\', '.').replace('/', '.'))
                .filter(name -> annotation(mixin(name).invisibleAnnotations, MIXIN + "Mixin") != null).sorted().toList();
        }
        assertFalse(names.isEmpty(), "no mixin found in " + folder);
        return names;
    }

    /** The class a mixin is woven into. */
    static String targetOf(ClassNode mixin) {
        Map<String, Object> said = values(annotation(mixin.invisibleAnnotations, MIXIN + "Mixin"));
        List<String> targets = new ArrayList<>();
        list(said.get("value")).forEach(type -> targets.add(((Type) type).getInternalName()));
        list(said.get("targets")).forEach(name -> targets.add(((String) name).replace('.', '/')));
        assertEquals(1, targets.size(), mixin.name + " is woven into " + targets);
        return targets.getFirst();
    }

    static AnnotationNode annotation(List<AnnotationNode> annotations, String type) {
        return annotations == null ? null : annotations.stream().filter(one -> Type.getType(one.desc).getClassName().equals(type)).findFirst().orElse(null);
    }

    /** The annotation of this kind on a method of a mixin. */
    static Map<String, Object> onMethod(ClassNode mixin, String method, String type) {
        MethodNode handler = mixin.methods.stream().filter(one -> one.name.equals(method)).findFirst().orElseThrow();
        return values(all(handler).stream().filter(one -> Type.getType(one.desc).getClassName().endsWith(type)).findFirst().orElseThrow());
    }

    static List<AnnotationNode> all(MethodNode method) {
        return Stream.of(method.visibleAnnotations, method.invisibleAnnotations).filter(list -> list != null).flatMap(List::stream).toList();
    }

    static Map<String, Object> values(AnnotationNode annotation) {
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; annotation.values != null && i < annotation.values.size(); i += 2) {
            values.put((String) annotation.values.get(i), annotation.values.get(i + 1));
        }
        return values;
    }

    /** What an annotation says as a list, also when it says one thing or nothing. */
    static List<?> list(Object value) {
        return value == null ? List.of() : value instanceof List<?> many ? many : List.of(value);
    }

    static List<AbstractInsnNode> code(MethodNode method) {
        return List.of(method.instructions.toArray());
    }

    /** The method of this name, which has to be the only one. */
    static MethodNode method(ClassNode owner, String name) {
        List<MethodNode> found = owner.methods.stream().filter(node -> node.name.equals(name)).toList();
        assertEquals(1, found.size(), owner.name + " has " + found.size() + " methods " + name);
        return found.getFirst();
    }
}
