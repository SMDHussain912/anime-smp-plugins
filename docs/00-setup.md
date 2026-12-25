# Setup

## Tools

- JDK 21
- IntelliJ IDEA Community, or VS Code with the Java extension pack
- Gradle (use the wrapper)
- A local Paper 1.21.1 server with 2 GB RAM

## Project layout

```
anime-smp-plugins/
  settings.gradle.kts
  build.gradle.kts
  core/
  season-demonslayer/
  storebridge/
  resourcepack/
```

`settings.gradle.kts`

```kotlin
rootProject.name = "anime-smp-plugins"
include("core", "season-demonslayer", "storebridge")
```

`build.gradle.kts` (root)

```kotlin
subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    dependencies {
        "compileOnly"("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }
}
```

Add-ons depend on the core with `compileOnly(project(":core"))`. Do not bundle core classes inside an add-on jar, or the two plugins will not see the same services.

## Daily loop

1. `./gradlew build`
2. Copy the jars from `*/build/libs/` to the test server's `plugins/` folder.
3. Restart the server (avoid `/reload`).
4. Test, read the console, commit.
