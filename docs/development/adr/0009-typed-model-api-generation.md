# ADR 0009: Typisierte Modell-API-Generierung

**Status:** Angenommen  
**Datum:** 2026-06-08  
**Autor:** Coding-Agent

---

## Kontext

Die Groovy-DSL für Prüfregeln verwendet aktuell einen untypisierten Zugriff auf INTERLIS-Objekte:

```groovy
check { self ->
    self.text('title') != null
}
```

Diese Schreibweise bietet keine IDE-Code-Completion und keine Compile-Time-Prüfung von Attributnamen. Für grössere Regelprojekte mit vielen Klassen und Attributen ist das fehleranfällig und unproduktiv.

Phase 8 der Spezifikation fordert eine typisierte API, die IDE-Support ermöglicht:

> *"IliClassRef; typisierte Objektwrapper; IntelliJ-/STS-Dokumentation"*

---

## Entscheidung

Es wird ein **Generator** implementiert, der aus einem kompilierten INTERLIS-Modell (`TransferDescription`) typisierte Groovy-Wrapper-Klassen generiert.

### Generierungssprache: Groovy

- Groovy ist die Zielsprache der Regeldateien
- Generierte Groovy-Klassen können direkt importiert werden
- Keine separate Kompilierung nötig (Groovy-Klassen werden im selben Compiler-Lauf verarbeitet)

### Architektur

```
TransferDescription (ili2c)
    ↓
ModelApiGenerator.generate(td, outputDir)
    ↓
generated/
├── ExampleModel.groovy          # IliClassRef-Konstanten
└── ExampleModel/
    └── Topic/
        └── DatasetObject.groovy  # Typisierter Wrapper
```

### Typ-Mapping

| INTERLIS-Typ | Groovy-Typ |
|---|---|
| TEXT, MText | `String` |
| NUMERIC, Decimal | `java.math.BigDecimal` |
| BOOLEAN | `Boolean` |
| ENUM | `String` |
| DATE, XMLDate | `java.time.LocalDate` |
| DATETIME | `java.time.LocalDateTime` |
| STRUCTURE, Komposition | `{ClassName}Object` (generierter Wrapper) |
| REFERENCE | `IliObject` |

### Generierte Wrapper-Klasse

Jede generierte Wrapper-Klasse:
- Implementiert `IliObject` via Delegation
- Bietet typisierte `get{Attributname}()`-Properties
- Für `BAG`/`LIST`-Attribute: `List<T>`-Getter
- Erbt alle `IliObject`-Methoden für Fallback-Zugriff

### `IliClassRef<T>` für typsichere Klassenreferenzen

```java
public interface IliClassRef<T extends IliObject> {
    String scopedName();
    Class<T> wrapperType();
}
```

Ermöglicht später typsichere Referenzen in der DSL (z.B. `on Dataset` statt `on 'Model.Topic.Dataset'`).

---

## Alternativen

### Alternative 1: Java-Generierung

**Vorteil:** Bessere IDE-Unterstützung, Compile-Time-Checks  
**Nachteil:** Java-Klassen müssen separat kompiliert werden, Build-Komplexität steigt, weniger idiomatisch für Groovy-Regeln

→ Verworfen. Groovy-Generierung ist einfacher und direkter in den Regel-Workflow integrierbar.

### Alternative 2: Manuelle Wrapper-Klassen

**Vorteil:** Kein Generator nötig  
**Nachteil:** Hoher Pflegeaufwand, manuelle Synchronisation mit INTERLIS-Modell, fehleranfällig

→ Verworfen. Skaliert nicht für reale Modelle mit vielen Klassen.

### Alternative 3: Eclipse `.dsld`-Dateien

**Vorteil:** Completion ohne Code-Generierung  
**Nachteil:** Nur Eclipse, hoher Pflegeaufwand, dynamische DSL schwer abbildbar

→ Als Ergänzung für Eclipse-Nutzer dokumentiert, aber nicht als primäre Lösung.

---

## Konsequenzen

### Positiv

- IDE-Code-Completion für Attributnamen
- Compile-Time-Prüfung von Attributzugriffen (bei typisierter Verwendung)
- Typsicherheit für numerische Werte (BigDecimal statt String)
- Wiederverwendbare Konstanten (`Dataset.TITLE`) möglich
- Einfacher Einstieg für neue Regel-Autoren

### Negativ

- Generator muss bei Modelländerungen erneut ausgeführt werden
- Generierte Dateien müssen versioniert oder reproduzierbar sein
- Zusätzlicher Schritt im Workflow: Modell → Generator → Regeln schreiben
- Inkonsistenz möglich, wenn generierte API und echtes Modell auseinanderlaufen

### Neutral

- Generator ist optional. Ungetypte Schreibweise (`self.text('title')`) bleibt möglich.
- Eclipse-Nutzer benötigen Groovy-Eclipse-Plugin für vollen Support.

---

## Umsetzungsplan

1. `IliClassRef<T>` Interface definieren (Phase 8a)
2. `ModelApiGenerator` implementieren (Phase 8b)
3. Projektvorlage mit Beispiel erstellen (Phase 8d)
4. IDE-Dokumentation schreiben (Phase 8e)
5. GUI-Integration: "Typisierte API generieren" und "Beispielprojekt erstellen" (Phase 8h)

---

## Referenzen

- Spezifikation: `ilivalidator-desktop-groovy-validation-spec.md`, Abschnitt 24.5 und Phase 8
- INTERLIS-Metamodell: ili2c-core 5.6.8
- Groovy DSL: `ValidationRuleScript`, `RulesDsl`
