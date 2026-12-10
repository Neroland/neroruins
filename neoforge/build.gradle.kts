import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, the jar name, common/ source, Maven publishing, Neroland Core, Sentry JarJar, JEI/EMI,
// unit tests, neoforge.mods.toml tokens, runs, ecjCheck - is
// za.co.neroland.neoforge; this adds the optional Nerospace API.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val nerospaceVersion = rootProject.property("nerospace_version").toString()

// Nerospace (optional Precursor Trail oxygen and planet traits): compile-time only, reached behind
// NerospaceCompat's isModLoaded guard. Dev clients load it only with -PwithNerospace.
if (nerospaceVersion.isNotEmpty()) {
    node.siblingCompileOnly("nerospace", nerospaceVersion)
    if (project.hasProperty("withNerospace")) {
        dependencies.add("runtimeOnly", "za.co.neroland.nerospace:nerospace-neoforge-${node.mc}:$nerospaceVersion")
    }
}
