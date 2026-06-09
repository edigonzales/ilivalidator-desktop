// Ungultige Regeldatei: keine Zielklasse via 'on'.
// Erwartetes Ergebnis: Fehler "at least one target class is required".
// Testet: Validierung, dass 'on' erforderlich ist.
rules {
    mandatory('test') {
        message 'Test message'
        check { self -> true }
    }
}
