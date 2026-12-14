package com.judopay.judokit

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register

/**
 * Fails the build when the library's consumer keep rules get broad enough to stop R8
 * from shrinking apps that use the SDK (the problem Google Play reports for SDKs).
 *
 * It checks two things:
 * 1. The consumer rules file itself: no `-keep` rule may use a `*` class wildcard or a
 *    `{ *; }` member body, and no global option may hide warnings for other libraries.
 * 2. The R8 Configuration Analyzer report of an app that uses the library: no SDK rule may
 *    keep classes together with their members (keeping a class alone, as `-keepnames` does,
 *    is fine), and the SDK rules together may keep at most [maxKeptItems] classes, fields
 *    and methods.
 *
 * Rules starting with one of [exemptRules] skip both checks and don't count towards
 * [maxKeptItems]. Use it only for rules that are broad on purpose, or for known problems
 * that are tracked separately, and say which in a comment.
 *
 * The analyzer's HTML report embeds its data as JSON in a `keepradius-data` script tag.
 * That format isn't documented, so if AGP changes it this task fails instead of passing
 * without checking anything.
 */
abstract class VerifyConsumerKeepRulesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val consumerRules: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val analyzerReport: RegularFileProperty

    /** Part of the path R8 records for this library's exported consumer rules. */
    @get:Input
    abstract val consumerRulesOrigin: Property<String>

    @get:Input
    abstract val maxKeptItems: Property<Int>

    /** Package prefixes that `-dontwarn` may name: the SDK's own and its optional dependencies'. */
    @get:Input
    abstract val allowedDontwarn: ListProperty<String>

    @get:Input
    abstract val exemptRules: ListProperty<String>

    @get:OutputFile
    abstract val summary: RegularFileProperty

    @TaskAction
    fun verify() {
        val problems = lintRulesFile() + checkReport()
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Consumer keep rules check failed:\n" + problems.joinToString("\n") { "  - $it" } +
                    "\nKeep rules should name the classes the SDK accesses by reflection. " +
                    "See the header of consumer-rules.pro.",
            )
        }
    }

    private fun lintRulesFile(): List<String> {
        val file = consumerRules.get().asFile
        val rules = splitRules(file.readText()).filterNot { it.isExempt() }
        return rules.flatMap { rule ->
            val head = rule.substringBefore('{')
            val option = head.trim().substringBefore(' ').substringBefore(',')
            buildList {
                val keepsClasses = option in CLASS_KEEPING_OPTIONS && !head.contains("allowshrinking")
                if (keepsClasses && WILDCARD_CLASS.containsMatchIn(head) && !INHERITANCE.containsMatchIn(head)) {
                    add("${file.name}: '${rule.oneLine()}' keeps every class matching a wildcard")
                }
                if (keepsClasses && rule.contains(ALL_MEMBERS)) {
                    add("${file.name}: '${rule.oneLine()}' keeps every member with { *; }")
                }
                if (option in FORBIDDEN_GLOBAL_OPTIONS) {
                    add("${file.name}: '${rule.oneLine()}' is a global option that affects the whole app")
                }
                val dontwarnTarget = head.trim().substringAfter(' ').trim()
                if (option == "-dontwarn" && allowedDontwarn.get().none { dontwarnTarget.startsWith(it) }) {
                    add("${file.name}: '${rule.oneLine()}' hides warnings for code the SDK doesn't own")
                }
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun checkReport(): List<String> {
        val html = analyzerReport.get().asFile.readText()
        val json =
            REPORT_DATA.find(html)?.groupValues?.get(1)
                ?: return listOf("No keepradius-data found in the R8 analyzer report. Has the report format changed?")
        val data = JsonSlurper().parseText(json) as Map<String, Any?>

        val origins =
            (data["fileOriginTable"] as List<Map<String, Any?>>)
                .filter { (it["filename"] as String).replace('\\', '/').contains(consumerRulesOrigin.get()) }
                .map { it["id"] }
                .toSet()
        if (origins.isEmpty()) {
            return listOf("The R8 analyzer report has no rules from '${consumerRulesOrigin.get()}'. Has the report format changed?")
        }

        val rules =
            (data["keepRuleKeepRadiusTable"] as List<Map<String, Any?>>)
                .filter { (it["origin"] as? Map<String, Any?>)?.get("fileOriginId") in origins }
                .map { rule ->
                    val radius = rule["keepRadius"] as Map<String, Any?>
                    KeptItems(
                        rule = (rule["source"] as String).oneLine(),
                        classes = (radius["classKeepRadius"] as List<*>).size,
                        fields = (radius["fieldKeepRadius"] as List<*>).size,
                        methods = (radius["methodKeepRadius"] as List<*>).size,
                    )
                }.sortedByDescending { it.total }
        val (exempt, checked) = rules.partition { it.rule.isExempt() }

        val total = checked.sumOf { it.total }
        summary.get().asFile.writeText(
            buildString {
                appendLine("SDK consumer keep rules: $total kept items (limit ${maxKeptItems.get()})")
                checked.forEach { appendLine(it.format()) }
                if (exempt.isNotEmpty()) {
                    appendLine()
                    appendLine("Exempt rules: ${exempt.sumOf { it.total }} kept items, not counted")
                    exempt.forEach { appendLine(it.format()) }
                }
            },
        )
        logger.lifecycle("SDK consumer keep rules keep $total items (limit ${maxKeptItems.get()})")

        return buildList {
            checked
                .filter { it.classes > 0 && it.fields + it.methods > 0 }
                .forEach { add("'${it.rule}' keeps ${it.classes} classes with their members in the sample app") }
            if (total > maxKeptItems.get()) {
                add(
                    "The SDK consumer rules keep $total items, more than the limit of ${maxKeptItems.get()}. " +
                        "See ${summary.get().asFile} for the breakdown.",
                )
            }
        }
    }

    private data class KeptItems(
        val rule: String,
        val classes: Int,
        val fields: Int,
        val methods: Int,
    ) {
        val total = classes + fields + methods

        fun format() = "%6d  classes=%d fields=%d methods=%d  %s".format(total, classes, fields, methods, rule)
    }

    private fun String.isExempt() = oneLine().let { rule -> exemptRules.get().any { rule.startsWith(it) } }

    private companion object {
        val CLASS_KEEPING_OPTIONS = setOf("-keep", "-keepclasseswithmembers")
        val FORBIDDEN_GLOBAL_OPTIONS =
            setOf(
                "-dontshrink",
                "-dontoptimize",
                "-dontobfuscate",
                "-ignorewarnings",
                "-keepattributes",
                "-repackageclasses",
                "-flattenpackagehierarchy",
                "-allowaccessmodification",
            )
        val WILDCARD_CLASS = Regex("""\s(class|interface|enum)\s+[^\s,{]*\*""")

        /** `class * extends Foo` keeps the subclasses of one type, not a package. */
        val INHERITANCE = Regex("""\s(class|interface)\s+\*\s+(extends|implements)\s""")
        val ALL_MEMBERS = Regex("""\{\s*\*\s*;\s*}""")
        val REPORT_DATA = Regex("""<script id="keepradius-data" type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)

        /** Splits a rules file into rules: each starts with an option at the start of a line. */
        fun splitRules(text: String): List<String> =
            text
                .lines()
                .map { it.substringBefore('#') }
                .filter { it.isNotBlank() }
                .fold(mutableListOf<StringBuilder>()) { rules, line ->
                    if (line.trimStart().startsWith("-") && rules.lastOrNull()?.let { it.count { c -> c == '{' } == it.count { c -> c == '}' } } != false) {
                        rules.add(StringBuilder(line))
                    } else {
                        rules.last().append('\n').append(line)
                    }
                    rules
                }.map { it.toString() }

        fun String.oneLine() = replace(Regex("""\s+"""), " ").trim().let { if (it.length > 120) it.take(117) + "..." else it }
    }
}

/**
 * Registers `verifyConsumerKeepRules` and adds it to `check`. It runs the R8 Configuration
 * Analyzer on the release build of [appProjectPath], which must depend on this library.
 */
fun Project.configureConsumerKeepRulesVerification(
    appProjectPath: String,
    maxKeptItems: Int,
    allowedDontwarn: List<String>,
    exemptRules: List<String> = emptyList(),
) {
    val appProject = project(appProjectPath)
    val libraryName = name
    val verify =
        tasks.register<VerifyConsumerKeepRulesTask>("verifyConsumerKeepRules") {
            group = "verification"
            description = "Checks that the consumer keep rules don't keep more of the SDK than R8 needs"
            dependsOn("$appProjectPath:analyzeReleaseR8Config")
            consumerRules.set(layout.projectDirectory.file("consumer-rules.pro"))
            analyzerReport.set(appProject.layout.buildDirectory.file("reports/r8/r8-config-analyzer-release.html"))
            consumerRulesOrigin.set("/$libraryName/build/intermediates/consumer_proguard_dir/")
            this.maxKeptItems.set(maxKeptItems)
            this.allowedDontwarn.set(allowedDontwarn)
            this.exemptRules.set(exemptRules)
            summary.set(layout.buildDirectory.file("reports/consumer-keep-rules/summary.txt"))
        }
    tasks.named("check") { dependsOn(verify) }
}
