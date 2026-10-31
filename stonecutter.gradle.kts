plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.1"

// Builds the mod jar for every supported Minecraft version: ./gradlew chiseledBuild
tasks.register("chiseledBuild") {
    group = "project"
    dependsOn(stonecutter.tasks.named("build").map { it.values })
}

// Builds the mod jar for Minecraft 26.3 only: ./gradlew buildMod
tasks.register("buildMod") {
    group = "project"
    dependsOn(":26.3:build")
}

// Launches an offline Minecraft 26.3 dev client with the mod loaded: ./gradlew runTestClient
tasks.register("runTestClient") {
    group = "project"
    dependsOn(":26.3:runClient")
}

// Collects every version's jar into build/libs at the project root
tasks.register<Copy>("collectJars") {
    group = "project"
    dependsOn("chiseledBuild")
    from(stonecutter.tasks.named("jar").map { tasks -> tasks.values.map { it.map { jar -> (jar as AbstractArchiveTask).archiveFile } } })
    into(layout.buildDirectory.dir("libs"))
}
