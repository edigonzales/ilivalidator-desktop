// Gultige Regeldatei mit einer einzelnen mandatory-Regel.
// Erwartetes Ergebnis: Kompilierung erfolgreich, RuleSet mit 1 Regel.
// Regel-ID: title-present
// Zielklasse: Example.Topic.Dataset
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'The title is required.'
        check { self -> true }
    }
}
