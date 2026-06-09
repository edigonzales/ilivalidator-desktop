# Fehlerbehebung (Troubleshooting)

Haufige Probleme und ihre Losungen bei der Arbeit mit Groovy-Prufregeln.

---

## Kompilierfehler

### "Target class not found: Model.Topic.Class"

Die angegebene INTERLIS-Klasse existiert nicht im Modell.

**Losung:**
- Uberprufen Sie die Schreibweise (Gross-/Kleinschreibung!)
- Der Name muss dem voll qualifizierten INTERLIS-Namen entsprechen:
  `Model.Topic.Class` (nicht nur `Class`)
- Prufen Sie, ob das richtige Modell geladen ist

### "Rule id is required"

Eine Regel-Definition hat keine ID.

```groovy
// FALSCH:
mandatory('') { ... }

// RICHTIG:
mandatory('my-rule-id') { ... }
```

### "At least one target class is required via 'on'"

Die `on`-Deklaration fehlt:

```groovy
// FALSCH:
mandatory('test') {
    message 'Fehler'
    check { self -> true }
}

// RICHTIG:
mandatory('test') {
    on 'Example.Topic.Dataset'
    message 'Fehler'
    check { self -> true }
}
```

### "message is required"

Die `message`-Deklaration fehlt:

```groovy
// FALSCH:
mandatory('test') {
    on 'Example.Topic.Dataset'
    check { self -> true }
}
```

### "check is required"

Der `check`-Block fehlt:

```groovy
// FALSCH:
mandatory('test') {
    on 'Example.Topic.Dataset'
    message 'Fehler'
}
```

### "Duplicate rule id"

Die gleiche Regel-ID wurde mehrfach verwendet – entweder innerhalb einer
Datei oder uber mehrere Dateien hinweg.

**Losung:** Jede Regel-ID muss eindeutig sein. Verwenden Sie prazise,
deskriptive IDs wie `catalog-title-present` statt `test`.

---

## Groovy-Syntaxfehler

### "unexpected token"

Syntaxfehler im Groovy-Code. Die Fehlermeldung enthalt Datei und Zeilennummer.

**Haufige Ursachen:**
- Fehlende geschweifte Klammer `{` oder `}`
- Fehlendes Komma in Listen
- Falsche Anfuhrungszeichen

### "No signature of method"

Eine Methode wird aufgerufen, die nicht existiert.

```groovy
// FALSCH:
self.getTitle()  // IliObject hat kein getTitle()

// RICHTIG:
self.text('title')
```

---

## Laufzeitfehler

### "Attribute 'xyz' is not a valid number"

Das Attribut enthalt keinen numerischen Wert.

```groovy
// FALSCH (wenn 'name' ein Textfeld ist):
check { self -> self.number('name') > 0 }

// RICHTIG:
check { self -> self.number('count') > 0 }
```

### "Attribute 'xyz' is not a valid date"

Das Attribut enthalt kein gultiges Datum (ISO-Format).

### NullPointerException in Regel

Greift auf ein nicht definiertes Attribut zu, ohne auf `null` zu prufen.

```groovy
// FALSCH:
check { self -> self.text('title').length() >= 5 }

// RICHTIG:
check { self ->
    def title = self.text('title')
    title == null || title.length() >= 5
}
```

### Worker-Prozess Timeout

Der Worker-Prozess wurde wegen Uberschreitung der Zeitbegrenzung beendet.

**Losung:**
- Timeout in den Einstellungen erhohen
- Regel auf Effizienz prufen (z.B. `unique()` statt `count()` mit Predicate)
- Bei grossen Datenmengen: Worker-Modus mit mehr Heap verwenden

---

## GUI-Probleme

### "Validierung lauft bereits"

Es kann nur eine Validierung gleichzeitig ausgefuhrt werden.

**Losung:** Warten Sie, bis die laufende Validierung abgeschlossen ist,
oder brechen Sie sie ab (Button **Abbrechen**).

### Regeldatei wird nicht gefunden

Wenn eine Regeldatei verschoben oder geloscht wurde, erscheint eine Warnung.

**Losung:** Entfernen Sie die Datei aus der Liste und fugen Sie sie
am neuen Speicherort erneut hinzu.

---

## Allgemeine Tipps

1. **Regel schrittweise aufbauen:** Zuerst eine einfache Regel ohne `where`,
   dann schrittweise erweitern
2. **`prufen` vor `validieren`:** Den Button **Prufen** nutzen, um die
   Regeldatei ohne Datenvalidierung zu testen
3. **Generiertes Modell inspizieren:** Bei unerwarteten Ergebnissen das
   generierte INTERLIS-Modell anzeigen lassen
4. **Log-Level erhohen:** In den Expertenoptionen `--verbose` oder `--trace`
   aktivieren fur detailliertere Ausgaben
