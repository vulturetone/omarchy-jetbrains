import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel

plugins {
    java
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog") version "2.5.0"
}

group = "io.github.vulturetone"
version = providers.gradleProperty("pluginVersion").get()

// Local overrides, to build and verify against installed IDEs instead of downloading them:
//   -PplatformPath=<ide install dir>            compile against this IDE
//   -PverifyIdePaths=<ide dir>,<ide dir>,...    verify against these IDEs
val platformPath = providers.gradleProperty("platformPath")
val verifyIdePaths = providers.gradleProperty("verifyIdePaths")

dependencies {
    intellijPlatform {
        if (platformPath.isPresent) local(platformPath.get())
        else intellijIdea(providers.gradleProperty("platformVersion"))
        pluginVerifier()
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

intellijPlatform {
    // No settings UI to index, and no forms or @NotNull to instrument.
    buildSearchableOptions = false
    instrumentCode = false

    pluginConfiguration {
        version = project.version.toString()
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = providers.gradleProperty("pluginUntilBuild")
        }
        // The CHANGELOG.md section for this version, shown as "What's New" on the Marketplace.
        val changelog = project.changelog
        changeNotes = providers.gradleProperty("pluginVersion").map { pluginVersion ->
            with(changelog) {
                renderItem(
                    (getOrNull(pluginVersion) ?: getUnreleased()).withHeader(false).withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        }
    }

    pluginVerification {
        // Loading the generated theme plugins has no public API, and finding a theme by id only has
        // an experimental one (see README). Those usages are reported but do not fail the build;
        // everything else, including deprecated API use, does.
        failureLevel = FailureLevel.entries.filterNot {
            it == FailureLevel.INTERNAL_API_USAGES || it == FailureLevel.EXPERIMENTAL_API_USAGES || it.name == "NONE"
        }
        ides {
            if (verifyIdePaths.isPresent) {
                verifyIdePaths.get().split(',').map(String::trim).filter(String::isNotEmpty).forEach { local(it) }
            } else {
                providers.gradleProperty("verifyIdes").get().split(',').map(String::trim).forEach {
                    val (type, ideVersion) = it.split(':')
                    create(IntelliJPlatformType.fromCode(type), ideVersion)
                }
            }
        }
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
}

changelog {
    groups.empty()
    repositoryUrl = "https://github.com/vulturetone/omarchy-jetbrains"
}

// Installs the built plugin into an IDE's plugins directory, e.g.
//   ./gradlew installPlugin -PpluginsDir=~/.local/share/JetBrains/Rider2026.3
tasks.register<Sync>("installPlugin") {
    description = "Unpacks the plugin into the IDE plugins directory given by -PpluginsDir."
    val home = System.getProperty("user.home")
    from(zipTree(tasks.named<Zip>("buildPlugin").flatMap { it.archiveFile }))
    into(providers.gradleProperty("pluginsDir").map { File(it.replaceFirst(Regex("^~"), home)) })
    // Replace this plugin's own directory, and leave every other plugin in there alone.
    preserve {
        include("**")
        exclude("omarchy-jetbrains/**")
    }
}
