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
