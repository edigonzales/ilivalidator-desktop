# Performance: Grosse Datenmengen und Indizes

---

## Indexbasierte Abfragen

Die Produktionsimplementierung `PooledValidationContext` baut beim ersten
Zugriff automatisch Indizes auf:

| Index | Aufbau | Verwendung |
|-------|--------|------------|
| **Klassen-Index** | O(n) beim ersten Zugriff | `objects()`, `count()`, `findAll()` |
| **TID-Index** | O(n) | `findByTid()` – O(1) |
| **Attribut-Index** | O(n * a) | `unique()`, attribut-basiertes `exists()` – O(1) |

Wobei `n` = Anzahl Objekte, `a` = Anzahl Attribute pro Objekt.

---

## Empfehlungen fur performante Regeln

### Eindeutigkeitsprufungen

**Gut:**
```groovy
// Nutzt den Attribut-Index, O(1)
check { self, ctx ->
    def id = self.text('identifier')
    id == null || ctx.unique(['Catalog.Topic.Dataset'], 'identifier', id)
}
```

**Schlecht:**
```groovy
// Linearer Scan, O(n) pro Objekt → O(n²) insgesamt!
check { self, ctx ->
    def id = self.text('identifier')
    ctx.count('Catalog.Topic.Dataset') { obj ->
        obj.text('identifier') == id
    } <= 1
}
```

### Existenzprufungen

**Gut (attribut-basiert, nutzt Index):**
```groovy
check { self, ctx ->
    ctx.exists('Reference.Topic.Municipality', 'identifier',
               self.text('municipalityId'))
}
```

**Akzeptabel (Predicate, linearer Scan):**
```groovy
check { self, ctx ->
    ctx.exists('Reference.Topic.Municipality') { obj ->
        obj.text('identifier') == self.text('municipalityId')
    }
}
```

Der attribut-basierte `exists()` verwendet den Index und ist bei grossen
Datenmengen deutlich schneller.

---

## `where`-Filter

`where` wird **pro Objekt** aufgerufen. Vermeiden Sie teure Operationen:

```groovy
// Gut: Einfacher Zugriff auf das aktuelle Objekt
where { self -> self.enumValue('status') == 'published' }

// Schlecht: Scan uber alle Objekte im where-Filter
where { self, ctx ->
    ctx.count('Catalog.Topic.Dataset') { it.text('id') == self.text('refId') } > 0
}
```

---

## Worker-Modus

Bei sehr grossen Datenmengen oder rechenintensiven Regeln:

- **Mehr Heap:** In den Einstellungen den Worker-Heap erhohen
  (Standard: 2048 MB)
- **GC-Algorithmus:** G1 (Standard) fur ausgewogene Performance,
  ZGC fur niedrige Latenz, Parallel fur maximalen Durchsatz

---

## Benchmark-Grossenordnungen

Richtwerte fur eine Eindeutigkeitsprufung mit `unique()`:

| Objekte | Index-Aufbau | `unique()` pro Objekt | Gesamt |
|---------|-------------|----------------------|--------|
| 1 000 | < 10 ms | < 1 ms | < 1 s |
| 10 000 | ~50 ms | < 1 ms | ~2 s |
| 100 000 | ~500 ms | < 1 ms | ~15 s |

Bei O(n²)-Implementierung (naiver Scan) wurde 100 000 Objekte mehrere
Minuten dauern.

---

## Metriken

Der `ValidationContext` stellt Metriken zur Verfugung:

```groovy
check { self, ctx ->
    Map<String, Object> m = ctx.metrics()
    // m.totalObjects – Anzahl indexierter Objekte
    // m.indexedClasses – Anzahl indexierter Klassen
    // m.buildTimeNanos – Index-Aufbauzeit
    // m.queryCount – Anzahl Abfragen
    // m.indexLookupCount – Anzahl Index-Lookups
    // m.ruleInvocations – Anzahl Regelaufrufe pro ID
}
```

Diese Metriken sind im Roh-Log der Validierung sichtbar.

---

## Speicher

- Der Index belegt zusatzlichen Speicher: ca. 200-500 Byte pro Objekt
  (Objekt-Wrapper, Map-Entries, etc.)
- Bei 100 000 Objekten: ca. 20-50 MB zusatzlicher Speicher
- Der Index wird nach dem Validierungslauf freigegeben (`close()`)
