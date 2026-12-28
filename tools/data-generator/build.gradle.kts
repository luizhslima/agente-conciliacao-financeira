plugins {
    id("recon.java-application")
}

description = "Gerador de dados sintéticos de conciliação com gabarito (ground truth) para os evals."

dependencies {
    implementation(project(":libs:recon-domain"))
    implementation(libs.datafaker)
}

application {
    mainClass = "dev.reconagent.datagen.DataGeneratorCli"
}

// Datasets oficiais. "dev" é para iterar; "test" é congelado e só alimenta o gate do CI.
// Seeds diferentes garantem que não se "treine no teste".
val datasetsDir = rootProject.layout.projectDirectory.dir("evals/datasets")

fun registerDataset(name: String, seed: Long, cases: Int) =
    tasks.register<JavaExec>("generate${name.replaceFirstChar(Char::uppercase)}Dataset") {
        group = "datasets"
        description = "Gera o dataset sintético '$name' em evals/datasets/$name"
        classpath = sourceSets.main.get().runtimeClasspath
        mainClass = application.mainClass
        args("--seed=$seed", "--cases=$cases", "--month=2026-11", "--out=${datasetsDir.dir(name).asFile.absolutePath}")
    }

registerDataset("dev", seed = 42L, cases = 500)
registerDataset("test", seed = 20261227L, cases = 500)
