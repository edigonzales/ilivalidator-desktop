// Gultige Regeldatei mit where-Filter.
// Erwartetes Ergebnis: Kompilierung erfolgreich, Regel mit where-Closure.
// Testet: where-Klausel, die die Prufung auf Objekte mit status='published' einschrankt.
rules {
    mandatory('publication-date-required') {
        on 'Catalog.Topic.Dataset'
        message 'Published datasets need a publication date.'

        where { self ->
            self.enumValue('status') == 'published'
        }

        check { self ->
            self.date('publicationDate') != null
        }
    }
}
