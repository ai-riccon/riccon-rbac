package com.riccon.rbac.role;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * 角色模块 ArchUnit 边界测试：仅依赖其他模块 api 包、分层单向依赖、领域层不依赖框架与外层。
 */
class RoleModuleBoundaryArchTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.riccon.rbac");

    @Test
    @Tag("AC-ROLE-01-01")
    void roleOnlyDependsOnOtherModuleApiPackages() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.role..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.riccon.rbac.auth.application..",
                        "com.riccon.rbac.auth.domain..",
                        "com.riccon.rbac.auth.infra..",
                        "com.riccon.rbac.auth.interfaces..",
                        "com.riccon.rbac.menu.application..",
                        "com.riccon.rbac.menu.domain..",
                        "com.riccon.rbac.menu.infra..",
                        "com.riccon.rbac.menu.interfaces..",
                        "com.riccon.rbac.user.application..",
                        "com.riccon.rbac.user.domain..",
                        "com.riccon.rbac.user.infra..",
                        "com.riccon.rbac.user.interfaces..",
                        "com.riccon.rbac.dept.application..",
                        "com.riccon.rbac.dept.domain..",
                        "com.riccon.rbac.dept.infra..",
                        "com.riccon.rbac.dept.interfaces..",
                        "com.riccon.rbac.audit.application..",
                        "com.riccon.rbac.audit.domain..",
                        "com.riccon.rbac.audit.infra..",
                        "com.riccon.rbac.audit.interfaces..");
        rule.check(CLASSES);
    }

    @Test
    @Tag("AC-ROLE-01-01")
    void roleDomainDoesNotDependOnFrameworksOrOuterLayers() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.role.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.riccon.rbac.role.application..",
                        "com.riccon.rbac.role.infra..",
                        "com.riccon.rbac.role.interfaces..",
                        "com.riccon.rbac.role.api..",
                        "org.springframework..",
                        "org.apache.ibatis..",
                        "tools.jackson..");
        rule.check(CLASSES);
    }

    @Test
    @Tag("AC-ROLE-01-01")
    void roleLayerDependenciesFollowInwardDirection() {
        ArchRule applicationRule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.role.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.riccon.rbac.role.infra..",
                        "com.riccon.rbac.role.interfaces..");
        ArchRule interfacesRule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.role.interfaces..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.riccon.rbac.role.infra..",
                        "com.riccon.rbac.role.domain..");
        ArchRule infraRule = noClasses()
                .that().resideInAPackage("com.riccon.rbac.role.infra..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.riccon.rbac.role.application..",
                        "com.riccon.rbac.role.interfaces..");
        applicationRule.check(CLASSES);
        interfacesRule.check(CLASSES);
        infraRule.check(CLASSES);
    }
}
