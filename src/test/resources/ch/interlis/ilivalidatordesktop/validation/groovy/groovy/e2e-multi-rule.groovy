// E2E-Test: Mehrere Regeln in einer Datei.
//
// Erwartetes Ergebnis:
//   - valid.xtf: 0 Fehler (Titel und Identifier gesetzt)
//   - invalid.xtf (ohne Titel): 1 Fehler "Der Titel fehlt."
//   - invalid.xtf (ohne Identifier): 1 Fehler "Der Identifier fehlt."
//
// Testet: Zwei Regeln in einer Datei, beide werden ausgefuhrt.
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
