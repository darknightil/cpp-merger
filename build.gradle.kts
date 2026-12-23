plugins {
    java
    id("org.jetbrains.changelog")
    id("org.jetbrains.intellij.platform")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    intellijPlatform {
        local("C:/Program Files/JetBrains/CLion 2026.3.2")
        bundledPlugin("com.intellij.clion")
    }
}

intellijPlatform {
    buildSearchableOptions = false
    instrumentCode = false
}