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
        match(loader, "fabric" /*, "neoforge"*/)
    }
}

publishMods {
    val token = object {
        val github = env.fetchOrNull("GITHUB_TOKEN")
    }
    dryRun = token.github == null || sc.properties.getAs<Boolean>("publish.dry_run")

    type = ReleaseType.STABLE
    version = sc.properties["mod.version"]
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]}"
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText

    github {
        accessToken = token.github
        repository = "liqwtf/locator-border"
        commitish = "master"
        tagName = "v${sc.properties["mod.version"]}"
        allowEmptyFiles = true
    }
}

stonecutter tasks {
    val ordering = versionComparator
        .thenComparingInt { if (it.metadata.project.endsWith("fabric")) 1 else 0 }

    order("publishModrinth", ordering)
    order("publishCurseforge", ordering)
}