plugins {
    `java-library`
    id("friends-conventions")
    id("friends-publish")
}

// Only the event classes need Paper: other plugins listen to them, so they must live in the
// module those plugins compile against, and a Bukkit event cannot exist without Bukkit's Event.
dependencies {
    compileOnlyApi(libs.paper.api)
    testRuntimeOnly(libs.paper.api)
}
