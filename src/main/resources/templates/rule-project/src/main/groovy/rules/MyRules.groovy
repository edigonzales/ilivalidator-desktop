// Beispiel-Regeldatei fur ein neues Groovy-Prufregelprojekt.
//
// Diese Datei demonstriert die grundlegende DSL-Struktur:
//   rules { }                – Einstiegspunkt fur Regeln
//   mandatory('id') { ... }  – Zwingende Regel (ERROR)
//   warning('id') { ... }    – Warnungs-Regel (WARNING)
//   on 'Model.Topic.Class'   – Zielklasse(n) der Regel
//   message '...'            – Fehler-/Warnmeldung
//   check { self -> ... }    – Pruflogik (self = IliObject)
//
// Weitere Informationen: https://codeberg.org/edigonzales/ilivalidator-desktop
// DSL-Referenz: docs/groovy-validation/dsl-reference.md

rules {
    // Beispiel: Titel muss definiert sein
    mandatory('title-present') {
        on 'ExampleModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { self ->
            self.text('title') != null
        }
    }

    // Beispiel: Identifier wird empfohlen (Warnung)
    warning('identifier-recommended') {
        on 'ExampleModel.Topic.Dataset'
        message 'Ein Identifier wird empfohlen.'

        check { self ->
            self.text('identifier') != null
        }
    }
}
