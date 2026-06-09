# Quickstart: In 5 Minuten zur ersten Groovy-Prufregel

Diese Anleitung fuhrt Sie Schritt fur Schritt durch die Erstellung und
Ausfuhrung Ihrer ersten eigenen Prufregel.

---

## Voraussetzungen

- `ilivalidator-desktop` installiert und gestartet
- Ein INTERLIS-Modell und eine Transferdatei (.xtf/.itf) vorhanden
- Grundverstandnis des INTERLIS-Datenmodells (welche Klassen und Attribute
  gepruft werden sollen)

---

## Schritt 1: Regeldatei erstellen

Erstellen Sie eine neue Datei mit der Endung `.groovy`, z.B. `meine-regeln.groovy`:

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }
}
```

**Erklarung:**

| Zeile | Bedeutung |
|-------|-----------|
| `rules { }` | Start des Regelblocks |
| `mandatory('title-present')` | Regeltyp (ERROR) mit ID `title-present` |
| `on 'Example.Topic.Dataset'` | Zielklasse: `Example.Topic.Dataset` |
| `message '...'` | Fehlermeldung bei Verletzung |
| `check { self -> ... }` | Pruflogik: `self.text('title')` greift auf das Attribut `title` zu |

---

## Schritt 2: Transferdatei auswahlen

1. Offnen Sie `ilivalidator-desktop`
2. Wahlen Sie im Bereich **Transferdatei(en)** Ihre `.xtf`- oder `.itf`-Datei aus
3. Optional: Wahlen Sie eine Validierungskonfiguration im Bereich **Profil / Konfiguration**

---

## Schritt 3: Regeldatei auswahlen

1. Klicken Sie im Bereich **Zusatzliche Prufregeln** auf **Verwalten ...**
2. Klicken Sie auf **Hinzufugen**
3. Wahlen Sie Ihre `meine-regeln.groovy`-Datei aus
4. Die Datei erscheint in der Tabelle – stellen Sie sicher, dass sie aktiviert ist (Haken gesetzt)
5. Klicken Sie **Schliessen**

---

## Schritt 4: Validieren

Klicken Sie auf **Validieren**.

Die Anwendung:
1. Kompiliert Ihre Regeldatei
2. Generiert ein zusatzliches INTERLIS-Modell
3. Fuhrt die Validierung mit ilivalidator aus
4. Zeigt das Ergebnis an

---

## Erwartetes Ergebnis

Wenn ein Datensatz in Ihrer Transferdatei keinen Titel hat, sehen Sie:

```
✕ Validierung fehlgeschlagen
  1 Fehler | Dauer: 3.2 s

  ERROR: Der Titel fehlt. (OID: oid-12345)
```

---

## Nachster Schritt: Zweite Regel

Erganzen Sie Ihre Regeldatei um eine weitere Regel:

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }

    mandatory('title-length') {
        on 'Example.Topic.Dataset'
        message 'Der Titel muss mindestens 5 Zeichen lang sein.'

        check { self ->
            def title = self.text('title')
            title == null || title.trim().length() >= 5
        }
    }
}
```

Speichern Sie die Datei und fuhren Sie die Validierung erneut aus.

---

## Was tun bei Fehlern?

### "Target class not found: Example.Topic.Dataset"

Der angegebene Klassenname existiert nicht in Ihrem INTERLIS-Modell.
Uberprufen Sie die Schreibweise – der Name muss dem scoped INTERLIS-Namen
entsprechen (Gross-/Kleinschreibung beachten).

### "Rule id is required"

Vergessen, eine ID fur die Regel anzugeben? Jede `mandatory()`- oder
`warning()`-Deklaration benotigt einen eindeutigen Bezeichner.

### "check is required"

Jede Regel benotigt einen `check { }`-Block.

### Syntaxfehler

Falls Groovy-Syntaxfehler auftreten, zeigt die Anwendung die betroffene
Datei und Zeilennummer an.

---

## Weitere Informationen

- [DSL-Referenz](dsl-reference.md) – alle verfugbaren DSL-Konstrukte
- [Objekt-API](object-api.md) – alle Methoden von `IliObject`
- [Kontext-API](context-api.md) – objekt-ubergreifende Abfragen
- [Fehlerbehebung](troubleshooting.md) – weitere Fehler und Losungen
