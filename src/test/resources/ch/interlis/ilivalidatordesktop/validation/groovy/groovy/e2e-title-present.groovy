// E2E-Test: Titel-Pflicht (einfachste Regel).
//
// Erwartetes Ergebnis:
//   - valid.xtf: 0 Fehler (Titel ist gesetzt)
//   - invalid.xtf: 1 Fehler "Der Titel fehlt."
//
// Dies ist die Einstiegsregel fur neue Benutzer – demonstriert das
// minimale DSL-Konstrukt: on, message, check mit self.text().
//
// Siehe Quickstart: docs/groovy-validation/quickstart.md
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }
}
