// E2E-Test: Eindeutigkeit uber mehrere Klassen.
//
// Erwartetes Ergebnis:
//   - valid.xtf (jede Ressource hat eigene ID): 0 Fehler
//   - invalid.xtf (Dataset und DatasetSeries mit gleichem identifier): 1 Fehler
//
// Testet: ctx.unique() uber mehrere Resource-Klassen (Dataset, DatasetSeries, DatasetIssue).
// Der PooledValidationContext sucht uber alle angegebenen Klassen hinweg.
//
// Siehe: docs/groovy-validation/context-api.md
//        docs/groovy-validation/performance.md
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
