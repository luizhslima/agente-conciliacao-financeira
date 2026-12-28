// Aplicação Spring Boot implantável.
plugins {
    id("recon.java-conventions")
    id("org.springframework.boot")
}

val libs = the<VersionCatalogsExtension>().named("libs")
fun lib(alias: String) = libs.findLibrary(alias).get()

dependencies {
    implementation(platform(lib("spring-modulith-bom")))
    implementation(platform(lib("spring-ai-bom")))
    testImplementation(platform(lib("spring-modulith-bom")))
    testImplementation(platform(lib("spring-ai-bom")))
    // developmentOnly não herda de implementation: precisa do BOM explicitamente.
    "developmentOnly"(platform(lib("spring-boot-bom")))
}
