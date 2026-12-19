import java.nio.file.Files

plugins {
    id("java-library")
    id("maven-publish")
    id("com.gradleup.shadow") version "9.6.1"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://repo.lucko.me/")
    maven("https://jitpack.io")
    maven("https://maven.maxhenkel.de/repository/public")
    maven("https://repo.codemc.org/repository/maven-public/")
    maven("https://repo.opencollab.dev/main/")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.+")

    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("net.luckperms:api:5.4")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") {
        exclude(group = "org.bukkit", module = "bukkit")
    }
    compileOnly("net.dmulloy2:ProtocolLib:5.4.0")
    compileOnly("de.maxhenkel.voicechat:voicechat-api:2.6.24")
    compileOnly("org.geysermc.floodgate:api:2.2.3-SNAPSHOT")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.21")

    implementation("com.zaxxer:HikariCP:5.1.0") {
        exclude(group = "org.slf4j", module = "slf4j-api")
    }
    implementation("org.xerial:sqlite-jdbc:3.47.1.0")
    implementation("org.mariadb.jdbc:mariadb-java-client:3.5.1") {
        exclude(group = "com.github.waffle", module = "waffle-jna")
    }

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.papermc.paper:paper-api:26.2.build.+")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.withType<JavaCompile> {
    options.compilerArgs.add("-XDstringConcat=inline")

    val outDir = destinationDirectory
    doFirst {
        val dir = outDir.orNull?.asFile
        if (dir != null && dir.exists()) {
            dir.walkBottomUp().forEach { file ->
                try { Files.setAttribute(file.toPath(), "dos:readonly", false) } catch (_: Exception) {}
            }
        }
    }
    doLast {
        val dir = outDir.orNull?.asFile
        if (dir != null && dir.exists()) {
            dir.walkBottomUp().forEach { file ->
                try { Files.setAttribute(file.toPath(), "dos:readonly", false) } catch (_: Exception) {}
            }
        }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            artifact(tasks.named("shadowJar"))
            groupId = project.group.toString()
            artifactId = "Ztone"
            version = project.version.toString()
        }
    }
}

tasks {
    clean {
        val targetDir = layout.buildDirectory
        doFirst {
            val dir = targetDir.get().asFile
            if (dir.exists()) {
                dir.walkBottomUp().forEach { file ->
                    try { Files.setAttribute(file.toPath(), "dos:readonly", false) } catch (_: Exception) {}
                }
            }
        }
    }

    runServer {
        minecraftVersion("26.2")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version, "description" to project.description)
        inputs.property("pluginVersion", version.toString())
        inputs.property("pluginDescription", project.description ?: "")
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier.set("")
        relocate("com.zaxxer.hikari", "de.Z7534.ztone.libs.hikari")
    }

    test {
        useJUnitPlatform()
    }

    build {
        dependsOn(shadowJar)
    }
}
