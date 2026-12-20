import me.modmuss50.mpp.ReleaseType

plugins {
    id("net.neoforged.moddev") version "2.0.150" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    alias(ft.plugins.default) apply false
    alias(ft.plugins.fabric) apply false
    alias(ft.plugins.neoforge) apply false
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

stonecutter active "26.4-fabric"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    properties {
        tags(version, loader)
    }

    constants {
        match(loader, "fabric", "neoforge")
    }

    swaps["id"] = " \"${properties["mod.id"]}\";"
}

stonecutter tasks {
    val ordering = versionComparator
        .thenComparingInt { if (it.metadata.project.endsWith("fabric")) 1 else 0 }

    order("publishModrinth", ordering)
    order("publishCurseforge", ordering)
}

publishMods {
    val token = env.fetchOrNull("GITHUB_TOKEN")

    dryRun = token == null || sc.properties.getAs<Boolean>("publish.dry_run")
    type = ReleaseType.STABLE
    version = sc.properties["mod.version"]
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]}"
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText

    github {
        repository = sc.properties["publish.github_repo"]
        commitish = "master"
        tagName = "v${sc.properties["mod.version"]}"
        allowEmptyFiles = true
        accessToken = token
    }
}