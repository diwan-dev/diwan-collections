pluginManagement {
    includeBuild("build-logic") {
        name = "collections-build-logic"
    }
}

rootProject.name = "diwan-collections"

// The contracts library is built from its local source (branch v0.4) until contracts 0.4.0 ships;
// then the Maven pin in gradle.properties returns. Both modules are substituted by name, because
// Gradle does not match the contracts root project to its module on its own.
includeBuild("../../ContractProject/code") {
    name = "diwan-contracts"
    dependencySubstitution {
        substitute(module("org.aristonis:diwan-contracts")).using(project(":"))
        substitute(module("org.aristonis:diwan-contracts-testing")).using(project(":testing"))
    }
}
