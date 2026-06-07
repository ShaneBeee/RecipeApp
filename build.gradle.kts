plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "com.github.shanebeee"
version = "1.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "com.github.shanebeee.recipeapp.Main"
    mainModule = "com.github.shanebeee.recipeapp"
}

javafx {
    version = "24"
    modules = listOf("javafx.controls", "javafx.fxml", "javafx.web")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.2")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.2")
    implementation("org.slf4j:slf4j-api:2.0.16")
    implementation("ch.qos.logback:logback-classic:1.5.12")
    testImplementation(platform("org.junit:junit-bom:5.11.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.github.shanebeee.recipeapp.Main"
    }
    // Remove the from(configurations.runtimeClasspath...) line!
}

tasks.register<Exec>("jpackageMac") {
    // 1. Depend on 'jar' to build your app module, and 'compileJava' to ensure classes are fresh
    dependsOn(tasks.jar)

    doFirst {
        val jpackageDir = layout.buildDirectory.dir("jpackage").get().asFile
        mkdir(jpackageDir)

        val jarFile = tasks.jar.get().archiveFile.get().asFile

        // 2. Grab the actual module path files (the individual JavaFX jars)
        // instead of relying purely on the fat JAR
        val runtimeFiles = configurations.runtimeClasspath.get().files
        val modulePathFiles = runtimeFiles + jarFile
        val modulePathString = modulePathFiles.joinToString(File.pathSeparator)

        commandLine(
            "jpackage",
            "--type", "dmg",
            "--input", jarFile.parent,
            "--main-jar", jarFile.name,
            "--main-class", "com.github.shanebeee.recipeapp.Main",
            "--name", "RecipeApp",
            "--app-version", project.version.toString(),
            "--dest", jpackageDir.absolutePath,
            "--icon", "src/main/resources/com/github/shanebeee/recipeapp/icon.icns",

            // 3. Feed the module path to jpackage so it finds JavaFX 24
            "--module-path", modulePathString,

            // 4. Explicitly tell jpackage to bake these modules into the Mac bundle
            "--add-modules", "com.github.shanebeee.recipeapp,javafx.controls,javafx.fxml,javafx.web"
        )
    }
}
