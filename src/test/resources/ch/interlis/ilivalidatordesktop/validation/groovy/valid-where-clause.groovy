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
