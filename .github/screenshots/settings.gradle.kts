// Standalone harness: boots a real Fabric client with a CI-built Dream Displays jar and takes
// screenshots of the mod's screens. Run by .github/workflows/screenshots.yml, not by the main build.
pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
}
rootProject.name = "dreamdisplays-screenshots"
