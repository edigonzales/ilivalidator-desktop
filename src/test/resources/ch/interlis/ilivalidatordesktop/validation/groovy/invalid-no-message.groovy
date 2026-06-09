// Ungultige Regeldatei: keine 'message'.
// Erwartetes Ergebnis: Fehler "message is required".
// Testet: Validierung, dass 'message' erforderlich ist.
rules {
    mandatory('test') {
        on 'Example.Topic.Dataset'
        check { self -> true }
    }
}
