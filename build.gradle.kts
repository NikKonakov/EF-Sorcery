plugins {
    java
    id("net.neoforged.moddev") version "2.0.134"
}

val modId: String by project
val modVersion: String by project
val mcVersion: String by project
val neoforgeVersion: String by project
val parchmentMcVersion: String by project
val parchmentMappingsVersion: String by project
val epicfightVersion: String by project

version = modVersion
group = "com.sorcery"

java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))

repositories {
    // Epic Fight is distributed through Modrinth's Maven.
    exclusiveContent {
        forRepository { maven { name = "Modrinth"; url = uri("https://api.modrinth.com/maven") } }
        filter { includeGroup("maven.modrinth") }
    }
}

// The tests that run inside a server have a source folder of their own, src/gametest. The development
// runs load it as a part of the mod, so the tests may use everything the mod has; the built jar is made
// from src/main alone and does not carry them.
val gameTest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[gameTest.implementationConfigurationName].extendsFrom(configurations.implementation.get())

// The test server has a folder of its own: it neither sees nor changes the settings you play with.
val gameTestFolder = layout.projectDirectory.dir("run/game-tests")

neoForge {
    version = neoforgeVersion

    parchment {
        mappingsVersion.set(parchmentMappingsVersion)
        minecraftVersion.set(parchmentMcVersion)
    }

    runs {
        create("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        create("server") {
            server()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        // A dedicated server with no window that runs the GameTests of src/gametest and
        // then stops by itself. Its exit code is the number of failed tests, so CI can use it
        // to check that the mod loads on a server: ./gradlew runGameTestServer
        create("gameTestServer") {
            type.set("gameTestServer")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
            gameDirectory.set(gameTestFolder)
        }
        // A game window that plays by itself for a minute and closes: client/check/ClientCheck.
        // CI starts it on a screen that exists only in memory: ./gradlew runClientCheck
        create("clientCheck") {
            client()
            systemProperty("epicfight_sorcery.clientCheck", "true")
            gameDirectory.set(layout.projectDirectory.dir("run/client-check"))
            programArguments.addAll("--width", "1280", "--height", "720")
        }
        create("data") {
            data()
            programArguments.addAll(
                "--mod", modId,
                "--all",
                "--output", file("src/generated/resources/").absolutePath,
                "--existing", file("src/main/resources/").absolutePath
            )
        }
        configureEach {
            systemProperty("forge.logging.markers", "REGISTRIES")
        }
    }
    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(gameTest)
        }
    }
}

sourceSets.main {
    resources.srcDir(layout.projectDirectory.dir("src/generated/resources"))
}

dependencies {
    // Epic Fight is the one mod this addon is compiled against. Players must have it installed.
    implementation("maven.modrinth:epic-fight:$epicfightVersion")

    // Dev-only mods. "runtimeOnly" loads them in runClient and runServer, but keeps them off
    // the compile classpath: the addon's code cannot import their classes, so the built jar
    // can never need a mod that players do not have. Each line is a Modrinth project id and
    // a file id.
    runtimeOnly("maven.modrinth:AANobbMI:Pb3OXVqC") // Sodium
    runtimeOnly("maven.modrinth:NNAgCjsB:5zRIon6w") // Entity Culling
    runtimeOnly("maven.modrinth:uXXizFIs:x7kQWVju") // FerriteCore
    runtimeOnly("maven.modrinth:gvQqBUqZ:DDUrRVCA") // Lithium
    runtimeOnly("maven.modrinth:5ZwdcRci:zxT50PTW") // ImmediatelyFast
    runtimeOnly("maven.modrinth:PezbUFun:JMg5fI2B") // Epic Fight: Skill Tree
    // A target dummy to test attacks on: it shows damage numbers and a damage-per-second
    // readout (asked for by the author on 2026-12-21). It needs the library mod Moonlight Lib.
    // The two versions were published a day apart, in November 2025.
    runtimeOnly("maven.modrinth:Adega8YN:l7knRSW7") // MmmMmmMmmMmm (Target Dummy) 1.21-2.0.11-neoforge
    runtimeOnly("maven.modrinth:twkfQtEc:Rcu2Fupg") // Moonlight Lib 1.21-2.26.1-neoforge
    // Damage numbers that float up from a mob when it is hit, for testing damage on any target
    // (asked for by the author on 2026-12-22). No library needed. Version published 2026-12-08.
    runtimeOnly("maven.modrinth:KjuuviMx:zwci7CZj") // Floating Damage Indicators 4.1.4+mc1.21.1 neoforge
}

// The game reads a config file again, in another thread, a moment after each time it was written. A
// test that writes a setting could then find the one from before. The test server does without that.
tasks.matching { it.name == "runGameTestServer" }.configureEach {
    val loaderSettings = gameTestFolder.file("config/fml.toml").asFile
    // The world is saved when the server stops, with every block and mob a red or stopped test left in it, and the next run would find them there.
    val worldOfTheRunBefore = gameTestFolder.dir("world").asFile
    doFirst {
        // A settings file keeps the numbers it was written with, and the tests are to see those of the code.
        delete(gameTestFolder.file("config/epicfight_sorcery-server.toml"))
        loaderSettings.parentFile.mkdirs()
        loaderSettings.writeText("disableConfigWatcher = true\n")
        worldOfTheRunBefore.deleteRecursively()
    }
}
// The game that plays by itself begins with the numbers of the code as well.
tasks.matching { it.name == "runClientCheck" }.configureEach {
    doFirst {
        delete(layout.projectDirectory.file("run/client-check/config/epicfight_sorcery-server.toml"))
        // Silent, so that it disturbs nobody at the computer. Before every start, because the game writes the file anew when it closes.
        // Only the main volume: the game still looks up every sound and warns of a missing one.
        val options = layout.projectDirectory.file("run/client-check/options.txt").asFile
        val others = if (options.exists()) options.readLines().filterNot { it.startsWith("soundCategory_master:") } else emptyList()
        options.parentFile.mkdirs()
        options.writeText((others + "soundCategory_master:0.0").joinToString("\n", postfix = "\n"))
    }
}

tasks.processResources {
    val replaceProperties = mapOf(
        "modId" to modId,
        "modVersion" to modVersion,
        "minecraft" to mcVersion,
        "neoforgeVersion" to neoforgeVersion
    )
    inputs.properties(replaceProperties)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(replaceProperties)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

// ---------------------------------------------------------------------------
// Unit tests (JUnit 5). "gradlew build" runs them; a failing test fails the build.
// ---------------------------------------------------------------------------
val junitVersion: String by project

repositories {
    // JUnit comes from Maven Central. The filter makes sure nothing else is looked up there,
    // so every other dependency keeps coming from the repositories it came from before.
    mavenCentral {
        content {
            includeGroupByRegex("org\\.junit.*")
            includeGroup("org.opentest4j")
            includeGroup("org.apiguardian")
        }
    }
}

neoForge {
    // Puts Minecraft and NeoForge on the classpath of src/test/java too. By default only
    // src/main/java sees them, and the tests use codecs, ResourceLocation and ModConfigSpec.
    // The tests do not start the game.
    addModdingDependenciesTo(sourceSets.test.get())
    // The GameTests are game code, and need the same.
    addModdingDependenciesTo(gameTest)
}

// "gradlew build" does not run the GameTests, but it says when one no longer compiles.
tasks.check {
    dependsOn(gameTest.classesTaskName)
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
