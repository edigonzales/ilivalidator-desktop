// Gultige Regeldatei mit mehreren Zielklassen uber eine Liste.
// Erwartetes Ergebnis: Kompilierung erfolgreich, Regel mit 2 Zielklassen.
// Testet: on mit List<String>.
def resourceTypes = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries'
]

rules {
    mandatory('identifier-present') {
        on resourceTypes
        message 'Der Identifier fehlt.'
        check { self -> self.text('identifier') != null }
    }
}
