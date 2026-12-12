import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom")
    kotlin("jvm")
}

val modVersion = providers.gradleProperty("mod_version").get()

version = modVersion
group = providers.gradleProperty("mod_group").get()

base {
    archivesName = providers.gradleProperty("archives_base_name").get()
}

repositories {
    mavenCentral()
    maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1") { name = "DevAuth" }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

val devMods = listOf(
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

val siblingMods = listOf("Dungeoneer-2", "Dungeoneer-Plus").mapNotNull { folder ->
    rootDir.resolve("../$folder/build/libs").listFiles { jar -> jar.extension == "jar" && !jar.name.endsWith("-sources.jar") }?.maxByOrNull { it.lastModified() }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    implementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    localRuntime("me.djtheredstoner:DevAuth-fabric:${property("devauth_version")}")
    productionRuntimeMods("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    productionRuntimeMods("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    productionRuntimeMods("me.djtheredstoner:DevAuth-fabric:${property("devauth_version")}")
    localRuntime("maven.modrinth:essential:${property("essential_version")}")
    localRuntime(files("dev"))
    localRuntime(files(siblingMods))
    productionRuntimeMods("maven.modrinth:essential:${property("essential_version")}")
    devMods.forEach {
        localRuntime(it)
        productionRuntimeMods(it)
    }
}

loom {
    runs {
        named("client") {
            property("devauth.enabled", "true")
            vmArg("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5005")
            property("fabric.remapClasspathFile", file("dev/remap-classpath.txt").absolutePath)
        }
    }
}

tasks.register<net.fabricmc.loom.task.prod.ClientProductionRunTask>("runEssential") {
    runDir = layout.projectDirectory.dir("run")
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
    val props = mapOf("version" to modVersion)
    inputs.properties(props)
    filesMatching("fabric.mod.json") {
        expand(props)
    }
}
