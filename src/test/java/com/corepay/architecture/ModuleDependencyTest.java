package com.corepay.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.corepay", importOptions = ImportOption.DoNotIncludeTests.class)
public class ModuleDependencyTest {

    @ArchTest
    static final ArchRule modules_should_not_depend_on_other_modules_infrastructure =
        noClasses().that().resideInAnyPackage("com.corepay.modules.payment..")
            .should().dependOnClassesThat().resideInAnyPackage("com.corepay.modules.wallet.infrastructure..")
            .andShould().dependOnClassesThat().resideInAnyPackage("com.corepay.modules.account.infrastructure..")
            .andShould().dependOnClassesThat().resideInAnyPackage("com.corepay.modules.loyalty.infrastructure..");

    @ArchTest
    static final ArchRule infrastructure_cannot_be_accessed_from_outside =
        noClasses().that().resideOutsideOfPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence.entity..")
            .because("Entities should only be accessed through Persistence Adapters inside the Infrastructure layer.");
}