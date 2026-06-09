// Gultige Regeldatei mit warning-Severity (statt mandatory/ERROR).
// Erwartetes Ergebnis: Kompilierung erfolgreich, Regel mit WARNING-Severity.
// Testet: warning()-Regeltyp.
rules {
    warning('contact-recommended') {
        on 'Catalog.Topic.Dataset'
        message 'A contact point is recommended.'
        check { self -> self.text('contactPoint') != null }
    }
}
