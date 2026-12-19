import me.modmuss50.mpp.ReleaseType

plugins {
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.default)
    alias(ft.plugins.fabric)
}

version = "${property("mod.version")}+${sc.current.version}-fabric"
base.archivesName = sc.properties["mod.id"]

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }

    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")

    maven("https://maven.shedaniel.me") { name = "shedaniel" }
    maven("https://maven.terraformersmc.com/releases") { name = "Terraformers" }
}

dependencies {
    fun fapi(vararg modules: String) {
        for (it in modules) modImplementation(fabricApi.module(it, sc.properties["fabric_api_version"]))
    }

    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    fapi("fabric-lifecycle-events-v1", "fabric-resource-loader-v0", "fabric-content-registries-v0")

    modImplementation("me.shedaniel.cloth:cloth-config-fabric:${property("cloth_config_version")}")
    modImplementation("com.terraformersmc:modmenu:${property("mod_menu_version")}")
}

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    sc.current.parsed >= "1.17" -> JavaVersion.VERSION_16
    else -> JavaVersion.VERSION_1_8
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("publish_versions")
    ?.asList().orEmpty().map { it.toString() }

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json")

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1")
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run")
        jvmArguments.add("-Dmixin.debug.export=true")
    }
}

fletchingTable {
    mixins.configure(sourceSets.main) {
        mixin("locator-border.mixins.json") {
            env("CLIENT")
        }
    }

    fabric.configure(sourceSets.main) {
        entrypoint("modmenu", "com.terraformersmc.modmenu.api.ModMenuApi")
    }

    lang.configure(sourceSets.main) {}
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
    withType<ProcessResources>().configureEach {
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
    }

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
            register("sources", "mod.sources_url")
            register("issues", "mod.issues_url")
            register("loader", "loader_version")
            register("minecraft", "minecraft_version")
            register("cloth_config", "cloth_config_version")
        }

        filesMatching("fabric.mod.json") { expand(properties) }

        exclude("META-INF/neoforge.mods.toml")
    }

    register<Copy>("buildAndCollect") {
        group = "build"

        from(loomx.modJar.map { it.archiveFile }, loomx.modSourcesJar.map { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${project.property("mod.version")}"))
        dependsOn("build")
    }
}

publishMods {
    val publish = object {
        val modrinth: Boolean = sc.properties.getAs("publish.modrinth")
        val curseforge: Boolean = sc.properties.getAs("publish.curseforge")
        val github: Boolean = sc.properties.getAs("publish.github")
    }

    val token = object {
        val modrinth = env.fetchOrNull("MODRINTH_TOKEN")
        val curseforge = env.fetchOrNull("CURSEFORGE_TOKEN")
        val github = env.fetchOrNull("GITHUB_TOKEN")
    }

    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
            || (publish.modrinth && token.modrinth == null)
            || (publish.curseforge && token.curseforge == null)
            || (publish.github && token.github == null)

    type = ReleaseType.of(sc.properties["publish.status"])
    file = loomx.modJar.flatMap { it.archiveFile }
    additionalFiles.from(loomx.modSourcesJar.flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]} for Fabric ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText
    modLoaders.add("fabric")

    if (publish.modrinth) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = token.modrinth
        minecraftVersions.addAll(compatibleVersions)
        requires("fabric-api", "cloth-config")
        optional("modmenu")
    }

    if (publish.curseforge) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = token.curseforge
        minecraftVersions.addAll(compatibleVersions)
        javaVersions.add(requiredJava)
        client = true
        requires("fabric-api", "cloth-config")
        optional("modmenu")
    }

    if (publish.github) github {
        accessToken = token.github
        parent(rootProject.tasks.named("publishGithub"))
    }
}