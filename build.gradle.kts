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
    // Epic Fight is a hard, required dependency for this addon.
    implementation("maven.modrinth:epic-fight:$epicfightVersion")
    implementation("maven.modrinth:AANobbMI:Pb3OXVqC")//Sodium
    implementation("maven.modrinth:NNAgCjsB:5zRIon6w") //Entity Culling
    implementation("maven.modrinth:uXXizFIs:x7kQWVju")//FerriteCore
    implementation("maven.modrinth:gvQqBUqZ:DDUrRVCA")//Lithium
    implementation("maven.modrinth:5ZwdcRci:zxT50PTW")//Immediately Fast
    implementation("maven.modrinth:PezbUFun:JMg5fI2B")//EF:Skill Tree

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
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
