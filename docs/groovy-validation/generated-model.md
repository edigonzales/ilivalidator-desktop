# Generiertes INTERLIS-Zusatzmodell

Die Groovy-Validierungs-Engine generiert zur Laufzeit ein zusatzliches INTERLIS-Modell,
das die benutzerdefinierten Regeln als Constraints abbildet. Dieses Dokument erklart
den Aufbau und die Debugging-Moglichkeiten.

---

## Uberblick

Aus jeder Regeldatei entsteht ein temporares INTERLIS-Modell mit:

- Einem VIEW TOPIC pro referenziertem INTERLIS-Topic
- Einer VIEW (Projektion) pro Regel und Zielklasse
- Einem CONSTRAINT, der die generische `GroovyValidationRuntime.check()`-Funktion aufruft

---

## Beispiel

### Regeldatei (`rules.groovy`)

```groovy
rules {
    mandatory('title-present') {
        on 'Catalog.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }
}
```

### Generiertes Modell

```ili
INTERLIS 2.4;

CONTRACTED MODEL GeneratedGroovyValidation_A37F8291
  AT "https://example.org/ilivalidator-desktop"
  VERSION "2026-06-09" =

  IMPORTS
    Catalog,
    GroovyValidationRuntime;

  VIEW TOPIC CatalogChecks =
    DEPENDS ON Catalog.Catalog;

    VIEW Rule_title_present_Dataset
      PROJECTION OF Catalog.Catalog.Dataset;
    =
      ALL OF Dataset;

      !!@ name = title-present
      !!@ ilivalid.msg = "Der Titel fehlt."
      MANDATORY CONSTRAINT
        GroovyValidationRuntime.check("title-present");

    END Rule_title_present_Dataset;

  END CatalogChecks;

END GeneratedGroovyValidation_A37F8291.
```

---

## Modellname

Der Modellname folgt dem Schema:

```
GeneratedGroovyValidation_XXXXXXXX
```

Wobei `XXXXXXXX` die ersten 8 Zeichen des SHA-256-Hashes des normalisierten
Regelinhalts sind. Der Hash ist deterministisch – bei gleichen Regeln entsteht
immer derselbe Modellname.

---

## Runtime-Modell

Das stabile `GroovyValidationRuntime`-Modell deklariert die generische
Funktion:

```ili
INTERLIS 2.4;

MODEL GroovyValidationRuntime
  AT "https://example.org/ilivalidator-desktop"
  VERSION "1.0.0" =

  FUNCTION check(ruleId : TEXT) : BOOLEAN;

END GroovyValidationRuntime.
```

Dieses Modell liegt als Ressource im Projekt unter
`src/main/resources/templates/GroovyValidationRuntime.ili`.

---

## Constraint-Typen

| Severity | INTERLIS Constraint |
|----------|-------------------|
| `ERROR` | `MANDATORY CONSTRAINT` |
| `WARNING` | `CONSTRAINT` |

---

## Name-Mangling

Regel-IDs konnen Zeichen enthalten, die in INTERLIS-Bezeichnern nicht zulassig
sind. Der `NameMangler` konvertiert sie deterministisch:

```
identifier-unique → Rule_identifier_unique
```

Kollisionen werden durch einen kurzen Hash aufgelost.

---

## Debugging

### Generiertes Modell anzeigen

In der GUI kann uber den Dialog "Zusatzliche Prufregeln" das generierte
Modell angezeigt werden (Button "Generiertes Modell anzeigen").

### Temporare Dateien

Die generierten Modelle werden in einem temporaren Verzeichnis abgelegt:

```
<temp>/ilivalidator-desktop/<run-id>/
├── models/
│   ├── GroovyValidationRuntime.ili
│   └── GeneratedGroovyValidation_A37F8291.ili
├── diagnostics/
└── metadata.json
```

Standardmassig werden diese nach dem Validierungslauf geloscht.
Mit der Option "Entwicklungsartefakte behalten" bleiben sie erhalten.

---

## Fehlerbehandlung

Vor der Datenvalidierung wird das generierte Modell mit ili2c kompiliert.
Bei Kompilierfehlern (z.B. Zielklasse existiert nicht) wird der Validierungslauf
nicht gestartet und eine verstandliche Diagnose angezeigt.
