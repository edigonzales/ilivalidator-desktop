// Ungultige Regeldatei: Groovy-Syntaxfehler (fehlende Regel-ID).
// Erwartetes Ergebnis: SYNTAX_ERROR-Diagnose.
// Testet: Behandlung von Syntaxfehlern durch den GroovyRuleCompiler.
rules {
    mandatory {  // missing rule id
        on 'Example.Topic.Dataset'
        message 'Test'
        check { self -> true }
    }
}
