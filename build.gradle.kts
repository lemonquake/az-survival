// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.roborazzi) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.hilt) apply false
}

val verifyAgentsMd = tasks.register("verifyAgentsMd") {
    val agentsFileProvider = layout.projectDirectory.file("AGENTS.md")
    inputs.file(agentsFileProvider)
    doLast {
        val agentsFile = agentsFileProvider.asFile
        if (!agentsFile.exists()) {
            throw GradleException("CRITICAL ERROR: AGENTS.md was not found in the root directory! This project requires AGENTS.md to list best practices and avoid common mistakes.")
        }
        println("\n=========================================================")
        println("📖 RUNNING AGENTS.MD GUIDELINES VERIFICATION")
        println("=========================================================")
        agentsFile.readLines().take(20).forEach { println(" | $it") }
        println("=========================================================\n")
    }
}

// Hook it into build processes for all projects
allprojects {
    tasks.configureEach {
        if (name.startsWith("compile") || name.startsWith("preBuild") || name.startsWith("assemble")) {
            dependsOn(":verifyAgentsMd")
        }
    }
}

