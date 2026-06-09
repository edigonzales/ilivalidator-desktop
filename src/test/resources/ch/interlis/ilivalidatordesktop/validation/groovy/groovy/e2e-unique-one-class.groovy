// E2E-Test: Eindeutigkeit innerhalb einer Klasse.
//
// Erwartetes Ergebnis:
//   - valid.xtf (jeder Dataset hat eigene ID): 0 Fehler
//   - invalid.xtf (zwei Datasets mit gleichem identifier): 1 Fehler
//
// Testet: ctx.unique() fur eine Klasse mit Attribut-Index.
// Nutzt den Attribut-Index des PooledValidationContext fur O(1)-Lookup.
//
// Siehe: docs/groovy-validation/context-api.md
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
