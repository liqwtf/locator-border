import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService
import me.modmuss50.mpp.ReleaseType

plugins {
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.default)
    alias(ft.plugins.neoforge)
}

version = "${sc.properties["mod.version"]}+${sc.current.version}-neoforge"
base.archivesName = sc.properties["mod.id"]

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

val compatibleVersions: List<String> = sc.properties.rawOrNull("publish_versions")
    ?.asList().orEmpty().map { it.toString() }

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }

    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")

    maven("https://maven.shedaniel.me") { name = "shedaniel" }
}

dependencies {
    implementation("me.shedaniel.cloth:cloth-config-neoforge:${property("cloth_config_version")}")
}

neoForge {
    version = sc.properties["loader_version"]

    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            gameDirectory = rootProject.file("run")
            client()
        }
    }
}

fletchingTable {
    mixins.configure(sourceSets.main) {
        mixin("locator-border.mixins.json")
    }

    lang.configure(sourceSets.main) {
        filters.setIncludes(listOf("assets/locator-border/lang/*"))
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val properties = buildMap {
            put("version", project.version.toString())
            register("name", "mod.name" )
            register("id", "mod.id")
            register("description", "mod.description")
            register("issues", "mod.issues_url")
            register("minecraft", "minecraft_version")
            register("cloth_config", "cloth_config_version")
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(properties) }

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }

        exclude("fabric.mod.json", "*.ct", "META-INF/mods.toml", "pack.mcmeta")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // NeoForge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

publishMods {
    val publish = object {
        val modrinth: Boolean = sc.properties.getAs("publish.modrinth")
        val curseforge: Boolean = sc.properties.getAs("publish.curseforge")
    }

    val token = object {
        val modrinth = env.fetchOrNull("MODRINTH_TOKEN")
        val curseforge = env.fetchOrNull("CURSEFORGE_TOKEN")
    }

    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
            || (publish.modrinth && token.modrinth == null)
            || (publish.curseforge && token.curseforge == null)

    type = ReleaseType.of(sc.properties["publish.status"])
    file = tasks.jar.flatMap { it.archiveFile }
    additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]} for NeoForge ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText
    modLoaders.add("neoforge")

    if (publish.modrinth) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = token.modrinth
        minecraftVersions.addAll(compatibleVersions)
        requires("cloth-config")
    }

    if (publish.curseforge) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = token.curseforge
        minecraftVersions.addAll(compatibleVersions)
        javaVersions.add(requiredJava)
        client = true
        requires("cloth-config")
    }
}