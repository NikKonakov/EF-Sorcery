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
        // A dedicated server with no window that runs the GameTests of the "gametest" package and
        // then stops by itself. Its exit code is the number of failed tests, so CI can use it
        // to check that the mod loads on a server: ./gradlew runGameTestServer
        create("gameTestServer") {
            type.set("gameTestServer")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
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
