plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

application { mainClass.set("com.wordhunt.englishmaster.tools.MainKt") }

dependencies {
    implementation(project(":engine"))
    testImplementation(libs.junit)
}

val assets = rootProject.layout.projectDirectory.dir("app/src/main/assets")
val content = rootProject.layout.projectDirectory.dir("content")
val report = rootProject.layout.buildDirectory.file("reports/levels/validation-report.json")

tasks.register<JavaExec>("generateLevels") {
    group = "content"
    description = "Rebuilds the vocabulary and all 450 level files from content/."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wordhunt.englishmaster.tools.MainKt")
    args("generate", content.asFile.path, assets.asFile.path)
}

tasks.register<JavaExec>("validateLevels") {
    group = "verification"
    description = "Fails unless every bundled level passes, and writes a report."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wordhunt.englishmaster.tools.MainKt")
    args("validate", content.asFile.path, assets.asFile.path, report.get().asFile.path)
}
