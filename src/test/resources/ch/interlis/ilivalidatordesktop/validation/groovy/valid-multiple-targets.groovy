def resources = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries'
]

rules {
    mandatory('identifier-present') {
        on resources
        message 'The identifier is required.'
        check { self -> self.text('identifier') != null }
    }
}
