# DSL erweitern: Neue Regeltypen hinzufugen

Diese Anleitung beschreibt, wie Sie die Groovy-Validierungs-DSL um neue
Regeltypen erweitern konnen.

---

## Voraussetzungen

- Verstandnis der DSL-Architektur (siehe [Architektur](groovy-validation-architecture.md))
- Java-Kenntnisse und Vertrautheit mit Groovy-Closure-Delegation

---

## Schritt 1: Regeltyp definieren

Uberlegen Sie, welchen neuen Regeltyp Sie benotigen. Beispiele:

- `mandatory` – zwingende Regel (ERROR)
- `warning` – Warnung (WARNING)
- `info` – reine Information (INFO, zukunftig)

Fugen Sie den neuen Typ in `RulesDsl` hinzu:

```java
// In RulesDsl.java
void info(String id, Closure<?> closure) {
    RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.INFO);
    DslContext ctx = new DslContext(builder, RuleSeverity.INFO);
    closure.setDelegate(ctx);
    closure.setResolveStrategy(Closure.DELEGATE_ONLY);
    closure.call();
    rules.add(builder.build(source));
}
```

---

## Schritt 2: Severity erganzen

Falls noetig, erganzen Sie `RuleSeverity`:

```java
public enum RuleSeverity {
    ERROR,
    WARNING,
    INFO  // neu
}
```

Und in `ValidationModelGenerator` das Mapping auf INTERLIS-Constraint-Typen:

```java
String constraintType = switch (rule.severity()) {
    case WARNING -> "CONSTRAINT";
    case INFO -> "CONSTRAINT";  // oder eigene Syntax
    default -> "MANDATORY CONSTRAINT";
};
```

---

## Schritt 3: Zusatzliche DSL-Methoden hinzufugen

Falls der neue Regeltyp zusatzliche DSL-Methoden benotigt, erganzen Sie diese
in `DslContext`:

```java
// In DslContext.java
void tag(String category) {
    // Speichern im RecordedRuleBuilder
}
```

Und `RecordedRuleBuilder` um das entsprechende Feld erganzen:

```java
// In RecordedRuleBuilder.java
private String tag;

void tag(String value) {
    this.tag = value;
}
```

---

## Schritt 4: INTERLIS-Generierung anpassen

Falls der neue Regeltyp spezielle INTERLIS-Konstrukte benotigt, passen Sie
`ValidationModelGenerator` an. Die meisten Regeltypen sollten jedoch mit der
generischen `GroovyValidationRuntime.check(ruleId)`-Funktion auskommen.

---

## Schritt 5: Tests schreiben

1. Unit-Tests fur die DSL-Validierung (fehlende Pflichtfelder etc.)
2. Compiler-Tests mit gultigen/ungultigen Regeldateien
3. Integrationstests mit einer echten Transferdatei

---

## Beispiel: `info`-Regeltyp

### RulesDsl

```java
void info(String id, Closure<?> closure) {
    RecordedRuleBuilder builder = new RecordedRuleBuilder(id, RuleSeverity.INFO);
    DslContext ctx = new DslContext(builder, RuleSeverity.INFO);
    closure.setDelegate(ctx);
    closure.setResolveStrategy(Closure.DELEGATE_ONLY);
    closure.call();
    rules.add(builder.build(source));
}
```

### Anwendung in Groovy

```groovy
rules {
    info('data-quality') {
        on 'Catalog.Topic.Dataset'
        message 'Der Datensatz hat keine Schlagworter.'
        check { self -> self.structures('keywords').size() > 0 }
    }
}
```

---

## Hinweise

- Halten Sie die DSL einfach – jeder neue Regeltyp sollte eine klare Semantik haben
- Dokumentieren Sie neue Regeltypen in der DSL-Referenz
- Achten Sie auf Ruckwartskompatibilitat
- Verwenden Sie `@DelegatesTo` fur IDE-Unterstutzung
