# Validation Context API

Das `ValidationContext`-Interface bietet kontrollierte Abfragen uber andere Objekte
im Datenpool. Es ist der optionale zweite Parameter (`ctx`) in `check`- und
`where`-Closures.

---

## Grundlagen

```groovy
check { self, ctx ->
    // ctx bietet zugriff auf alle Objekte der Validierung
}
```

Der Kontext gehort zu genau einem Validierungslauf. Er wird automatisch von der
Engine erstellt und nach dem Lauf freigegeben. **Nicht** uber den Lauf hinaus
referenzieren.

---

## Objekte abfragen

### Alle Objekte einer Klasse

```groovy
check { self, ctx ->
    for (IliObject obj : ctx.objects('Catalog.Topic.Dataset')) {
        // Iteration uber alle Datasets
    }
}
```

### Anzahl Objekte

```groovy
check { self, ctx ->
    long total = ctx.count('Catalog.Topic.Dataset')
    // Anzahl Datasets insgesamt
}
```

### Gefilterte Anzahl

```groovy
check { self, ctx ->
    long published = ctx.count('Catalog.Topic.Dataset') { obj ->
        obj.enumValue('status') == 'published'
    }
}
```

---

## Existenzprufungen

### Mit Predicate

```groovy
check { self, ctx ->
    boolean hasPublished = ctx.exists('Catalog.Topic.Dataset') { obj ->
        obj.enumValue('status') == 'published'
    }
}
```

### Mit Attribut/Wert (Convenience)

```groovy
check { self, ctx ->
    // Pruft: existiert ein Objekt der Klasse Municipality
    //        mit Attribut 'identifier' == self.text('municipalityId')?
    ctx.exists('Reference.Topic.Municipality', 'identifier',
               self.text('municipalityId'))
}
```

### Alle passenden Objekte finden

```groovy
check { self, ctx ->
    List<IliObject> results = ctx.findAll('Catalog.Topic.Dataset') { obj ->
        obj.text('theme') == self.text('theme')
    }
    results.size() <= 1  // Eindeutigkeitsprufung
}
```

---

## Eindeutigkeitsprufung (`unique`)

Die `unique`-Methode pruft, ob ein Attributwert innerhalb einer oder mehrerer
Klassen hochstens einmal vorkommt.

```groovy
check { self, ctx ->
    def identifier = self.text('identifier')
    identifier == null || ctx.unique(
        ['Catalog.Topic.Dataset'],
        'identifier',
        identifier
    )
}
```

**Wichtig:** `null`-Werte gelten immer als eindeutig (die Prufung wird
ubersprungen).

### Eindeutigkeit uber mehrere Klassen

```groovy
def resourceTypes = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries',
    'Catalog.Topic.DatasetIssue'
]

check { self, ctx ->
    def identifier = self.text('identifier')
    identifier == null || ctx.unique(resourceTypes, 'identifier', identifier)
}
```

---

## Objekt per TID finden

```groovy
check { self, ctx ->
    Optional<IliObject> obj = ctx.findByTid('oid-12345')
    obj.ifPresent { found ->
        // Zugriff auf das gefundene Objekt
    }
}
```

---

## Parameter

Parameter werden auf Datei-Ebene definiert und konnen im Kontext abgefragt werden:

```groovy
// In der Regeldatei (zukünftige Funktion):
parameter 'minimumTitleLength', type: Integer, defaultValue: 5

check { self, ctx ->
    def title = self.text('title')
    int minLen = (Integer) ctx.parameter('minimumTitleLength')
    title == null || title.length() >= minLen
}
```

---

## Performance

### Index-basierte Abfragen

Die `PooledValidationContext`-Implementierung (Produktion) baut beim ersten
Zugriff interne Indizes auf:

- **Klassen-Index**: scoped class name → Liste von Objekten
- **TID-Index**: TID → Objekt
- **Attribut-Index**: Attributname → Wert → Liste von Objekten

Abfragen wie `unique()` und attribut-basiertes `exists()` nutzen den
Attribut-Index fur O(1)-Lookups.

### InMemoryValidationContext

Fur Tests steht `InMemoryValidationContext` zur Verfugung, der lineare Scans
durchfuhrt. Nur fur kleine Testdaten geeignet.

### Empfehlungen

- `unique()` fur Eindeutigkeitsprufungen bevorzugen (nutzt Index)
- `count()` mit Predicate vermeiden, wenn attribut-basiertes `exists()` genugt
- Kontext nicht in `where`-Closures aufbauen (wird pro Objekt aufgerufen)

---

## Metriken

```groovy
check { self, ctx ->
    // Map mit Engine-Metriken:
    // - totalObjects, indexedClasses, buildTimeNanos
    // - queryCount, indexLookupCount, ruleInvocations
    Map<String, Object> metrics = ctx.metrics()
}
```

---

## Vollstandiges Beispiel: Eindeutigkeit + Existenz

```groovy
def resourceTypes = ['Catalog.Topic.Dataset', 'Catalog.Topic.DatasetSeries']

rules {
    mandatory('resource-identifier-unique') {
        on resourceTypes
        message 'Der Identifier {identifier} ist nicht eindeutig.'

        check { self, ctx ->
            def identifier = self.text('identifier')
            identifier == null ||
                ctx.unique(resourceTypes, 'identifier', identifier)
        }
    }

    mandatory('municipality-exists') {
        on 'Buildings.Topic.Building'
        message 'Die Gemeinde {municipalityId} existiert nicht.'

        check { self, ctx ->
            def id = self.text('municipalityId')
            id == null || ctx.exists(
                'Reference.Topic.Municipality',
                'identifier',
                id
            )
        }
    }
}
```
