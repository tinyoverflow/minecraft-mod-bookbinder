plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
    `maven-publish`
}

// The example mod is a template for developers and also drives the game tests. It is not part of the jar.
val example: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets["main"].output + sourceSets["main"].compileClasspath
    runtimeClasspath += sourceSets["main"].output + sourceSets["main"].runtimeClasspath
}

loom {
    mods {
        create("bookbinder") { sourceSet(sourceSets["main"]) }
        create("bookbinder-example") { sourceSet(example) }
    }
    // The game with the example books.
    runs {
        create("example") {
            client()
            source(example)
        }
    }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "bookbinder-gametest"
        enableGameTests = false
        enableClientGameTests = true
    }
}

sourceSets["gametest"].apply {
    compileClasspath += example.output
    runtimeClasspath += example.output
}

fun prop(name: String) = providers.gradleProperty(name).get()

/** Output of a Git command, empty if it fails, for example without a repository. */
fun git(vararg arguments: String): String {
    val run = providers.exec {
        commandLine("git", *arguments)
        isIgnoreExitValue = true
    }
    return if (run.result.get().exitValue == 0) run.standardOutput.asText.get().trim() else ""
}

/** The tag GitHub is building for, otherwise null. */
val releaseTag = providers.environmentVariable("GITHUB_REF_NAME").orNull
    ?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" }

// The version comes from the Git tag: v0.2.0 gives 0.2.0, three commits later 0.2.0+3.g1a2b3c4.
version = (releaseTag ?: git("describe", "--tags", "--match", "v[0-9]*")).removePrefix("v")
    .replace(Regex("""-(\d+)-(g[0-9a-f]+)$"""), "+$1.$2").ifEmpty { "0.0.0" }
if (releaseTag != null) {
    require(Regex("""\d+\.\d+\.\d+(-rc[.\d]*)?""", RegexOption.IGNORE_CASE).matches(version.toString())) {
        "Tag $releaseTag must look like v1.2.3 or v1.2.3-RC"
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${prop("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    // Only the parts of Fabric API that are needed, embedded, so mods need nothing else.
    for (module in listOf("fabric-api-base", "fabric-resource-loader-v1")) {
        val dependency = fabricApi.module(module, prop("fabric_api_version"))
        implementation(dependency)
        include(dependency)
    }

    // For the keys that open the books.
    "exampleImplementation"("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api_version")}")
    "gametestImplementation"("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api_version")}")
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    // The example shows how a mod checks its pages.
    testImplementation(example.output)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand("version" to version) }
}

tasks.jar { from("COPYING", "COPYING.LESSER") }

tasks.test { useJUnitPlatform() }

publishing {
    publications {
        create<MavenPublication>("library") { from(components["java"]) }
    }
}
