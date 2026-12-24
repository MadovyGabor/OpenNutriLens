package com.mgdevlab.opennutrilens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class UiTokenGuardTest {

    private data class GuardRule(
        val name: String,
        val regex: Regex,
        val hint: String,
    )

    private val rules = listOf(
        GuardRule(
            name = "Hardcoded hex color",
            regex = Regex("""Color\(0x[0-9A-Fa-f]+"""),
            hint = "Use MaterialTheme.colorScheme.* or OpenNutriLensTheme.*Colors",
        ),
        GuardRule(
            name = "Hardcoded named palette color",
            regex = Regex("""Color\.(White|Black|Red|Blue|Green|Yellow|Gray|DarkGray|LightGray)\b"""),
            hint = "Use MaterialTheme.colorScheme.* or OpenNutriLensTheme.overlayColors.*",
        ),
        GuardRule(
            name = "Raw corner shape",
            regex = Regex("""\b(Rounded|Cut)CornerShape\("""),
            hint = "Use MaterialTheme.shapes.* or CircleShape",
        ),
        GuardRule(
            name = "Raw font size or TextStyle",
            regex = Regex("""\b\d+(\.\d+)?\.sp\b|\bTextStyle\("""),
            hint = "Use MaterialTheme.typography.* or Typography.kt extended styles",
        ),
        GuardRule(
            name = "Raw animation duration",
            regex = Regex("""\btween\(|\bdurationMillis\s*=|\bdelayMillis\s*="""),
            hint = "Use OpenNutriLensTheme.motion.* helpers",
        ),
    )

    private val interactiveComponentFiles = setOf(
        "NutriButtons.kt",
        "NutriSelectionCard.kt",
        "NutriAmountUnitField.kt",
        "NutriCustomPortionsCard.kt",
        "NutriStepHeader.kt",
    )

    private fun resolveRepoRoot(): File {
        val start = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var current: File? = start
        while (current != null) {
            if (File(current, "docs/design-system/tokens.json").isFile) {
                return current
            }
            current = current.parentFile
        }
        error("Could not locate repository root from $start")
    }

    private fun stripComments(source: String): String {
        val withoutBlock = source.replace(Regex("""/\*[\s\S]*?\*/""")) { match ->
            match.value.replace(Regex("""[^\n]"""), " ")
        }
        return withoutBlock.lines().joinToString("\n") { line ->
            val idx = line.indexOf("//")
            if (idx >= 0) line.substring(0, idx) else line
        }
    }

    private fun scanFiles(repoRoot: File, files: List<File>): List<String> {
        val violations = mutableListOf<String>()
        files.sortedBy { it.path }.forEach { file ->
            val relPath = file.relativeTo(repoRoot).path.replace('\\', '/')
            val cleaned = stripComments(file.readText())
            cleaned.lines().forEachIndexed { index, line ->
                rules.forEach { rule ->
                    if (rule.regex.containsMatchIn(line)) {
                        violations += "$relPath:${index + 1}: [${rule.name}] ${line.trim()} -> ${rule.hint}"
                    }
                }
            }
        }
        return violations
    }

    @Test
    fun presentationFilesUseThemeTokensOnly() {
        val repoRoot = resolveRepoRoot()
        val featuresDir = File(repoRoot, "shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/features")
        val corePresentationDir = File(repoRoot, "shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/core/presentation")

        val presentationFiles = buildList {
            if (featuresDir.isDirectory) {
                addAll(
                    featuresDir.walkTopDown()
                        .filter { it.isFile && it.extension == "kt" }
                        .filter { it.path.replace('\\', '/').contains("/presentation/") }
                        .toList(),
                )
            }
            if (corePresentationDir.isDirectory) {
                addAll(
                    corePresentationDir.walkTopDown()
                        .filter { it.isFile && it.extension == "kt" }
                        .toList(),
                )
            }
        }

        assertTrue(presentationFiles.isNotEmpty(), "Expected presentation .kt files to scan")
        val violations = scanFiles(repoRoot, presentationFiles)
        assertTrue(
            violations.isEmpty(),
            "Found ${violations.size} design-token violation(s):\n${violations.joinToString("\n")}",
        )
    }

    @Test
    fun coreDesignSystemComponentsAreTokenCleanAndAccessible() {
        val repoRoot = resolveRepoRoot()
        val componentsDir = File(
            repoRoot,
            "shared/src/commonMain/kotlin/com/mgdevlab/opennutrilens/core/designsystem/components",
        )
        val componentFiles = componentsDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()

        assertTrue(componentFiles.isNotEmpty(), "Expected core/designsystem/components .kt files to scan")
        val violations = scanFiles(repoRoot, componentFiles)
        assertTrue(
            violations.isEmpty(),
            "Found ${violations.size} component token violation(s):\n${violations.joinToString("\n")}",
        )

        interactiveComponentFiles.forEach { fileName ->
            val file = componentFiles.firstOrNull { it.name == fileName }
            assertTrue(file != null, "Expected interactive component file $fileName to exist")
            val content = file.readText()
            assertTrue(
                content.contains("touchTargetMin") || content.contains("buttonHeight"),
                "$fileName must reference touchTargetMin or buttonHeight for Fitts's Law compliance",
            )
        }
    }
}
