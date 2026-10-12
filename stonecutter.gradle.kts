plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.1"

// Builds the mod jar for every supported Minecraft version: ./gradlew chiseledBuild
tasks.register("chiseledBuild") {
    group = "project"
    dependsOn(stonecutter.tasks.named("build").map { it.values })
}

// Collects every version's jar into build/libs at the project root
tasks.register<Copy>("collectJars") {
    group = "project"
    dependsOn("chiseledBuild")
    from(stonecutter.tasks.named("jar").map { tasks -> tasks.values.map { it.map { jar -> (jar as AbstractArchiveTask).archiveFile } } })
    into(layout.buildDirectory.dir("libs"))
}
