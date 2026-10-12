plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
}

val minecraftVersion = project.property("deps.minecraft_version") as String

version = "${project.property("mod_version")}+$minecraftVersion"
group = project.property("mod_group_id") as String

base {
    archivesName.set(project.property("mod_id") as String)
}

loom {
    runConfigs.all {
        ideConfigGenerated(true)
        runDir = "../../run"
    }
}

dependencies {
    // 26.1+ ships unobfuscated, so there are no mappings and mod dependencies use plain configurations.
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")

    // Needed at runtime so the mod's assets (layouts, textures, sounds, lang) are loaded as a resource pack
    implementation("net.fabricmc.fabric-api:fabric-api:${project.property("deps.fabric_api")}")
}

tasks.processResources {
    val replaceProperties = mapOf(
        "mod_id" to project.property("mod_id"),
        "mod_name" to project.property("mod_name"),
        "mod_license" to project.property("mod_license"),
        "mod_version" to project.version,
        "loader_version" to project.property("loader_version"),
        "minecraft_version_req" to project.property("deps.mc_range"),
    )
    inputs.properties(replaceProperties)

    filesMatching("fabric.mod.json") {
        expand(replaceProperties)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

java {
    withSourcesJar()

    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    from(rootProject.file("LICENSE.md")) {
        rename { "LICENSE_${project.property("mod_id")}.md" }
    }
}
