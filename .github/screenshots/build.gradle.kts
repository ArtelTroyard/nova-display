plugins {
    id("net.fabricmc.fabric-loom") version "1.17.13"
}

// The Dream Displays jar under test, from a CI run (passed in by the workflow).
val ddJar: String = providers.gradleProperty("ddJar").get()

repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
}

dependencies {
    "minecraft"("com.mojang:minecraft:26.3")
    implementation("net.fabricmc:fabric-loader:0.19.5")
    implementation("net.fabricmc.fabric-api:fabric-api:0.160.5+26.3")
    implementation(files(ddJar))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "dd-screenshots"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}
