# Objekt-API (`IliObject`)

Das Interface `IliObject` bietet typisierten, sicheren Zugriff auf die Attribute
des aktuell gepruften INTERLIS-Objekts. Es ist der `self`-Parameter in
`check`- und `where`-Closures.

---

## Zugriff auf Attribute

### Text-Attribute

```groovy
check { self ->
    // Gibt null zuruck, wenn das Attribut nicht definiert ist
    String title = self.text('title')

    // Optional-Variante
    Optional<String> optTitle = self.optionalText('title')
}
```

### Numerische Attribute

```groovy
check { self ->
    BigDecimal min = self.number('minimum')
    BigDecimal max = self.number('maximum')

    // Gibt null zuruck, wenn nicht definiert
    // Wirft IllegalArgumentException bei nicht-numerischem Wert
    min == null || max == null || min.compareTo(max) <= 0
}
```

### Boolean-Attribute

```groovy
check { self ->
    Boolean active = self.bool('isActive')
    // Gibt null zuruck, wenn nicht definiert
    // Wirft IllegalArgumentException bei Werten ungleich true/false
    active == null || active
}
```

### Enum-Attribute

```groovy
check { self ->
    String status = self.enumValue('status')
    // Identisch zu self.text(), dient der Lesbarkeit
    status == 'published'
}
```

### Datums-Attribute

```groovy
check { self ->
    LocalDate date = self.date('publicationDate')
    LocalDateTime timestamp = self.dateTime('lastModified')

    // Gibt null zuruck, wenn nicht definiert
    // Wirft IllegalArgumentException bei ungultigem Datumsformat
    date == null || date.isAfter(LocalDate.of(2020, 1, 1))
}
```

---

## Strukturen

### Einzelne Struktur

```groovy
check { self ->
    IliObject contact = self.struct('contactPoint')
    // Gibt null zuruck, wenn nicht definiert
    contact != null && contact.text('email') != null
}
```

### Struktur-Listen

```groovy
check { self ->
    self.structures('distributions').every { dist ->
        dist.text('downloadUrl') != null
    }
}
```

---

## Referenzen

```groovy
check { self ->
    IliReference ref = self.reference('municipality')
    // ref.targetOid() – OID des referenzierten Objekts
    // ref.targetBasketOid() – Basket-OID (null fur interne Referenzen)
    // ref.isExternal() – true wenn extern
}
```

---

## Metadaten

### TID und Object-Tag

```groovy
check { self ->
    String oid = self.tid()         // Technischer Identifier
    String tag = self.objectTag()   // INTERLIS-Klassenname (z.B. "Dataset")
}
```

### Attribut-Prufung

```groovy
check { self ->
    if (!self.isDefined('title')) {
        return false  // Attribut nicht vorhanden
    }

    int count = self.valueCount('distributions')
    // Anzahl Werte des Attributs
}
```

---

## Raw-Zugriff und Unwrap

Fur fortgeschrittene Anwendungsfalle:

```groovy
check { self ->
    Object raw = self.raw('someAttribute')

    // Direkter Zugriff auf das IomObject (nur wenn notig)
    IomObject iom = self.unwrap()
}
```

---

## Null-Semantik

| Methode | Bei undefiniertem Attribut | Bei falschem Typ |
|---------|---------------------------|------------------|
| `text()` | `null` | — (immer String) |
| `optionalText()` | `Optional.empty()` | — |
| `number()` | `null` | `IllegalArgumentException` |
| `bool()` | `null` | `IllegalArgumentException` |
| `enumValue()` | `null` | — |
| `date()` | `null` | `IllegalArgumentException` |
| `dateTime()` | `null` | `IllegalArgumentException` |
| `struct()` | `null` | — |
| `structures()` | leere Liste | — |

---

## Typische Muster

### Pflichtfeld

```groovy
check { self -> self.text('title') != null }
```

### Textlange

```groovy
check { self ->
    def title = self.text('title')
    title == null || title.trim().length() >= 5
}
```

### Wertevergleich

```groovy
check { self ->
    def min = self.number('minimum')
    def max = self.number('maximum')
    min == null || max == null || min <= max
}
```

### Bedingte Pflicht

```groovy
where { self -> self.enumValue('status') == 'published' }
check { self -> self.date('publicationDate') != null }
```
