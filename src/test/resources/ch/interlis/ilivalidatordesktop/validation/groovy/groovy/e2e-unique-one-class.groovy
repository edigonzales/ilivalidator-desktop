rules {
    mandatory('identifier-unique') {
        on 'Catalog.Topic.Dataset'
        message 'Der Identifier ist nicht eindeutig.'

        check { self, ctx ->
            def identifier = self.text('identifier')
            identifier == null ||
                ctx.unique(['Catalog.Topic.Dataset'], 'identifier', identifier)
        }
    }
}
