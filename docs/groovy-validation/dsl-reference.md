# DSL-Referenz für Groovy-Prüfregeln

Vollstandige Referenz der Groovy-DSL zur Definition zusätzlicher Prüfregeln
in `ilivalidator-desktop`.

---

## Grundstruktur

Jede Regeldatei ist eine gültige `.groovy`-Datei mit folgender Grundstruktur:

```groovy
rules {
    ruleType('rule-id') {
        on 'Model.Topic.Class'
        message 'Fehlermeldung'
        check { self -> /* Prädikat */ }
    }
}
```

---

## `rules { }`

Die `rules`-Methode ist der Einstiegspunkt. Innerhalb des Blocks werden einzelne
Regeln definiert. Die Methode wird von der Script-Base-Klasse
`ValidationRuleScript` bereitgestellt.

Mehrere Regeln werden durch mehrere Aufrufe innerhalb des `rules`-Blocks definiert:

```groovy
rules {
    mandatory('rule-1') { /* ... */ }
    mandatory('rule-2') { /* ... */ }
    warning('rule-3') { /* ... */ }
}
```

---

## Regeltypen

### `mandatory(id, closure)`

Definiert eine zwingende Regel (Severity `ERROR`). Bei Verletzung schlagt die
Validierung fehl.

```groovy
mandatory('title-present') {
    on 'Example.Topic.Dataset'
    message 'Der Titel fehlt.'
    check { self -> self.text('title') != null }
}
```

### `warning(id, closure)`

Definiert eine Warnungs-Regel (Severity `WARNING`). Bei Verletzung wird eine
Warnung ausgegeben, die Validierung gilt aber als erfolgreich.

```groovy
warning('contact-recommended') {
    on 'Example.Topic.Dataset'
    message 'Eine Kontaktstelle wird empfohlen.'
    check { self -> self.text('contactPoint') != null }
}
```

---

## Regel-ID

Die Regel-ID ist ein eindeutiger Bezeichner innerhalb des Regelsets.
Erlaubte Zeichen: `[a-zA-Z][a-zA-Z0-9_.-]*`

```groovy
mandatory('title-present') { }      // OK
mandatory('dataset.identifier') { } // OK
mandatory('') { }                   // FEHLER
mandatory('123-invalid') { }        // FEHLER (beginnt mit Ziffer)
```

---

## Innerhalb einer Regel

### `on(String)` / `on(List<String>)` / `on(String...)`

Legt fest, auf welche INTERLIS-Klasse(n) die Regel angewendet wird.

Der String muss der voll qualifizierte INTERLIS-Name sein:
`Model.Topic.Class`.

```groovy
// Eine Klasse
on 'Catalog.Topic.Dataset'

// Mehrere Klassen uber eine Liste
on ['Catalog.Topic.Dataset', 'Catalog.Topic.DatasetSeries']

// Mehrere Klassen uber varargs
on 'Catalog.Topic.Dataset', 'Catalog.Topic.DatasetSeries'
```

### `message(String)`

Die Fehler- oder Warnungsmeldung, die bei Regelverletzung ausgegeben wird.

Kann Platzhalter enthalten, die mit Attributwerten des aktuellen Objekts
interpoliert werden:

```groovy
message 'Der Identifier {identifier} ist nicht eindeutig.'
```

### `where(Closure)` (optional)

Eine optionale Filter-Bedingung. Die Regel wird nur fur Objekte ausgefuhrt,
bei denen `where` `true` zuruckgibt. Liefert `where` `false`, wird die Regel
ubersprungen (gilt als bestanden).

```groovy
where { self ->
    self.enumValue('status') == 'published'
}
```

### `check(Closure)` (erforderlich)

Die eigentliche Pruflogik. Muss `true` zuruckgeben, wenn das Objekt die Regel
erfullt, und `false`, wenn eine Verletzung vorliegt.

Die Closure kann einen oder zwei Parameter haben:

```groovy
// Nur das aktuelle Objekt
check { self -> self.text('title') != null }

// Das aktuelle Objekt und der Validierungskontext
check { self, ctx ->
    ctx.exists('Reference.Topic.Municipality', 'id', self.text('municipalityId'))
}
```

---

## Vollstandiges Beispiel

```groovy
rules {
    mandatory('dataset-title-present') {
        on 'Catalog.Topic.Dataset'
        message 'Der Titel des Datensatzes fehlt.'
        check { self -> self.text('title') != null }
    }

    mandatory('dataset-publisher-date') {
        on 'Catalog.Topic.Dataset'
        message 'Publizierte Datensatze benotigen ein Publikationsdatum.'

        where { self ->
            self.enumValue('status') == 'published'
        }

        check { self ->
            self.date('publicationDate') != null
        }
    }

    warning('dataset-description-recommended') {
        on 'Catalog.Topic.Dataset'
        message 'Eine Beschreibung wird empfohlen.'
        check { self -> self.text('description') != null }
    }
}
```

---

## Hilfsmethoden und Importe

Normales Groovy ist innerhalb der Regeldatei erlaubt:

```groovy
boolean blank(String value) {
    value == null || value.trim().isEmpty()
}

rules {
    mandatory('title-present') {
        on 'Catalog.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> !blank(self.text('title')) }
    }
}
```

---

## Fehlerbehandlung

### Kompilierfehler

Syntaxfehler in der `.groovy`-Datei werden vor der Validierung gemeldet.
Die Fehlermeldung enthalt Datei und Zeilennummer.

### DSL-Validierungsfehler

Folgende Bedingungen werden vor der Ausfuhrung gepruft:

- Regel-ID darf nicht leer sein
- Mindestens eine Zielklasse via `on`
- Eine nicht-leere `message`
- Ein `check`-Block

### Laufzeitfehler

Ausnahmen innerhalb von `check` oder `where` werden als technische Fehler
protokolliert. Die Regel wird dann als nicht auswertbar markiert.
