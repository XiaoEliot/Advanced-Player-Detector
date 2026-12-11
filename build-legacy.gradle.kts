import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.api.tasks.compile.JavaCompile
import java.util.Properties

plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19-SNAPSHOT"
    id("maven-publish")
}

val mcVersion = stonecutter.current.version
val props = Properties().apply {
    val file = rootProject.file("versions/$mcVersion/gradle.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

version = "${props.getProperty("mod_version")}+$mcVersion"
group = props.getProperty("maven_group")
base {
    archivesName = props.getProperty("archives_base_name")
}

repositories {
    mavenCentral()
    maven("https://maven.terraformersmc.com/releases/")
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${props.getProperty("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${props.getProperty("fabric_version")}")
    modCompileOnly("com.terraformersmc:modmenu:${props.getProperty("modmenu_version")}")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(props.getProperty("java_version").toInt())
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = props.getProperty("java_version").toInt()
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("minecraft_version", mcVersion)
    inputs.property("loader_version", props.getProperty("loader_version"))
    filesMatching("fabric.mod.json") {
        expand(
            "version" to project.version,
            "minecraft_version" to mcVersion,
            "loader_version" to props.getProperty("loader_version"),
            "java_version" to props.getProperty("java_version")
        )
    }
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_${props.getProperty("archives_base_name")}" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
