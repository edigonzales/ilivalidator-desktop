// Gultige Regeldatei mit mehreren mandatory-Regeln.
// Erwartetes Ergebnis: Kompilierung erfolgreich, RuleSet mit 2 Regeln.
// Testet: mehrere Regeln in einer Datei.
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }

    mandatory('identifier-present') {
        on 'Example.Topic.Dataset'
        message 'Der Identifier fehlt.'
        check { self -> self.text('identifier') != null }
    }
}
