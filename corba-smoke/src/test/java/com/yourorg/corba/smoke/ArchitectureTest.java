package com.yourorg.corba.smoke;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture tests to enforce CORBA isolation.
 * 
 * Critical: business-core must NEVER import CORBA types.
 */
class ArchitectureTest {
    
    @Test
    void businessCoreShouldNotDependOnCorba() {
        JavaClasses importedClasses = new ClassFileImporter()
            .importPackages("com.yourorg.business");
        
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.yourorg.business..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.omg..",
                "com.att.corba..",
                "org.jacorb..",
                "com.iona.."
            )
            .because("Business layer must remain CORBA-free");
        
        rule.check(importedClasses);
    }
    
    @Test
    void businessCoreShouldNotDependOnCorbaAdapter() {
        JavaClasses importedClasses = new ClassFileImporter()
            .importPackages("com.yourorg.business");
        
        ArchRule rule = noClasses()
            .that().resideInAPackage("com.yourorg.business..")
            .should().dependOnClassesThat().resideInAPackage("com.yourorg.corba..")
            .because("Business layer should not directly depend on CORBA adapter/server");
        
        rule.check(importedClasses);
    }
}
