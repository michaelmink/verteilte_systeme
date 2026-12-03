plugins {
    java
    application
}
group = "org.example"
version = "1.0.0"
repositories {
    mavenCentral()
}
dependencies {
    implementation("com.google.code.gson:gson:2.11.0")
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // Erzeugt Java-17-kompatible Klassen, wenn mit JDK 17 oder neuer kompiliert wird.
    options.release.set(17)
}
application {
    mainClass.set("org.example.Controller")
}
tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
// Fat-Jar, damit die Skripte ohne Gradle-Aufruf funktionieren.
val fatJar by tasks.registering(Jar::class) {
    archiveFileName.set("vs-lab3.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest {
        attributes["Main-Class"] = "org.example.SetUpNode"
    }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().map { dependency ->
            if (dependency.isDirectory) dependency else zipTree(dependency)
        }
    })
}
tasks.named("build") {
    dependsOn(fatJar)
}