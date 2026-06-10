package nl.hu.s3.alertbot.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Layer architecture")
class LayerDependencyTest {

    private static JavaClasses classes;

    @BeforeAll
    static void setup() {
        classes = new ClassFileImporter().importPackages("nl.hu.s3.alertbot");
    }

    @Test
    @DisplayName("domain layer is pure — no application, data, presentation, or external SDK dependencies")
    void domainIsPure() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "..application..",
                "..data..",
                "..presentation..",
                "org.springframework..",
                "net.dv8tion..",
                "com.fasterxml.jackson.."
            );

        rule.check(classes);
    }

    @Test
    @DisplayName("application layer does not depend on presentation layer")
    void applicationDoesNotDependOnPresentation() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("..application..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..presentation..");

        rule.check(classes);
    }

    @Test
    @DisplayName("data layer does not depend on presentation layer")
    void dataDoesNotDependOnPresentation() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("..data..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..presentation..");

        rule.check(classes);
    }

    @Test
    @DisplayName("services use @Transactional or TransactionTemplate")
    void servicesAreTransactional() {
        ArchRule rule = classes()
            .that().resideInAnyPackage("..application..")
            .and().areAnnotatedWith(org.springframework.stereotype.Service.class)
            .should()
            .beAnnotatedWith(org.springframework.transaction.annotation.Transactional.class)
            .orShould()
            .dependOnClassesThat()
            .areAssignableTo(org.springframework.transaction.support.TransactionTemplate.class)
            .allowEmptyShould(true);

        rule.check(classes);
    }

    @Test
    @DisplayName("domain layer does not import Discord or AI SDKs")
    void domainHasNoInfraSdks() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "net.dv8tion..",
                "com.openai..",
                "com.theokanning.openai..",
                "okhttp3.."
            );

        rule.check(classes);
    }

    @Test
    @DisplayName("presentation layer depends only on application layer, not domain directly")
    void presentationDoesNotSkipApplication() {
        ArchRule rule = noClasses()
            .that().resideInAnyPackage("..presentation..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..domain..")
            .allowEmptyShould(true);

        rule.check(classes);
    }
}
