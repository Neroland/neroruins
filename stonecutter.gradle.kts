import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import za.co.neroland.gradle.jsonMap

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects, syncModels/genAssets) is za.co.neroland.controller; this
// file holds what NeroRuins does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

val nerospaceVersion = rootProject.property("nerospace_version").toString()

neroland {
    dependsOnCore = true
    // Nerospace is optional (the Precursor Trail's oxygen sources and planet traits); compile-time only.
    siblings("nerospace")
    // Optional Nerospace floor: an older Nerospace without the 2.13.0 oxygen API must not load alongside this build.
    metadataTokens["nerospace_version"] = nerospaceVersion
    metadataTokens["nerospace_version_range"] = "[$nerospaceVersion,3.0)"
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    fabricLegacyAccessWidener = { "legacy.accesswidener" }

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.5", """\bprotected (VoxelShape getShape|VoxelShape getCollisionShape|BlockState rotate|BlockState mirror|RenderShape getRenderShape|void tick)\(""", "public \$1(")
    rename("1.20.5", """net\.minecraft\.world\.level\.chunk\.status\.ChunkStatus""", "net.minecraft.world.level.chunk.ChunkStatus")
    rename("1.20.5", """\b(?:level|server|site)\.registryAccess\(\)\.createSerializationContext\(NbtOps\.INSTANCE\)""", "NbtOps.INSTANCE")
    rename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """\.eyeHeight\(1\.6F \* scale\)""", "")
    rename("1.20.5", """mob\.finalizeSpawn\(server, server\.getCurrentDifficultyAt\(spot\), EntitySpawnReason\.SPAWNER, null\)""", "mob.finalizeSpawn(server, server.getCurrentDifficultyAt(spot), EntitySpawnReason.SPAWNER, null, null)")
    rename("1.20.5", """checkStructurePresence\(candidate, hub, spread, false\)""", "checkStructurePresence(candidate, hub, false)")
    rename("1.20.5", """Holder<MobEffect> effect""", "MobEffect effect")
    rename("1.20.3", """NbtIo\.readCompressed\(file, NbtAccounter\.unlimitedHeap\(\)\)""", "NbtIo.readCompressed(file.toFile())")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    // 26.1 renamed ChunkPos.asLong(x, z) to pack and Entity.getTags() to entityTags().
    rename("26.1", """\bChunkPos\.pack\(""", "ChunkPos.asLong(")
    rename("26.1", """\.entityTags\(\)""", ".getTags()")
    // --- Entity renames (as NeroCreatures) ---
    // 1.21.2 moved the level into these entity calls (EntityType.create, hurt -> hurtServer,
    // doHurtTarget, spawnAtLocation) and EntityType.Builder.build takes the id as a string before it.
    rename("1.21.2", """\.create\((\w+), EntitySpawnReason\.\w+\)""", ".create(\$1)")
    rename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation(")
    rename("1.21.2", """\.doHurtTarget\(\w+, """, ".doHurtTarget(")
    rename("1.21.2", """\.hurtServer\(\w+, """, ".hurt(")
    rename("1.21.2", """\.build\(key\)\)""", ".build(key.location().toString()))")
    // 1.21.5 renamed Entity.moveTo(x, y, z, yRot, xRot) -> snapTo(..).
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    // 1.21.2 renamed MobSpawnType -> EntitySpawnReason (SPAWN_EGG became SPAWN_ITEM_USE).
    rename("1.21.2", """\bEntitySpawnReason\.SPAWN_ITEM_USE\b""", "MobSpawnType.SPAWN_EGG")
    rename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType")
}

// 1.20-1.20.4 loot tables: a loot_table entry names its table with `name` (not `value`), and the data shard's log id
// is item NBT (set_nbt) rather than a data component (set_components).
fun convertLegacyLoot(value: Any?) {
    if (value is Map<*, *>) {
        val m = jsonMap(value)
        if (m["type"] == "minecraft:loot_table" && m["value"] is String) {
            m["name"] = m.remove("value")
        }
        if (m["function"] == "minecraft:set_components") {
            val components = jsonMap(m.remove("components"))
            if (components.keys != setOf("neroruins:log_id")) {
                throw GradleException("Unsupported data-shard components")
            }
            m["function"] = "minecraft:set_nbt"
            m["tag"] = JsonOutput.toJson(components)
        }
        m.values.forEach { convertLegacyLoot(it) }
    } else if (value is List<*>) {
        value.forEach { convertLegacyLoot(it) }
    }
}

subprojects {
    if (name in listOf("1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4")) {
        tasks.withType<ProcessResources>().matching { it.name == "processResources" }.configureEach {
            val pr = this
            doLast {
                val slurper = JsonSlurper()
                project.fileTree(pr.destinationDir).matching {
                    include("data/neroruins/loot_tables/**/*.json")
                }.forEach { file ->
                    val loot = slurper.parse(file)
                    convertLegacyLoot(loot)
                    file.writeText(JsonOutput.toJson(loot), Charsets.UTF_8)
                }
            }
        }
    }
}
