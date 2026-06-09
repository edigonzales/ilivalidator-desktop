// E2E-Test: Bedingte Regel mit where-Filter.
//
// Erwartetes Ergebnis:
//   - Dataset mit status=published ohne publicationDate: 1 Fehler
//   - Dataset mit status=draft ohne publicationDate: 0 Fehler (where=false → ubersprungen)
//   - Dataset mit status=published mit publicationDate: 0 Fehler
//
// Testet: where-Klausel schrankt Regel ein, check nur fur publizierte Datensatze.
// Die Regel wird fur nicht-publizierte Datensatze ubersprungen (gilt als bestanden).
rules {
    mandatory('publication-date-required') {
        on 'Example.Topic.Dataset'
        message 'Publizierte Datensaetze brauchen ein Publikationsdatum.'

        where { self ->
            self.enumValue('status') == 'published'
        }

        check { self ->
            self.date('publicationDate') != null
        }
    }
}
