plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
}

val minecraftVersion = project.property("deps.minecraft_version") as String

// 26.4 replaced the GUI's RenderPipelines.GUI_TEXTURED with GuiPipeline.TEXTURED; the source keeps
// the older spelling and Stonecutter swaps it in the 26.4 build.
val is264 = stonecutter.eval(stonecutter.current.version, ">=26.4")
stonecutter.replacements.string(is264) {
    replace("import net.minecraft.client.renderer.RenderPipelines;", "import net.minecraft.client.gui.GuiPipeline;")
}
stonecutter.replacements.string(is264) {
    replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
}

version = "${project.property("mod_version")}+$minecraftVersion"
group = project.property("mod_group_id") as String

base {
    archivesName.set(project.property("mod_id") as String)
}

repositories {
    maven("https://api.modrinth.com/maven") {
        name = "Modrinth"
        content { includeGroup("maven.modrinth") }
    }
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

    // Mods this one integrates with, so runClient can test those integrations. Only on the dev
    // runtime classpath: not compiled against, not bundled and not written into published metadata.
    // Serene Seasons, for the optional Seasons module: compiled against its 26.1.2 build (the API every
    // build shares), never bundled. The module only loads when the mod is installed.
    compileOnly("maven.modrinth:serene-seasons:${project.property("compile.serene_seasons")}")

    if (minecraftVersion == "26.3") {
        localRuntime("maven.modrinth:serene-seasons:${project.property("test.serene_seasons")}")
        localRuntime("maven.modrinth:glitchcore:${project.property("test.glitchcore")}")
        localRuntime("maven.modrinth:modmenu:${project.property("test.modmenu")}")
        localRuntime("maven.modrinth:sodium:${project.property("test.sodium")}")
        localRuntime("maven.modrinth:sodium-extra:${project.property("test.sodium_extra")}")
    }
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
