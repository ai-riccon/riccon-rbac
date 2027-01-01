package com.riccon.rbac.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit 架构测试：校验模块化单体边界、平台仅依赖公开 api 包与分层依赖方向。
 */
class ModuleBoundaryArchTest {

    private static final List<String> MODULES = List.of("auth", "role", "menu", "user", "audit");
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.riccon.rbac");

    @Test
    void platformOnlyDependsOnModuleApiPackages() {
        List<String> forbidden = new ArrayList<>();
        for (String module : MODULES) {
            for (String layer : List.of("application", "domain", "infra", "interfaces")) {
                forbidden.add("com.riccon.rbac." + module + "." + layer + "..");
            }
        }
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.platform..")
                .should().dependOnClassesThat().resideInAnyPackage(forbidden.toArray(String[]::new));
        rule.check(CLASSES);
    }

    @Test
    void modulesOnlyDependOnOtherModulesApiPackages() {
        for (String module : MODULES) {
            List<String> forbidden = otherModuleInternalPackages(module);
            ArchRule rule = noClasses()
                    .that().resideInAPackage("com.riccon.rbac." + module + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(forbidden.toArray(String[]::new));
            rule.check(CLASSES);
        }
    }

    @Test
    void authAndPlatformApplicationsDoNotDependOnInfrastructure() {
        ArchRule authRule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.auth.application..")
                .should().dependOnClassesThat().resideInAPackage("com.riccon.rbac.auth.infra..");
        ArchRule platformRule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.platform.application..")
                .should().dependOnClassesThat().resideInAPackage("com.riccon.rbac.platform.infra..");
        authRule.check(CLASSES);
        platformRule.check(CLASSES);
    }

    @Test
    void domainLayersDoNotDependOnInfraApplicationOrInterfaces() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.riccon.rbac..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.riccon.rbac..infra..",
                        "com.riccon.rbac..application..",
                        "com.riccon.rbac..interfaces..");
        rule.check(CLASSES);
    }

    private List<String> otherModuleInternalPackages(String currentModule) {
        List<String> forbidden = new ArrayList<>();
        for (String module : MODULES) {
            if (module.equals(currentModule)) {
                continue;
            }
            for (String layer : List.of("application", "domain", "infra", "interfaces")) {
                forbidden.add("com.riccon.rbac." + module + "." + layer + "..");
            }
        }
        return forbidden;
    }
}
