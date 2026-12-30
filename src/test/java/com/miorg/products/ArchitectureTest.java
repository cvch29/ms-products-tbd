package com.miorg.products;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.miorg.products", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule apiDoesNotUsePersistence = noClasses().that().resideInAPackage("..api..")
            .should().dependOnClassesThat().resideInAPackage("..persistence..");

    @ArchTest
    static final ArchRule domainIsFrameworkFree = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..",
                    "..persistence..", "..service..", "..api..");

    @ArchTest
    static final ArchRule servicesDoNotKnowTheWebLayer = noClasses().that().resideInAPackage("..service..")
            .should().dependOnClassesThat().resideInAnyPackage("..api..", "org.springframework.web..");

    @ArchTest
    static final ArchRule repositoriesAreOnlyUsedByServices = classes().that().resideInAPackage("..persistence..")
            .should().onlyBeAccessed().byAnyPackage("..persistence..", "..service..");

    @ArchTest
    static final ArchRule noCycles = slices().matching("com.miorg.products.(*)..").should().beFreeOfCycles();
}
