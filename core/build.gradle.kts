plugins {
    `java-library`
    id("friends-conventions")
}

// No Paper dependency: the build rejects a Bukkit import here. plugin-infrastructure is allowed
// because SchemaMigrator imports only java.* and javax.sql (see the spec).
dependencies {
    api(projects.api)
    api(libs.configurate.core)
    implementation(libs.mybatis)
    implementation(libs.mariadb.client)
    implementation(libs.plugin.infrastructure)
    testImplementation(libs.testcontainers.mariadb)
}
