package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Every mixin of the mod is held against the class it is woven into, in the Minecraft and the Epic Fight the mod is built
 * against. A wrong name is seen by no compiler. It stops the game when that class is loaded, and where a mixin says
 * {@code require = 0} it stops nothing: what the mixin is for is only missing.
 */
class MixinTargetsTest {
    private static final Path LIST = Path.of("src/main/resources/epicfight_sorcery.mixins.json");
    private static final Path MOD_FILE = Path.of("src/main/resources/META-INF/neoforge.mods.toml");
    /** Mixins that change every one of several calls of the same name, or choose among them when they run. All others hang on one place. */
    private static final Set<String> SEVERAL_PLACES = Set.of("client.GuiMixin");

    private final List<String> problems = new ArrayList<>();
    private String mixinName;
    private ClassNode mixin;
    private ClassNode target;

    @Test
    void everyMixinIsOnceInTheListOfTheSideThatHasItsTarget() throws Exception {
        JsonObject list = JsonParser.parseString(Files.readString(LIST)).getAsJsonObject();
        assertEquals(MixinTargetsTest.class.getPackageName(), list.get("package").getAsString());
        List<String> mixins = CompiledMixins.names();
        // A class that only a client has would stop a dedicated server, so its mixin belongs into the list "client".
        assertEquals(mixins.stream().filter(name -> name.startsWith("client.")).toList(), entries(list, "client"));
        assertEquals(mixins.stream().filter(name -> !name.startsWith("client.")).toList(), entries(list, "mixins"));
        assertEquals(List.of(), mixins.stream().filter(name -> !name.startsWith("client.")
            && CompiledMixins.targetOf(CompiledMixins.mixin(name)).contains("/client/")).toList(), "these are woven into a class a server does not have");
        assertEquals(1, list.getAsJsonObject("injectors").get("defaultRequire").getAsInt(), "a mixin that finds its place nowhere has to say so");
        assertTrue(Files.readAllLines(MOD_FILE).contains("config = \"" + LIST.getFileName() + "\""), "the mod does not name its list of mixins");
    }

    private static List<String> entries(JsonObject list, String side) {
        return list.getAsJsonArray(side).asList().stream().map(JsonElement::getAsString).sorted().toList();
    }

    @Test
    void everythingAMixinNamesIsInItsTarget() throws Exception {
        for (String name : CompiledMixins.names()) {
            this.mixinName = name;
            this.mixin = CompiledMixins.mixin(name);
            this.target = CompiledMixins.read(CompiledMixins.targetOf(this.mixin));
            int looked = 0;
            for (FieldNode field : this.mixin.fields) {
                if (CompiledMixins.annotation(field.visibleAnnotations, CompiledMixins.MIXIN + "Shadow") != null) {
                    this.shadowField(field);
                    looked++;
                }
            }
            for (MethodNode method : this.mixin.methods) {
                looked += this.method(method) ? 1 : 0;
            }
            this.want(looked > 0, "it does nothing this test knows");
            boolean hasParent = !this.mixin.superName.equals("java/lang/Object");
            this.want(!hasParent || this.mixin.superName.equals(this.target.superName), "its parent is not the one of " + this.target.name);
        }
        assertEquals(List.of(), this.problems);
    }

    /** Before these two calls there is nothing to see yet: the camera has its old place, and the old slot is selected. */
    @Test
    void theCameraAndTheChosenSlotAreLookedAtAfterTheyChanged() {
        assertEquals("AFTER", shift("client.GameRendererMixin", "sorcery$cameraIsPlaced"));
        assertEquals("AFTER", shift("client.MinecraftMixin", "sorcery$aSlotWasSelected"));
    }

    private static String shift(String mixin, String handler) {
        Map<String, Object> said = CompiledMixins.onMethod(CompiledMixins.mixin(mixin), handler, ".Inject");
        AnnotationNode at = (AnnotationNode) CompiledMixins.list(said.get("at")).getFirst();
        // An enum value is kept as its type and its name.
        return CompiledMixins.values(at).get("shift") instanceof String[] value ? value[1] : "none";
    }

    private void want(boolean isSo, String otherwise) {
        if (!isSo) {
            this.problems.add(this.mixinName + ": " + otherwise);
        }
    }

    private static boolean isStatic(int access) {
        return (access & Opcodes.ACC_STATIC) != 0;
    }

    private void shadowField(FieldNode field) {
        this.want(this.target.fields.stream().anyMatch(one -> one.name.equals(field.name) && one.desc.equals(field.desc)
            && isStatic(one.access) == isStatic(field.access)), "no field " + field.name + " " + field.desc);
    }

    /** True for a method that names something of the target. */
    private boolean method(MethodNode method) {
        boolean named = false;
        for (AnnotationNode annotation : CompiledMixins.all(method)) {
            String type = Type.getType(annotation.desc).getClassName();
            Map<String, Object> said = CompiledMixins.values(annotation);
            switch (type.substring(type.lastIndexOf('.') + 1)) {
                case "Shadow" -> this.want(this.target.methods.stream().anyMatch(one -> one.name.equals(method.name) && one.desc.equals(method.desc)
                    && isStatic(one.access) == isStatic(method.access)), "no method " + method.name + method.desc);
                case "Invoker" -> this.want(this.target.methods.stream().anyMatch(one -> one.name.equals(said.get("value")) && one.desc.equals(method.desc)),
                    "no method " + said.get("value") + method.desc);
                case "Accessor" -> this.want(this.target.fields.stream().anyMatch(one -> one.name.equals(said.get("value"))
                    && one.desc.equals(Type.getReturnType(method.desc).getDescriptor())), "no field " + said.get("value"));
                case "Inject", "ModifyArg", "ModifyExpressionValue", "ModifyReturnValue", "WrapOperation", "WrapWithCondition", "WrapMethod" ->
                    this.injector(method, type.substring(type.lastIndexOf('.') + 1), said);
                case "Unique", "Override" -> {
                    continue;
                }
                default -> this.problems.add(this.mixinName + ": teach this test what @" + type + " needs");
            }
            named = true;
        }
        boolean ownMethod = !named && !method.name.startsWith("<") && (method.access & Opcodes.ACC_SYNTHETIC) == 0;
        // Woven in, it would take the place of the target's method without a word.
        this.want(!ownMethod || this.target.methods.stream().noneMatch(one -> one.name.equals(method.name) && one.desc.equals(method.desc)),
            this.target.name + " has a method " + method.name + " of its own");
        return named;
    }

    private void injector(MethodNode handler, String kind, Map<String, Object> said) {
        for (Object selector : CompiledMixins.list(said.get("method"))) {
            String wanted = (String) selector;
            int bracket = wanted.indexOf('(');
            List<MethodNode> found = this.target.methods.stream().filter(one -> bracket < 0 ? one.name.equals(wanted) : (one.name + one.desc).equals(wanted)).toList();
            this.want(found.size() == 1, handler.name + " names " + wanted + ", which " + found.size() + " methods are called");
            if (found.size() != 1) {
                continue;
            }
            MethodNode into = found.getFirst();
            this.want(isStatic(into.access) == isStatic(handler.access), handler.name + ": both or none of it and " + wanted + " are static");
            if (kind.equals("WrapMethod")) {
                this.wantHead(handler, into, Stream.concat(Arrays.stream(Type.getArgumentTypes(into.desc)), Stream.of(type("com/llamalad7/mixinextras/injector/wrapoperation/Operation"))).toList());
                this.want(Type.getReturnType(handler.desc).equals(Type.getReturnType(into.desc)), handler.name + " gives back something else than " + wanted);
                continue;
            }
            List<?> places = CompiledMixins.list(said.get("at"));
            this.want(!places.isEmpty(), handler.name + " has no place");
            for (Object at : places) {
                this.place(handler, kind, said, into, CompiledMixins.values((AnnotationNode) at));
            }
        }
    }

    private void place(MethodNode handler, String kind, Map<String, Object> said, MethodNode into, Map<String, Object> at) {
        String where = (String) at.get("value");
        AbstractInsnNode met = null;
        if (where.equals("INVOKE") || where.equals("FIELD")) {
            String name = (String) at.get("target");
            List<AbstractInsnNode> found = CompiledMixins.code(into).stream().filter(one -> isNamed(one, where, name)
                && (at.get("opcode") == null || one.getOpcode() == (Integer) at.get("opcode"))).toList();
            this.want(found.size() == 1 || found.size() > 1 && SEVERAL_PLACES.contains(this.mixinName),
                handler.name + ": " + into.name + " has " + found.size() + " places " + name);
            if (found.isEmpty()) {
                return;
            }
            met = found.getFirst();
        } else {
            this.want(Set.of("HEAD", "TAIL", "RETURN").contains(where), "teach this test what the place " + where + " is");
        }
        if (kind.equals("Inject")) {
            this.inject(handler, said, into, where);
        } else if (kind.equals("ModifyReturnValue")) {
            Type answer = Type.getReturnType(into.desc);
            this.want(where.equals("RETURN") && Type.getReturnType(handler.desc).equals(answer), handler.name + " does not change what " + into.name + " answers");
            this.wantHead(handler, into, List.of(answer));
        } else {
            this.want(met instanceof MethodInsnNode, handler.name + " changes a call and names none");
            if (met instanceof MethodInsnNode call) {
                this.changesACall(handler, kind, said, into, call);
            }
        }
    }

    /** "Lowner;name(args)result" or "Lowner;name:type", also without the owner. */
    private static boolean isNamed(AbstractInsnNode instruction, String where, String name) {
        String full = where.equals("INVOKE") && instruction instanceof MethodInsnNode call ? "L" + call.owner + ";" + call.name + call.desc
            : where.equals("FIELD") && instruction instanceof FieldInsnNode field ? "L" + field.owner + ";" + field.name + ":" + field.desc : null;
        return full != null && (full.equals(name) || full.substring(full.indexOf(';') + 1).equals(name));
    }

    private static Type type(String name) {
        return Type.getObjectType(name);
    }

    private void inject(MethodNode handler, Map<String, Object> said, MethodNode into, String where) {
        boolean answers = !Type.getReturnType(into.desc).equals(Type.VOID_TYPE);
        Type callback = type("org/spongepowered/asm/mixin/injection/callback/CallbackInfo" + (answers ? "Returnable" : ""));
        List<Type> asked = List.of(Type.getArgumentTypes(handler.desc));
        // A handler takes everything the method is asked with, or nothing of it.
        this.want(asked.equals(List.of(callback)) || asked.equals(Stream.concat(Arrays.stream(Type.getArgumentTypes(into.desc)), Stream.of(callback)).toList()),
            handler.name + handler.desc + " does not fit " + into.name + into.desc);
        List<String> does = CompiledMixins.code(handler).stream().filter(one -> one instanceof MethodInsnNode call && call.owner.equals(callback.getInternalName()))
            .map(one -> ((MethodInsnNode) one).name).toList();
        boolean ends = does.contains("cancel") || does.contains("setReturnValue");
        this.want(!does.contains("getReturnValue") || where.equals("RETURN") || where.equals("TAIL"), handler.name + " reads an answer that is not there yet");
        this.want(!ends || Boolean.TRUE.equals(said.get("cancellable")), handler.name + " ends the method and is not cancellable: the game would stop there");
    }

    private void changesACall(MethodNode handler, String kind, Map<String, Object> said, MethodNode into, MethodInsnNode call) {
        List<Type> args = List.of(Type.getArgumentTypes(call.desc));
        List<Type> withOwner = call.getOpcode() == Opcodes.INVOKESTATIC ? args : Stream.concat(Stream.of(type(call.owner)), args.stream()).toList();
        Type gives = Type.getReturnType(handler.desc);
        Type result = Type.getReturnType(call.desc);
        switch (kind) {
            case "ModifyArg" -> {
                int index = said.get("index") == null ? -1 : (Integer) said.get("index");
                this.want(index >= 0 && index < args.size() && args.get(index).equals(gives), handler.name + ": argument " + index + " of " + call.name + " is no " + gives);
                List<Type> asked = List.of(Type.getArgumentTypes(handler.desc));
                this.want(asked.equals(args) || asked.equals(List.of(gives)), handler.name + handler.desc + " does not fit " + call.name + call.desc);
                // Asked with all of them, it gives back one of the same type, changed or as it was: that has to be the one it stands for.
                int slot = 1 + args.subList(0, Math.max(index, 0)).stream().mapToInt(Type::getSize).sum();
                this.want(!asked.equals(args) || CompiledMixins.code(handler).stream().anyMatch(one -> one instanceof VarInsnNode read && read.var == slot),
                    handler.name + " does not look at argument " + index + ", which it changes");
            }
            case "ModifyExpressionValue" -> {
                this.want(gives.equals(result), handler.name + " gives " + gives + " for " + result);
                this.wantHead(handler, into, List.of(result));
            }
            case "WrapWithCondition" -> {
                this.want(gives.equals(Type.BOOLEAN_TYPE) && result.equals(Type.VOID_TYPE), handler.name + " can only keep a call back that answers nothing");
                this.wantHead(handler, into, withOwner);
            }
            default -> {
                this.want(gives.equals(result), handler.name + " gives " + gives + " for " + result);
                this.wantHead(handler, into, Stream.concat(withOwner.stream(), Stream.of(type("com/llamalad7/mixinextras/injector/wrapoperation/Operation"))).toList());
            }
        }
    }

    /** What a handler is asked with: first these, then what the target was asked with, all of it in order or single ones marked {@code @Local}. */
    private void wantHead(MethodNode handler, MethodNode into, List<Type> head) {
        List<Type> asked = List.of(Type.getArgumentTypes(handler.desc));
        boolean begins = asked.size() >= head.size() && asked.subList(0, head.size()).equals(head);
        this.want(begins, handler.name + handler.desc + " has to begin with " + head);
        if (!begins) {
            return;
        }
        List<Type> targetArgs = List.of(Type.getArgumentTypes(into.desc));
        List<Type> rest = asked.subList(head.size(), asked.size());
        boolean marked = !rest.isEmpty() && IntStream.range(head.size(), asked.size()).allMatch(i ->
            Stream.of(handler.visibleParameterAnnotations, handler.invisibleParameterAnnotations).filter(all -> all != null && all[i] != null)
                .flatMap(all -> all[i].stream()).anyMatch(one -> one.desc.endsWith("/Local;")));
        if (marked) {
            // Found by its type alone, so the target may be asked with one of that type only.
            rest.forEach(one -> this.want(targetArgs.stream().filter(one::equals).count() == 1, handler.name + ": " + into.name + into.desc + " is not asked with one " + one));
        } else {
            this.want(rest.size() <= targetArgs.size() && rest.equals(targetArgs.subList(0, rest.size())), handler.name + ": " + rest + " is not what " + into.name + into.desc + " is asked with");
        }
    }
}
