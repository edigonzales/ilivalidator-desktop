def resources = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries',
    'Catalog.Topic.DatasetIssue'
]

rules {
    mandatory('resource-identifier-unique') {
        on resources
        message 'Der Identifier ist in den Ressourcen nicht eindeutig.'

        check { self, ctx ->
            def identifier = self.text('identifier')
            identifier == null ||
                ctx.unique(resources, 'identifier', identifier)
        }
    }
}
