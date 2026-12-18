plugins { java }

version = "26.3.2"
base.archivesName = "meteor-compat"

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

// Use the same pinned, unobfuscated Minecraft and LiquidBounce binaries as build.sh.
// Neither a Maven snapshot nor a second copy of the Discord transport is bundled.
val libraries = fileTree("../refs/deps") { include("*.jar") }
val api = files("libs/meteor-classes")
val orbit = file("libs/orbit-0.2.4.jar")
val starScript = file("libs/starscript-0.2.5.jar")
val hotwireApi = file("../refs/hotwire/hotwire-core.jar")
val accessTools = sourceSets.create("accessTools") {
    java.srcDir("tools")
    java.include("CompileAccess.java")
    compileClasspath = libraries
}
val compileAccess = layout.buildDirectory.dir("generated/compile-access")
val prepareAccess = tasks.register<JavaExec>("prepareAccess") {
    val rules = file("src/main/resources/meteor-compat.classtweaker")
    inputs.file(rules)
    outputs.dir(compileAccess)
    classpath = accessTools.output + libraries
    mainClass.set("CompileAccess")
    args(rules, compileAccess.get().asFile)
}
tasks.compileJava {
    dependsOn(prepareAccess)
    classpath = files(compileAccess) + classpath
}
val utilities = sourceSets.create("utilities") {
    java.srcDirs("tools", "tests")
    java.include("LegacyApi.java", "Check.java", "LinkCheck.java", "Notifications.java", "Widgets.java")
    compileClasspath = sourceSets.main.get().output + sourceSets.main.get().compileClasspath
}

dependencies {
    compileOnly(libraries)
    compileOnly(api)
    compileOnly(files(hotwireApi))
    compileOnly(files("../refs/baritone-api-fabric-1.20.0.jar"))
    compileOnly(files(orbit, starScript))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
    options.compilerArgs.add("-proc:none")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") { expand("version" to project.version) }
}

val legacyClass = "meteordevelopment/meteorclient/utils/world/BlockUtils.class"
val legacy = layout.buildDirectory.dir("generated/legacy")
val compiled = tasks.compileJava.flatMap { it.destinationDirectory }
val patchLegacy = tasks.register<JavaExec>("patchLegacy") {
    inputs.file(compiled.map { it.file(legacyClass) })
    outputs.file(legacy.map { it.file(legacyClass) })
    classpath = utilities.output + libraries
    mainClass.set("LegacyApi")
    args(compiled.get().asFile, legacy.get().asFile)
}

tasks.jar {
    dependsOn(patchLegacy)
    val patched = legacy.get().file(legacyClass).asFile
    exclude("meteordevelopment/meteorcompat/Smoke.class")
    eachFile {
        if (path == legacyClass && file != patched) exclude()
    }
    from(legacy)
    from("LICENSE")
    from(zipTree(orbit)) { include("meteordevelopment/**") }
    from(api)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

val jarFile = tasks.jar.flatMap { it.archiveFile }
val checks = mapOf(
    "smoke" to "meteordevelopment.meteorcompat.Smoke",
    "checkApi" to "Check",
    "checkLinks" to "LinkCheck",
    "checkNotifications" to "meteordevelopment.meteorcompat.Notifications",
    "checkWidgets" to "Widgets"
)
checks.forEach { (taskName, entry) ->
    val verify = tasks.register<JavaExec>(taskName) {
        dependsOn(tasks.jar)
        classpath = files(jarFile) + utilities.output + libraries + files(starScript)
        mainClass.set(entry)
        enableAssertions = true
        if (taskName == "smoke") {
            classpath += sourceSets.main.get().output + files("../refs/baritone-api-fabric-1.20.0.jar", hotwireApi)
            systemProperty("mcl.strictSmoke", "true")
        }
        if (taskName == "checkLinks") {
            classpath += files("../refs/baritone-api-fabric-1.20.0.jar")
            systemProperty("mcl.checkClient", "true")
        }
        if (taskName in setOf("smoke", "checkApi", "checkLinks")) args(jarFile.get().asFile)
    }
    tasks.check { dependsOn(verify) }
}
