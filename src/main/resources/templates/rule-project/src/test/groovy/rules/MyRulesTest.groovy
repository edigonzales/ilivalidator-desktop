package rules

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

import java.nio.file.Path

class MyRulesTest {

    @Test
    void 'rules compile successfully'() {
        def compiler = new GroovyRuleCompiler()
        def ruleFile = Path.of('src/main/groovy/rules/MyRules.groovy')
        
        RuleCompilationResult result = compiler.compile(ruleFile)
        
        assertTrue(result.success(), 
            "Compilation failed: " + result.diagnostics())
        assertTrue(result.ruleSet().isPresent())
        assertEquals(1, result.ruleSet().get().size())
    }
}
