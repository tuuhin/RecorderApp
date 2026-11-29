plugins {
    id("com.google.protobuf")
}

protobuf {
    val protocArtifact = catalog.requireLibrary("protobuf.protoc").get()

    protoc {
        artifact = protocArtifact.toString()
    }

    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java") {
                    option("lite")
                }
                create("kotlin") {
                    option("lite")
                }
            }
        }
    }
}

dependencies {
    addCatalogDependencies("implementation", "protobuf.javalite", "protobuf.kotlin.lite")
}
