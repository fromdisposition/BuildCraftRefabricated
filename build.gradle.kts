import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.awt.image.BufferedImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile
import javax.imageio.ImageIO

plugins {
    id("dev.kikugie.loom-back-compat")
    id("dev.kikugie.stonecutter")
}

val jeiVer = sc.properties.rawOrNull("deps", "jei")?.toString()
val reiVer = sc.properties.rawOrNull("deps", "rei")?.toString()
sc.constants {
    put("has_jei", jeiVer != null)
    put("has_rei", reiVer != null)
}

// A node may target a Minecraft pre-release while its Stonecutter version already reads as the final release,
// so every "//?" gate can name the release. deps.mc is that pre-release; drop it once the release is out.
val mcVersion = sc.properties.rawOrNull("deps", "mc")?.toString() ?: sc.current.version
val javaRelease = if (sc.current.parsed >= "26.1") 25 else 21
val javaVer = if (javaRelease >= 25) JavaVersion.VERSION_25 else JavaVersion.VERSION_21

// Every node's ":26.3:generateFluidBucketAssets" edge hardcodes the generator node.
val isGeneratorNode = project.name == "26.3"

val buildDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yy.M.d"))
version = "$buildDate+mc$mcVersion"

base {
    archivesName.set("BCRefabricated")
}

repositories {
    maven("https://maven.blamejared.com")
    // Scoped so one flaky mirror cannot abort resolution of the rest.
    maven("https://maven.fabricmc.net") {
        content { includeGroup("teamreborn") }
    }
    maven("https://maven.shedaniel.me") {
        content {
            includeGroupByRegex("me\\.shedaniel.*")
        }
    }
    maven("https://maven.architectury.dev") {
        content { includeGroup("dev.architectury") }
    }
}

loom {
    runs.configureEach {
        // Unknown to Java 21, which refuses to start with it; 26.x on Java 25 needs it for sun.misc.Unsafe.
        if (sc.current.parsed >= "26.1") {
            jvmArguments.add("--sun-misc-unsafe-memory-access=allow")
        }
    }
}

val datagenDir = layout.buildDirectory.dir("generated/datagen")
val fluidAssetsDir = rootProject.layout.buildDirectory.dir("generated/fluid_assets")

fabricApi {
    configureDataGeneration {
        client = true
        addToResources = false
        outputDirectory = layout.buildDirectory.file("generated/datagen")
    }
}

// Local headless regression suite; wired only when the (untracked) src/gametest tree is present.
if (isGeneratorNode && rootProject.file("src/gametest/java").isDirectory) {
    fabricApi {
        configureTests {
            createSourceSet = true
            modId = "buildcraftrefabricated_gametest"
            eula = true
        }
    }
    sourceSets.named("gametest") {
        java.setSrcDirs(listOf(rootProject.file("src/gametest/java")))
        resources.setSrcDirs(listOf(rootProject.file("src/gametest/resources")))
    }
    afterEvaluate {
        tasks.matching { it.name == "runGameTest" || it.name == "runClientGameTest" }.configureEach {
            dependsOn("runDatagen", ":26.3:generateFluidBucketAssets")
        }
    }
}

loom.mods.create("buildcraftrefabricated") {
    sourceSet(sourceSets["main"])
    modFiles.from(datagenDir)
    modFiles.from(fluidAssetsDir)
}

afterEvaluate {
    tasks.named("runDatagen") {
        dependsOn(":26.3:generateFluidBucketAssets")
        inputs.files(sourceSets["main"].output.classesDirs).withPropertyName("datagenClasses")
        outputs.dir(datagenDir).withPropertyName("datagenOutput")
    }
    val datagenRoot = datagenDir.get().asFile
    tasks.named<Jar>("jar") {
        dependsOn("runDatagen", ":26.3:generateFluidBucketAssets")
        from(datagenDir, fluidAssetsDir)
        eachFile {
            val fromStatic = !file.path.replace('\\', '/').startsWith(datagenRoot.path.replace('\\', '/'))
            if (fromStatic && datagenRoot.resolve(path).isFile) {
                exclude()
            }
        }
    }
    tasks.matching { it.name == "runClient" || it.name == "runServer" }.configureEach {
        dependsOn("runDatagen", ":26.3:generateFluidBucketAssets")
    }
}

val versionJavaSrc = projectDir.resolve("src/main/java")
if (versionJavaSrc.exists()) {
    afterEvaluate {
        tasks.named<JavaCompile>("compileJava").configure {
            source(versionJavaSrc)
        }
    }
}

// The exact node dir wins over range dirs when both match.
fun bcVerCompare(a: String, b: String): Int {
    val pa = a.split('.'); val pb = b.split('.')
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val d = (pa.getOrNull(i)?.takeWhile { c -> c.isDigit() }?.toIntOrNull() ?: 0) -
            (pb.getOrNull(i)?.takeWhile { c -> c.isDigit() }?.toIntOrNull() ?: 0)
        if (d != 0) return d
    }
    return 0
}
// The active node compiles the raw tree in place; others compile their generated stonecutter tree.
val curVer = sc.current.version
val activeVer = Regex("stonecutter active \"([^\"]+)\"")
    .find(rootProject.file("stonecutter.gradle.kts").readText())?.groupValues?.get(1)
val rawVersionsRoot = rootProject.projectDir.resolve("src/main/versions")
val overrideDirNames = buildList {
    if (rawVersionsRoot.resolve("$curVer/java").exists()) add(curVer)
    (rawVersionsRoot.listFiles() ?: emptyArray())
        .filter { it.isDirectory && it.name.startsWith("_") }
        .filter { dir ->
            val ms = Regex("(ge|lt)_([0-9][0-9.]*)").findAll(dir.name).toList()
            ms.isNotEmpty() && ms.all { m ->
                val ver = m.groupValues[2]
                if (m.groupValues[1] == "ge") bcVerCompare(curVer, ver) >= 0 else bcVerCompare(curVer, ver) < 0
            }
        }
        .filter { it.resolve("java").exists() }
        .forEach { add(it.name) }
}
if (overrideDirNames.isNotEmpty()) {
    // Indexed from the raw tree: a non-active node's generated tree may not exist yet at configure time.
    val pathOwner = LinkedHashMap<String, String>()
    overrideDirNames.forEach { dn ->
        val rawRoot = rawVersionsRoot.resolve("$dn/java")
        rawRoot.walkTopDown().filter { it.isFile && it.extension == "java" }
            .forEach { pathOwner.putIfAbsent(it.relativeTo(rawRoot).invariantSeparatorsPath, dn) }
    }
    val srcRoots = overrideDirNames.associateWith {
        if (curVer == activeVer) rawVersionsRoot.resolve("$it/java")
        else projectDir.resolve("build/generated/stonecutter/main/java-%08x".format("src/main/versions/$it/java".hashCode()))
    }
    val prefixes = srcRoots.mapValues { it.value.path.replace('\\', '/') + "/" }
    sourceSets.named("main") {
        java { overrideDirNames.forEach { srcDir("src/main/versions/$it/java") } }
    }
    afterEvaluate {
        tasks.named<JavaCompile>("compileJava").configure {
            exclude { el ->
                if (el.isDirectory) return@exclude false
                val rel = el.relativePath.pathString.replace('\\', '/')
                val owner = pathOwner[rel] ?: return@exclude false
                val path = el.file.path.replace('\\', '/')
                val underDir = prefixes.entries.firstOrNull { path.startsWith(it.value) }?.key
                if (underDir == null) true else underDir != owner
            }
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    // Loom's classPathGroups only groups paths already on the runtime classpath, so the bare dirs go here too.
    // No builtBy: that would cycle runDatagen into its own output; runClient/runServer carry the edge instead.
    runtimeOnly(files(datagenDir, fluidAssetsDir))
    loomx.applyMojangMappings()
    implementation("net.fabricmc:fabric-loader:${sc.properties.raw("deps", "loader")}")
    // 26.x Loom attaches these itself; the 1.21.x loom-back-compat path does not. Loader ships them at runtime.
    if (sc.current.parsed < "26.1") {
        compileOnly("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7")
        compileOnly("io.github.llamalad7:mixinextras-fabric:0.5.5")
    }
    // 1.21.x artifacts are intermediary-mapped and need the mod* configurations for Loom to remap them.
    val fabricApi = "net.fabricmc.fabric-api:fabric-api:${sc.properties.raw("deps", "fabric_api")}"
    if (sc.current.parsed < "26.1") modImplementation(fabricApi) else implementation(fabricApi)

    implementation("org.jspecify:jspecify:1.0.1")
    implementation("javax.annotation:javax.annotation-api:1.3.2")
    implementation("com.google.code.findbugs:jsr305:3.0.2")

    if (jeiVer != null) {
        if (sc.current.parsed < "26.1") {
            modCompileOnly("mezz.jei:jei-$mcVersion-fabric-api:$jeiVer")
        } else {
            compileOnly("mezz.jei:jei-$mcVersion-fabric-api:$jeiVer")
        }
    }

    if (sc.current.parsed < "26.1") {
        modCompileOnly("teamreborn:energy:${sc.properties.raw("deps", "energy")}")
        modLocalRuntime("teamreborn:energy:${sc.properties.raw("deps", "energy")}")
    } else {
        compileOnly("teamreborn:energy:${sc.properties.raw("deps", "energy")}")
        runtimeOnly("teamreborn:energy:${sc.properties.raw("deps", "energy")}")
    }

    if (reiVer != null) {
        if (sc.current.parsed < "26.1") {
            modCompileOnly("me.shedaniel:RoughlyEnoughItems-fabric:$reiVer")
        } else {
            // REI's pom lists architectury/cloth at runtime scope; only the runtime variant pulls them in.
            compileOnly("me.shedaniel:RoughlyEnoughItems-fabric:$reiVer") {
                attributes {
                    attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.JAVA_RUNTIME))
                }
            }
        }
    }

    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")

    // Dev runs only: without these the transformer stack is missing from the runClient/runServer classpath.
    // sponge-mixin must match the fabric-loader release; 0.15.x lacks IAdviceProvider and crashes at boot.
    runtimeOnly("org.ow2.asm:asm:9.10.1")
    runtimeOnly("org.ow2.asm:asm-analysis:9.10.1")
    runtimeOnly("org.ow2.asm:asm-commons:9.10.1")
    runtimeOnly("org.ow2.asm:asm-tree:9.10.1")
    runtimeOnly("org.ow2.asm:asm-util:9.10.1")
    if (sc.current.parsed < "26.1") {
        runtimeOnly("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7")
        runtimeOnly("io.github.llamalad7:mixinextras-fabric:0.5.5")
    }
}

val notYetOnFabric = listOf<String>()

tasks.withType<JavaCompile>().configureEach {
    // The active node has no implicit edge to it, so its versions/ override roots go missing after a clean.
    dependsOn("stonecutterGenerate")
    options.release.set(javaRelease)
    options.compilerArgs.add("-Xlint:deprecation")
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "2000"))
    notYetOnFabric.forEach { exclude(it) }
    if (jeiVer == null) {
        exclude("**/integration/jei/**")
    }
    if (reiVer == null) {
        exclude("**/integration/rei/**")
    }
}

tasks.processResources {
    val mixinCompatLevel = if (javaRelease >= 25) "JAVA_25" else "JAVA_21"
    val props = mapOf(
        "mod_version" to version,
        "mc_dep_range" to sc.properties.raw("mod", "mc_dep_range").toString(),
        "loader_version" to sc.properties.raw("deps", "loader").toString(),
        "fabric_api_version" to sc.properties.raw("deps", "fabric_api").toString(),
        "energy_version" to sc.properties.raw("deps", "energy").toString(),
        "java_version" to javaRelease.toString(),
        "mixin_compat_level" to mixinCompatLevel,
    )
    // The filter blanks whole lines, so each entrypoint must stay on one line in fabric.mod.json.
    val dropEntrypoints = buildList {
        if (jeiVer == null) add("jei_mod_plugin")
        if (reiVer == null) addAll(listOf("rei_client", "rei_common"))
    }
    inputs.property("dropEntrypoints", dropEntrypoints.toString())
    inputs.properties(props)
    filesMatching("fabric.mod.json") {
        expand(props)
        if (dropEntrypoints.isNotEmpty()) {
            filter { line: String ->
                if (dropEntrypoints.any { line.contains("\"$it\":") }) "" else line
            }
        }
    }
    filesMatching("buildcraft.mixins.json") {
        expand(props)
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

java {
    withSourcesJar()
    sourceCompatibility = javaVer
    targetCompatibility = javaVer
    // Gradle itself may run on JDK 21; the toolchain has Foojay fetch the JDK a 26.x node needs.
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

tasks.withType<Jar>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    if (sc.current.parsed >= "26.1") {
        jvmArgs("--sun-misc-unsafe-memory-access=allow")
    }
}

// Keep the Delete type: untyped, delete() binds to Project.delete(), which wipes run/ at configure time.
tasks.named<Delete>("clean") {
    delete(layout.projectDirectory.dir("run"))
    delete(layout.projectDirectory.dir("run_server"))
}

// Mutates the shared src/main tree; output is committed.
if (isGeneratorNode) {

    fun findMinecraftClientJar(projectDir: java.io.File, mcVersion: String): java.io.File {
        val tree = projectDir.walkTopDown().maxDepth(6).filter {
            it.isFile && it.name.startsWith("minecraft-merged-") && it.name.endsWith(".jar")
                && !it.name.endsWith("-sources.jar") && !it.name.endsWith("-javadoc.jar")
                && it.parentFile.name == mcVersion
        }
        return tree.firstOrNull() ?: error("minecraft-merged jar for $mcVersion not found — run compile first")
    }

    fun loadVanillaWaterFlow(mcJar: java.io.File): BufferedImage =
        ZipFile(mcJar).use { zip ->
            val entry = zip.getEntry("assets/minecraft/textures/block/water_flow.png")
                ?: error("water_flow.png not found in $mcJar")
            zip.getInputStream(entry).use { stream -> ImageIO.read(stream) }
        }

    fun readAnimationFrameSize(mcmeta: java.io.File): Pair<Int, Int> {
        val text = mcmeta.readText()
        val width = Regex(""""width"\s*:\s*(\d+)""").find(text)?.groupValues?.get(1)?.toInt()
            ?: error("animation width missing in ${mcmeta.path}")
        val height = Regex(""""height"\s*:\s*(\d+)""").find(text)?.groupValues?.get(1)?.toInt()
            ?: error("animation height missing in ${mcmeta.path}")
        return width to height
    }

    // Side faces map sprite U horizontal and V vertical, so sampling here is transposed.
    fun bakeFlowFromBakedStillScroll(
        bakedStill: BufferedImage,
        flowTemplate: BufferedImage,
        stillFrameW: Int,
        stillFrameH: Int,
        flowFrameW: Int,
        flowFrameH: Int,
        gaseous: Boolean,
    ): BufferedImage {
        val out = BufferedImage(flowTemplate.width, flowTemplate.height, BufferedImage.TYPE_INT_ARGB)
        val stillFrames = bakedStill.height / stillFrameH
        val flowFrames = flowTemplate.height / flowFrameH
        check(stillFrames > 0) { "baked still has no animation frames" }
        for (frame in 0 until flowFrames) {
            val stillFrame = 0
            val frameY = frame * flowFrameH
            for (y in 0 until flowFrameH) {
                for (x in 0 until flowTemplate.width) {
                    val fy = frameY + y
                    val maskPx = flowTemplate.getRGB(x, fy)
                    val shapeAlpha = (maskPx ushr 24) and 0xFF
                    if (shapeAlpha == 0) {
                        out.setRGB(x, fy, 0)
                        continue
                    }
                    val stillX = Math.floorMod(y % stillFrameH - frame, stillFrameH)
                    val stillY = x % stillFrameW
                    val stillPx = bakedStill.getRGB(stillX, stillFrame * stillFrameH + stillY)
                    if ((stillPx ushr 24) and 0xFF == 0) {
                        out.setRGB(x, fy, 0)
                        continue
                    }
                    val outA = if (gaseous) (shapeAlpha * 0.42).toInt().coerceIn(24, 255) else 0xFF
                    out.setRGB(x, fy, (outA shl 24) or (stillPx and 0xFFFFFF))
                }
            }
        }
        return out
    }

    fun vanillaWaterToHeatFlow(water: BufferedImage): BufferedImage {
        val out = BufferedImage(water.width, water.height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until water.height) {
            for (x in 0 until water.width) {
                val argb = water.getRGB(x, y)
                val a = argb ushr 24 and 0xFF
                if (a == 0) {
                    out.setRGB(x, y, 0)
                } else {
                    val r = argb shr 16 and 0xFF
                    val g = argb shr 8 and 0xFF
                    val b = argb and 0xFF
                    val lum = (r * 77 + g * 150 + b * 29) ushr 8
                    // Water alpha (~180) is only a shape mask; BC liquids bake to fully opaque flow sprites.
                    out.setRGB(x, y, 0xFF000000.toInt() or (lum shl 16) or (lum shl 8) or lum)
                }
            }
        }
        return out
    }

    tasks.register("generateFluidBucketAssets") {
        group = "buildcraft"
        description = "Regenerate fluid block textures, bucket icons and underwater overlays."
        val heatStill = rootProject.file("gradle/fluid_assets/heat_still.png")
        val fluidMask = rootProject.file("src/main/resources/assets/buildcraftenergy/textures/item/mask/bucket_fluid.png")
        val texturesOut = fluidAssetsDir.get().asFile.resolve("assets/buildcraftenergy/textures")
        val fluidOutDir = texturesOut.resolve("item/bucket_fluid")
        val underwaterOutDir = texturesOut.resolve("block/fluids/underwater")
        val bakedOutDir = texturesOut.resolve("block/fluids/baked")
        inputs.file(heatStill)
        inputs.file(fluidMask)
        inputs.files((0..2).map { rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${it}_still.png") })
        inputs.files((0..2).map { rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${it}_still.png.mcmeta") })
        inputs.files((0..2).map { rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${it}_flow.png.mcmeta") })
        outputs.dir(bakedOutDir)
        outputs.dir(underwaterOutDir)
        outputs.dir(fluidOutDir)
        outputs.files((0..2).map { texturesOut.resolve("block/fluids/heat_${it}_flow.png") })
        doLast {
            require(heatStill.isFile) { "Missing ${heatStill.path} — extract from a built JAR or add the texture." }
            require(fluidMask.isFile) { "Missing ${fluidMask.path} (bucket fluid mask)." }
            fluidOutDir.mkdirs()
            bakedOutDir.mkdirs()
            underwaterOutDir.mkdirs()

            fun recolor(
                lumPixel: Int,
                light: Int,
                dark: Int,
                gaseous: Boolean = false,
                shapeAlpha: Int = (lumPixel ushr 24) and 0xFF,
            ): Int {
                if (shapeAlpha == 0) {
                    return 0
                }
                val wr = (lumPixel shr 16) and 0xFF
                val wg = (lumPixel shr 8) and 0xFF
                val wb = lumPixel and 0xFF
                val lr = (light shr 16) and 0xFF
                val lg = (light shr 8) and 0xFF
                val lb = light and 0xFF
                val dr = (dark shr 16) and 0xFF
                val dg = (dark shr 8) and 0xFF
                val db = dark and 0xFF
                val outR = (dr * (256 - wr) + lr * wr) / 256
                val outG = (dg * (256 - wg) + lg * wg) / 256
                val outB = (db * (256 - wb) + lb * wb) / 256
                val outA = if (gaseous) (shapeAlpha * 0.42).toInt().coerceIn(24, 255) else 0xFF
                return (outA shl 24) or (outR shl 16) or (outG shl 8) or outB
            }

            fun bakeImage(src: BufferedImage, light: Int, dark: Int, gaseous: Boolean): BufferedImage {
                val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
                for (y in 0 until src.height) {
                    for (x in 0 until src.width) {
                        out.setRGB(x, y, recolor(src.getRGB(x, y), light, dark, gaseous))
                    }
                }
                return out
            }

            val mcJar = findMinecraftClientJar(rootProject.file(".gradle/loom-cache/minecraftMaven/net/minecraft"), mcVersion)
            val heatFlowTemplate = vanillaWaterToHeatFlow(loadVanillaWaterFlow(mcJar))
            for (heat in 0..2) {
                ImageIO.write(
                    heatFlowTemplate,
                    "PNG",
                    texturesOut.resolve("block/fluids/heat_${heat}_flow.png")
                )
            }

            val baseImg = ImageIO.read(heatStill)
            val maskImg = ImageIO.read(fluidMask)
            val frame = baseImg.width
            check(baseImg.height >= frame) { "heat_still must be at least one ${frame}x${frame} frame" }
            check(maskImg.width == frame && maskImg.height == frame) { "bucket_fluid mask must be ${frame}x${frame}" }

            val fluidData = listOf(
                Triple("oil", 0x505050, 0x050505),
                Triple("oil_residue", 0x100F10, 0x421042),
                Triple("oil_heavy", 0xA07A9F, 0x423820),
                Triple("oil_dense", 0x876E77, 0x422424),
                Triple("oil_distilled", 0xE4AF78, 0xB47F00),
                Triple("fuel_dense", 0xFFAF3F, 0xE07F00),
                Triple("fuel_mixed_heavy", 0xF2A700, 0xC48700),
                Triple("fuel_light", 0xFFFF30, 0xE4CF00),
                Triple("fuel_mixed_light", 0xF6D700, 0xC4B700),
                Triple("fuel_gaseous", 0xFAF630, 0xE0D900),
            )
            val heats = listOf("", "_heat_1", "_heat_2")

            for ((base, light, dark) in fluidData) {
                val gaseous = base == "fuel_gaseous"
                for (heatSuffix in heats) {
                    val fluid = base + heatSuffix
                    val heat = when {
                        heatSuffix.isEmpty() -> 0
                        heatSuffix == "_heat_1" -> 1
                        else -> 2
                    }
                    val tintR = (((light shr 16) and 0xFF) + ((dark shr 16) and 0xFF)) / 2 + heat * 0x10
                    val tintG = (((light shr 8) and 0xFF) + ((dark shr 8) and 0xFF)) / 2 + heat * 0x10
                    val tintB = ((light and 0xFF) + (dark and 0xFF)) / 2 + heat * 0x10
                    val adjLight = (0xFF shl 24) or (minOf(tintR, 0xFF) shl 16) or (minOf(tintG, 0xFF) shl 8) or minOf(tintB, 0xFF)
                    val adjDark = dark

                    val heatStillTemplate = rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${heat}_still.png")
                    val heatFlowTemplate = texturesOut.resolve("block/fluids/heat_${heat}_flow.png")
                    require(heatStillTemplate.isFile) { "Missing ${heatStillTemplate.path}" }
                    require(heatFlowTemplate.isFile) { "Missing ${heatFlowTemplate.path}" }
                    val stillTemplate = ImageIO.read(heatStillTemplate)
                    val flowTemplate = ImageIO.read(heatFlowTemplate)
                    val bakedStill = bakeImage(stillTemplate, adjLight, adjDark, gaseous)
                    ImageIO.write(bakedStill, "PNG", bakedOutDir.resolve("$fluid.png"))
                    val stillMcmeta = rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${heat}_still.png.mcmeta")
                    val flowMcmeta = rootProject.file("src/main/resources/assets/buildcraftenergy/textures/block/fluids/heat_${heat}_flow.png.mcmeta")
                    require(stillMcmeta.isFile) { "Missing ${stillMcmeta.path}" }
                    require(flowMcmeta.isFile) { "Missing ${flowMcmeta.path}" }
                    val (stillFrameW, stillFrameH) = readAnimationFrameSize(stillMcmeta)
                    val (flowFrameW, flowFrameH) = readAnimationFrameSize(flowMcmeta)
                    ImageIO.write(
                        bakeFlowFromBakedStillScroll(
                            bakedStill,
                            flowTemplate,
                            stillFrameW,
                            stillFrameH,
                            flowFrameW,
                            flowFrameH,
                            gaseous,
                        ),
                        "PNG",
                        bakedOutDir.resolve("${fluid}_flow.png"),
                    )
                    stillMcmeta.copyTo(bakedOutDir.resolve("$fluid.png.mcmeta"), overwrite = true)
                    flowMcmeta.copyTo(bakedOutDir.resolve("${fluid}_flow.png.mcmeta"), overwrite = true)

                    val icon = BufferedImage(frame, frame, BufferedImage.TYPE_INT_ARGB)
                    for (y in 0 until frame) {
                        for (x in 0 until frame) {
                            val maskA = (maskImg.getRGB(x, y) ushr 24) and 0xFF
                            if (maskA < 128) {
                                icon.setRGB(x, y, 0)
                                continue
                            }
                            val fluidRgb = recolor(baseImg.getRGB(x, y), adjLight, adjDark)
                            icon.setRGB(x, y, fluidRgb)
                        }
                    }
                    ImageIO.write(icon, "PNG", fluidOutDir.resolve("$fluid.png"))

                    val underwater = BufferedImage(frame, frame, BufferedImage.TYPE_INT_ARGB)
                    for (y in 0 until frame) {
                        for (x in 0 until frame) {
                            val px = recolor(baseImg.getRGB(x, y), adjLight, adjDark)
                            val alpha = (px ushr 24) and 0xFF
                            if (alpha == 0) {
                                underwater.setRGB(x, y, 0)
                            } else {
                                val dimA = alpha / 5
                                underwater.setRGB(x, y, (dimA shl 24) or (px and 0xFFFFFF))
                            }
                        }
                    }
                    ImageIO.write(underwater, "PNG", underwaterOutDir.resolve("$fluid.png"))
                }
            }
            logger.lifecycle("Regenerated ${fluidData.size * heats.size} fluid block, bucket, and underwater assets")
        }
    }

    tasks.register("generateAssets") {
        group = "buildcraft"
        description = "Run all asset generators (fluid bucket baking + data generation). 26.3 only."
        dependsOn("generateFluidBucketAssets", "runDatagen")
    }
}

tasks.register("unpackApiExplore") {
    group = "buildcraft"
    description = "Unpack Minecraft sources, Fabric API, and Fabric Loom into .gradle/api-explore/"
    dependsOn("compileJava")
    doLast {
        val explore = layout.projectDirectory.dir(".gradle/api-explore")
        val minecraftDir = explore.dir("minecraft")
        val fabricApiDir = explore.dir("fabric-api")
        val fabricModulesDir = explore.dir("fabric-api-modules")
        val loomDir = explore.dir("fabric-loom")

        val mcSources = fileTree(layout.projectDirectory.dir(".gradle/loom-cache/minecraftMaven")).matching {
            include("**/*-sources.jar")
        }.files.maxByOrNull { it.lastModified() }
            ?: error("Minecraft sources JAR not found. Run compileJava or genSources first.")

        val fapiVersion = sc.properties.raw("deps", "fabric_api").toString()
        val fapiJar = fileTree(gradle.gradleUserHomeDir.resolve("caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api")).matching {
            include("**/$fapiVersion/**/*.jar")
            exclude("**/*-sources.jar")
        }.singleFile

        val loomJar = fileTree(gradle.gradleUserHomeDir.resolve("caches/modules-2/files-2.1/net.fabricmc/fabric-loom")).matching {
            include("**/fabric-loom-*.jar")
            exclude("**/*-sources.jar")
        }.files.maxByOrNull { it.lastModified() }
            ?: error("fabric-loom JAR not found in Gradle cache — run any Gradle task first.")

        listOf(minecraftDir, fabricApiDir, fabricModulesDir, loomDir).forEach { it.asFile.mkdirs() }

        copy { from(zipTree(mcSources)); into(minecraftDir) }
        copy { from(zipTree(fapiJar)); into(fabricApiDir) }
        copy { from(zipTree(loomJar)); into(loomDir) }

        val modulesRoot = gradle.gradleUserHomeDir.resolve("caches/modules-2/files-2.1/net.fabricmc.fabric-api")
        if (modulesRoot.isDirectory) {
            modulesRoot.walkTopDown().maxDepth(4).filter { it.isFile && it.name.endsWith("4c.jar") }.forEach { jar ->
                val moduleDir = fabricModulesDir.dir(jar.nameWithoutExtension)
                copy { from(zipTree(jar)); into(moduleDir) }
            }
        }

        logger.lifecycle(
            "API explore unpacked to {} (minecraft={}, fabric-api={}, loom={})",
            explore.asFile.absolutePath,
            mcSources.name,
            fapiJar.name,
            loomJar.name,
        )
    }
}
