// Ungultige Regeldatei: doppelte Regel-ID.
// Erwartetes Ergebnis: Fehler "Duplicate rule id".
// Testet: ID-Eindeutigkeitsvalidierung.
rules {
    mandatory('my-rule') {
        on 'Example.Topic.Dataset'
        message 'Die erste Regel.'
        check { self -> true }
    }

    mandatory('my-rule') {
        on 'Example.Topic.Dataset'
        message 'Die zweite Regel mit gleicher ID.'
        check { self -> true }
    }
}
