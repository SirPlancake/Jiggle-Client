import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
}

val modVersion = property("mod_version").toString()
val minecraftVersion = property("minecraft_version").toString()
val fabricApiMinimum = property("fabric_api_minimum").toString()
val sharedSource = rootDir.resolve("src/main")
val hasDevMods = hasProperty("sodium_version")

version = "$modVersion+$minecraftVersion"
group = property("mod_group").toString()

base {
    archivesName = property("archives_base_name").toString()
}

repositories {
    mavenCentral()
    maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1") { name = "DevAuth" }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

val devMods = if (!hasDevMods) emptyList() else listOf(
    "maven.modrinth:sodium:${property("sodium_version")}",
    "maven.modrinth:sodium-extra:${property("sodium_extra_version")}",
    "maven.modrinth:reeses-sodium-options:${property("reeses_sodium_options_version")}",
    "maven.modrinth:modmenu:${property("modmenu_version")}",
    "maven.modrinth:placeholder-api:${property("placeholder_api_version")}",
    "maven.modrinth:gamma-utils:${property("gamma_utils_version")}",
    "maven.modrinth:cloth-config:${property("cloth_config_version")}",
    "maven.modrinth:freelook:${property("freelook_version")}",
    "maven.modrinth:nametagtweaks:${property("nametag_tweaks_version")}",
    "maven.modrinth:yacl:${property("yacl_version")}",
    "maven.modrinth:detexturify:${property("detexturify_version")}",
    "maven.modrinth:catharsis:${property("catharsis_version")}",
    "maven.modrinth:viafabricplus:${property("viafabricplus_version")}"
)

val siblingMods = if (!hasDevMods) emptyList() else listOf("Dungeoneer-2", "Dungeoneer-Plus").mapNotNull { folder ->
    rootDir.resolve("../$folder/build/libs").listFiles { jar -> jar.extension == "jar" && !jar.name.endsWith("-sources.jar") }?.maxByOrNull { it.lastModified() }
}

sourceSets.main {
    java.srcDir(sharedSource.resolve("java"))
    kotlin.srcDir(sharedSource.resolve("kotlin"))
    resources.srcDir(sharedSource.resolve("resources"))
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_target")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    implementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    localRuntime("me.djtheredstoner:DevAuth-fabric:${property("devauth_version")}")
    productionRuntimeMods("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    productionRuntimeMods("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    productionRuntimeMods("me.djtheredstoner:DevAuth-fabric:${property("devauth_version")}")
    localRuntime(files(siblingMods))
    if (hasDevMods) {
        localRuntime("maven.modrinth:essential:${property("essential_version")}")
        localRuntime(files(rootDir.resolve("dev")))
        productionRuntimeMods("maven.modrinth:essential:${property("essential_version")}")
    }
    devMods.forEach {
        localRuntime(it)
        productionRuntimeMods(it)
    }
}

loom {
    runs {
        named("client") {
            property("devauth.enabled", "true")
            runDir = if (hasDevMods) "../../run" else "../../run/$minecraftVersion"
            if (hasDevMods) property("fabric.remapClasspathFile", rootDir.resolve("dev/remap-classpath.txt").absolutePath)
        }
    }
}

tasks.register<net.fabricmc.loom.task.prod.ClientProductionRunTask>("runEssential") {
    runDir = rootProject.layout.projectDirectory.dir("run")
    jvmArgs.add("-Ddevauth.enabled=true")
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

tasks.processResources {
    val props = mapOf("version" to modVersion, "minecraft" to minecraftVersion, "fabric_api" to fabricApiMinimum)
    inputs.properties(props)
    filesMatching("fabric.mod.json") {
        expand(props)
    }
}

tasks.jar {
    destinationDirectory = rootDir.resolve("build/libs")
}
