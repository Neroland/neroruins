import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (remap on obfuscated lines), the jar name, common/
// source, Maven publishing, Neroland Core, Fabric API, Sentry, JEI/EMI, fabric.mod.json tokens, the access widener, runs, ecjCheck - is
// za.co.neroland.fabric; this adds the optional Nerospace API.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val nerospaceVersion = rootProject.property("nerospace_version").toString()

// Nerospace (optional Precursor Trail oxygen and planet traits): compile-time only, reached behind
// NerospaceCompat's isModLoaded guard. Dev clients load it only with -PwithNerospace.
if (nerospaceVersion.isNotEmpty()) {
    node.siblingCompileOnly("nerospace", nerospaceVersion)
    if (project.hasProperty("withNerospace")) {
        dependencies.add(if (node.obfuscated) "modRuntimeOnly" else "runtimeOnly",
                "za.co.neroland.nerospace:nerospace-fabric-${node.mc}:$nerospaceVersion")
    }
}
