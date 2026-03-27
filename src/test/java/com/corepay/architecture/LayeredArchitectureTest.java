package com.corepay.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "com.corepay", importOptions = ImportOption.DoNotIncludeTests.class)
public class LayeredArchitectureTest {

    @ArchTest
    static final ArchRule layer_dependencies_are_respected_within_modules = layeredArchitecture()
            .consideringOnlyDependenciesInAnyPackage("com.corepay.modules..")
            .layer("Presentation").definedBy("..presentation..")
            .layer("Application").definedBy("..application..")
            .layer("Domain").definedBy("..domain..")
            .layer("Infrastructure").definedBy("..infrastructure..")

            .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
            // Application is accessed by Presentation.
            // Also accessed by Infrastructure (e.g. mappers or JPA entities realizing ports)
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Presentation", "Infrastructure")
            // Infrastructure should be the outermost detail ring
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            // Domain is the core, anyone can use it, but itself depends on nothing (outside basic Java)
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Presentation");
}