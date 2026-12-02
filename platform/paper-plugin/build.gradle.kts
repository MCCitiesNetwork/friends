import me.drownek.plugwright.local.LocalMode

plugins {
    `java-library`
    id("friends-conventions")
    id("friends-shared-relocation")
    alias(libs.plugins.run.paper)
    alias(libs.plugins.plugwright)
}

// The distributable is friends-paper-<version>.jar; the module directory name says nothing to an operator.
base {
    archivesName = "friends-paper"
}

dependencies {
    api(projects.core)
    compileOnlyApi(libs.paper.api)
    compileOnly(libs.namebook.api)
    compileOnly(libs.nexo)
    compileOnly(libs.placeholderapi)
    implementation(libs.configurate.yaml)
    implementation(libs.plugin.infrastructure)
    // Implementation, not runtime-only: NamebookNamesTest implements Namebook, whose finder
    // names Bukkit's ServicesManager.
    testImplementation(libs.paper.api)
    testImplementation(libs.namebook.api)
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    jar {
        archiveClassifier = "unshaded"
    }

    shadowJar {
        archiveClassifier = ""
        // Relocations live in friends-shared-relocation.
        mergeServiceFiles()
    }

    processResources {
        val projectVersion = version
        // Declared as an input so a version change re-expands the descriptor.
        inputs.property("version", projectVersion)
        filesMatching("paper-plugin.yml") {
            expand("version" to projectVersion)
        }
    }

    runServer {
        minecraftVersion(libs.versions.minecraft.get())
    }
}

// Live-server tests: ./gradlew :platform:paper-plugin:plugwrightTest. A separate task, never wired
// into test, check or build: it starts MariaDB and a Paper server and takes about a minute.
plugwright {
    testsDir.set(file("src/test/e2e"))

    environments {
        create("local", LocalMode) {
            minecraftVersion.set(libs.versions.minecraft.get())
            // Agreement to the Minecraft EULA, given by the project owner for this test server.
            acceptEula.set(true)

            // The bots speak 1.21.11; ViaVersion and ViaBackwards let them join a 26.3 server.
            downloadPlugins {
                url("https://cdn.modrinth.com/data/P1OZGk5p/versions/Fkfcr89K/ViaVersion-5.12.2.jar")
                url("https://cdn.modrinth.com/data/NpvuJQoq/versions/WFO37e8T/ViaBackwards-5.12.2.jar")
                // For the %friends_*% placeholders spec.
                url("https://cdn.modrinth.com/data/lKEzGugV/versions/pIvQcXW8/PlaceholderAPI-2.12.3.jar")
            }

            // Pins the bots to a 1.21.11 client: see src/test/e2e/plugins/client-version.ts.
            plugins {
                local("client-version")
            }

            writeFiles {
                // Written before plugwright adds its own keys (online-mode, port, RCON); the server
                // fills in the rest. Paper 26.3 defaults to white-list=true, which would kick the
                // bots. A flat world: on normal terrain, mineflayer's physics through ViaBackwards
                // now and then sends a movement 26.3 rejects ("Invalid move player packet
                // received"), kicking the bots mid-test; on a flat world it has not happened.
                file("server.properties", """
                    white-list=false
                    level-type=minecraft\:flat
                    generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:dirt","height"\:2},{"block"\:"minecraft\:grass_block","height"\:1}],"biome"\:"minecraft\:plains"}
                    generate-structures=false
                """.trimIndent())
                // The dev database from compose.dev.yml.
                file("plugins/Friends/database.yml", """
                    url: "mariadb://localhost:3308/friends"
                    username: "friends"
                    password: "friends"
                """.trimIndent())
            }
        }
    }
}

val startE2eDatabase = tasks.register<Exec>("startE2eDatabase") {
    description = "Starts the MariaDB from compose.dev.yml for the live-server tests."
    commandLine("docker", "compose", "-f", rootProject.file("compose.dev.yml").absolutePath, "up", "-d", "--wait")
}

// Plugwright registers its tasks late, so they are matched by name rather than tasks.named(...).
tasks.matching { it.name == "plugwrightProvisionLocal" }.configureEach {
    dependsOn(startE2eDatabase)
}
