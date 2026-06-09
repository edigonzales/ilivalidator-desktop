// Ungultige Regeldatei: kein 'check'-Block.
// Erwartetes Ergebnis: Fehler "check is required".
// Testet: Validierung, dass 'check' erforderlich ist.
rules {
    mandatory('test') {
        on 'Example.Topic.Dataset'
        message 'Test message'
    }
}
