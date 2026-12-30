package app.notekea.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.type.KoTypeDeclaration
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArchitectureTest : ArchitectureTestBase() {
    @Test
    fun `domain does not depend on other layers or on frameworks`() {
        filesInLayer(layer = DOMAIN_LAYER)
            .assertFalse(additionalMessage = "ARCHITECTURE.md §1") { file ->
                // An `actual` is the platform's half of a common function, so it may use the platform.
                val isPlatformHalf = file.sourceSetName != COMMON_MAIN && file.functions().any { it.hasActualModifier }

                file.imports.any { import ->
                    val isOtherLayer = importsLayer(import.name, listOf(DATA_LAYER, PRESENTATION_LAYER, DI_LAYER))

                    isOtherLayer ||
                        (!isPlatformHalf && forbiddenDomainImportPrefixes.any { import.name.startsWith(it) })
                }
            }
    }

    @Test
    fun `domain errors are sealed interfaces in domain`() {
        productionScope
            .interfaces()
            .withNameEndingWith("Error")
            .assertTrue(additionalMessage = "ARCHITECTURE.md §3") {
                it.hasSealedModifier && isInLayer(it.containingFile, DOMAIN_LAYER)
            }
    }

    @Test
    fun `no error is a class or an enum`() {
        productionScope
            .classes(includeNested = false)
            .withNameEndingWith("Error")
            .assertFalse(additionalMessage = "ARCHITECTURE.md §3: declare it as a sealed interface") { true }
    }

    @Test
    fun `domain classes hold no mutable state`() {
        filesInLayer(layer = DOMAIN_LAYER)
            .assertFalse(additionalMessage = "compose-stability.conf declares them stable") {
                // FenceTracker walks a text inside one function; it is never held in a state.
                it
                    .classes()
                    .filterNot { domainClass -> domainClass.name == "FenceTracker" }
                    .any { domainClass ->
                        domainClass.properties(includeNested = false).any { property ->
                            property.isVar
                        }
                    }
            }
    }

    @Test
    fun `core depends on no feature`() {
        productionScope
            .files
            .filter {
                it.packagee?.name?.startsWith(prefix = CORE_PACKAGE_PREFIX) == true
            }.assertFalse(
                additionalMessage = "ARCHITECTURE.md §1: features depend on core, never the other way"
            ) { file ->
                file.imports.any {
                    featureOf(packageName = it.name) != null
                }
            }
    }

    @Test
    fun `the parts of core never use each other in circles`() {
        val uses = productionScope
            .files
            .filterNot { isInLayer(it, DI_LAYER) }
            .groupBy { corePartOf(it.packagee?.name) }
            .mapValues { (part, files) ->
                files.flatMap { it.imports }.mapNotNull { corePartOf(it.name) }.toSet() - setOfNotNull(part)
            }

        val inCircles = uses.keys.filterNotNull().filter { part ->
            val reached = generateSequence(uses.getValue(part)) { parts ->
                (parts + parts.flatMap { uses[it].orEmpty() }).takeIf { it.size > parts.size }
            }.last()

            part in reached
        }

        assertEquals(emptyList(), inCircles, "ARCHITECTURE.md §1")
    }

    @Test
    fun `what everything may use uses nothing of the app`() {
        productionScope
            .files
            .filter { corePartOf(it.packagee?.name) == COMMON_PART }
            .assertFalse(additionalMessage = "ARCHITECTURE.md §1") { file ->
                file.imports.any { it.name.startsWith(APP_PACKAGE_PREFIX) && corePartOf(it.name) != COMMON_PART }
            }
    }

    @Test
    fun `every package belongs to core, a feature, the shell or the app's own wiring`() {
        productionScope
            .files
            .mapNotNull { it.packagee?.name }
            .filter { it.startsWith(APP_PACKAGE_PREFIX) }
            .forEach { assertTrue(it.removePrefix(APP_PACKAGE_PREFIX).substringBefore('.') in APP_PARTS, it) }
    }

    @Test
    fun `common code uses no Java`() {
        val javaReference = Regex(JAVA_REFERENCE_PATTERN)

        Konsist
            .scopeFromSourceSet(COMMON_MAIN, MODULE_NAME)
            .files
            .assertFalse(additionalMessage = "GUIDELINES.md §2: put it behind a port, in jvmMain") {
                javaReference.containsMatchIn(it.text)
            }
    }

    @Test
    fun `dispatchers are injected instead of referenced directly`() {
        val dispatcherReference = Regex(DIRECT_DISPATCHER_PATTERN)

        runningCodeScope
            .files
            .filterNot { it.name == DISPATCHERS_IMPLEMENTATION }
            .assertFalse(additionalMessage = "ARCHITECTURE.md §5: inject AppDispatchers") {
                dispatcherReference.containsMatchIn(it.text)
            }
    }

    @Test
    fun `what is read from or written to JSON lives in the data layer`() {
        productionScope
            .classes()
            .filter { it.hasAnnotationWithName(JSON_ANNOTATION) }
            .assertTrue(additionalMessage = "ARCHITECTURE.md §2") {
                it.resideInPackage("..$DATA_LAYER..")
            }
    }

    @Test
    fun `implementations are not named Impl`() {
        productionScope
            .classes()
            .assertFalse(additionalMessage = "ARCHITECTURE.md §2: name it after the technology") {
                it.name.endsWith("Impl")
            }
    }

    @Test
    fun `interfaces are fully abstract`() {
        allCodeScope.interfaces().assertFalse(
            additionalMessage = "GUIDELINES.md §1: move shared behavior to an abstract class"
        ) { declaration ->
            val hasFunctionBody = declaration.functions(includeNested = false).any {
                it.hasBlockBody || it.hasExpressionBody
            }

            val hasPropertyGetter = declaration.properties(includeNested = false).any {
                it.hasGetter
            }

            hasFunctionBody || hasPropertyGetter
        }
    }

    @Test
    fun `interfaces are not extended with extension functions or properties`() {
        val interfaceNames = allCodeScope.interfaces().map { it.name }.toSet()

        val extendedTypeName: (KoTypeDeclaration?) -> String? = { type ->
            type
                ?.name
                ?.substringBefore('<')
                ?.removeSuffix(suffix = "?")
        }

        allCodeScope
            .functions(includeNested = true, includeLocal = true)
            .assertFalse(additionalMessage = "GUIDELINES.md §1: declare it in the interface or a class") {
                extendedTypeName(it.receiverType) in interfaceNames
            }

        allCodeScope
            .properties(includeNested = true)
            .assertFalse(additionalMessage = "GUIDELINES.md §1: declare it in the interface or a class") {
                extendedTypeName(it.receiverType) in interfaceNames
            }
    }

    @Test
    fun `koin is only used through constructor injection`() {
        runningCodeScope.files.assertFalse(additionalMessage = "ARCHITECTURE.md §6") { file ->
            file.imports.any { it.name == KOIN_COMPONENT_IMPORT }
        }
    }

    @Test
    fun `only the system environment reads the operating system name`() {
        productionScope
            .files
            .filterNot { it.name == SYSTEM_ENVIRONMENT_IMPLEMENTATION }
            .assertFalse(
                additionalMessage = "PLATFORM_GUIDELINES.md: read PlatformConventions instead"
            ) { it.text.contains(OS_NAME_PROPERTY) }
    }

    @Test
    fun `features do not depend on each other`() {
        productionScope
            .files
            .filter {
                featureOf(packageName = it.packagee?.name) != null
            }.assertFalse(
                additionalMessage = "ARCHITECTURE.md §1: share through core, or let the app compose the features"
            ) { file ->
                val feature = featureOf(file.packagee?.name)

                file.imports.any { import ->
                    featureOf(packageName = import.name).let {
                        it != null && it != feature
                    }
                }
            }
    }

    @Test
    fun `only the app's root depends on the shell`() {
        productionScope
            .files
            .filter {
                featureOf(packageName = it.packagee?.name) != null ||
                    it.packagee?.name?.startsWith(prefix = CORE_PACKAGE_PREFIX) == true
            }.assertFalse(
                additionalMessage = "ARCHITECTURE.md §1: the shell assembles the features, nothing depends on it"
            ) { file ->
                file.imports.any { it.name.startsWith(SHELL_PACKAGE_PREFIX) }
            }
    }

    @Test
    fun `presentation does not depend on data`() {
        filesInLayer(layer = PRESENTATION_LAYER)
            .assertFalse(additionalMessage = "ARCHITECTURE.md §1") { file ->
                file.imports.any { importsLayer(it.name, listOf(DATA_LAYER)) }
            }
    }

    @Test
    fun `system clock is only read in dependency injection`() {
        runningCodeScope
            .files
            .filterNot { isInLayer(it, DI_LAYER) }
            .assertFalse(additionalMessage = "ARCHITECTURE.md §5: inject kotlin.time.Clock") {
                it.text.contains(SYSTEM_CLOCK)
            }
    }

    @Test
    fun `shipped code never asks java time for the moment directly`() {
        val directRead = Regex(DIRECT_TIME_PATTERN)

        shippedScope.files.assertFalse(additionalMessage = "ARCHITECTURE.md §5: take a clock") {
            directRead.containsMatchIn(it.text)
        }
    }

    @Test
    fun `use cases live in domain and expose a single operator invoke`() {
        productionScope
            .classes()
            .withNameEndingWith("UseCase")
            .assertTrue(additionalMessage = "ARCHITECTURE.md §2") { useCase ->
                val invokeFunctions = useCase.functions().filter { it.name == "invoke" }

                val hasSingleOperatorInvoke = invokeFunctions.size == 1 && invokeFunctions.first().hasOperatorModifier

                hasSingleOperatorInvoke && isInLayer(useCase.containingFile, DOMAIN_LAYER)
            }
    }

    @Test
    fun `view models extend BaseViewModel and live in presentation`() {
        productionScope
            .classes()
            .withNameEndingWith("ViewModel")
            .filterNot { it.name == BASE_VIEW_MODEL }
            .assertTrue(additionalMessage = "ARCHITECTURE.md §4") { viewModel ->
                val parentNames = viewModel.parents().map {
                    it.name.substringBefore('<')
                }

                val extendsBase = BASE_VIEW_MODEL in parentNames
                extendsBase && isInLayer(viewModel.containingFile, PRESENTATION_LAYER)
            }
    }
}
