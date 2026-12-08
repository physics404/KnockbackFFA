plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.codemc.io/repository/maven-public/")
}

dependencies {
    compileOnly("org.github.paperspigot:paperspigot-api:1.8.8-R0.1-SNAPSHOT")
    compileOnly("me.filoghost.holographicdisplays:holographicdisplays-api:3.0.5")
    implementation("com.clickhouse:client-v2:0.11.3")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

tasks {
    runServer {
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("1.8.8")
        jvmArgs("-Xms512M", "-Xmx1G")
    }

    shadowJar {
        // Spigot 1.8 ships old Guava/commons: relocate to avoid clashes.
        // zstd-jni and lz4 (com.github.luben, net.jpountz) stay put: relocating breaks their JNI symbols.
        listOf("com.clickhouse", "com.google", "org.apache", "org.slf4j", "org.roaringbitmap", "org.objectweb")
            .forEach { relocate(it, "fr.physxlab.knockbackFFA.libs.$it") }
        mergeServiceFiles()
    }

    build {
        dependsOn(shadowJar)
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
