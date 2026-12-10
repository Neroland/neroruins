import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer, common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, mods.toml tokens, runs, ecjCheck - is
// za.co.neroland.forge; this adds the optional Nerospace API.
plugins {
    id("za.co.neroland.forge")
}

val node = nerolandNode
val nerospaceVersion = rootProject.property("nerospace_version").toString()

// Nerospace (optional Precursor Trail oxygen and planet traits): compile-time only, reached behind
// NerospaceCompat's isModLoaded guard. Dev clients load it only with -PwithNerospace.
if (nerospaceVersion.isNotEmpty()) {
    node.siblingCompileOnly("nerospace", nerospaceVersion)
    if (project.hasProperty("withNerospace")) {
        dependencies.add("runtimeOnly", "za.co.neroland.nerospace:nerospace-forge-${node.mc}:$nerospaceVersion")
    }
}
