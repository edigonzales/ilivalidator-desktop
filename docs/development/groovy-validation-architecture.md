# Architektur der Groovy-Validierung

Dieses Dokument beschreibt die interne Architektur der Groovy-Prufregel-Engine
in `ilivalidator-desktop`.

---

## Uberblick

```
┌───────────────────────────────────────────────┐
│              ilivalidator-desktop             │
├───────────────────────────────────────────────┤
│ GUI                                           │
│  ├─ GroovyRulesPanel / GroovyRulesDialog      │
│  ├─ TrustConfirmationDialog                   │
│  └─ DiagnosticsPanel                          │
├───────────────────────────────────────────────┤
│ Application / Validation Orchestration        │
│  ├─ IlivalidatorFacade                        │
│  ├─ ValidationRequest (mit RuleSetReference)   │
│  └─ GroovyValidationPreparer                  │
├───────────────────────────────────────────────┤
│ Groovy Validation Engine                      │
│  ├─ GroovyRuleCompiler / MultiRuleCompiler    │
│  ├─ RuleSet / RuleDefinition                  │
│  ├─ RuleRegistry (via Settings)               │
│  ├─ ValidationModelGenerator                  │
│  ├─ GroovyCheckIoxPlugin (InterlisFunction)    │
│  ├─ PooledValidationContext                   │
│  └─ IomObjectIliWrapper                       │
├───────────────────────────────────────────────┤
│ Worker Process Isolation (Phase 10)           │
│  ├─ WorkerProcessManager                      │
│  ├─ WorkerMain                                │
│  └─ WorkerProtocol (JSON via stdin/stdout)     │
├───────────────────────────────────────────────┤
│ ilivalidator / iox-ili / ili2c                │
└───────────────────────────────────────────────┘
```

---

## Datenfluss

```
1. GUI: Anwender wahlt Regeldatei(en) und Transferdatei
2. IlivalidatorFacade: Erzeugt ValidationRequest
3. GroovyRuleCompiler: Kompiliert .groovy → RuleSet
4. ValidationModelGenerator: RuleSet → .ili (temporar)
5. ili2c: Kompiliert generiertes Modell
6. GroovyValidationPreparer: Registriert RuleRegistry in Settings
7. Validator.runValidation(): ilivalidator validiert
8. GroovyCheckIoxPlugin: Wird pro Constraint aufgerufen
   a. Holt Regel aus RuleRegistry
   b. Wrapped IomObject als IliObject
   c. Fuhrt where/check aus
   d. Liefert Value (boolean) an iOxi
9. LogCaptureListener: Sammelt Meldungen
10. GUI: Zeigt ResultPanel mit Fehlern/Warnungen
```

---

## Paketstruktur

```
ch.interlis.ilivalidatordesktop.validation.groovy
├── api/              # Offentliche API
│   ├── IliObject.java
│   ├── ValidationContext.java
│   ├── RulePredicate.java
│   ├── IliReference.java
│   └── IliClassRef.java
├── dsl/              # DSL-Implementierung
│   ├── ValidationRuleScript.java
│   ├── RulesDsl.java
│   ├── DslContext.java
│   ├── RecordedRuleBuilder.java
│   ├── RuleDefinitionRecord.java
│   └── RuleSourceRecord.java
├── engine/           # Engine-Kern
│   ├── GroovyRuleCompiler.java
│   ├── MultiRuleCompiler.java
│   ├── RuleCompilationResult.java
│   ├── RuleSet.java
│   ├── RuleRegistry.java
│   ├── ValidationModelGenerator.java
│   ├── GeneratedModelResult.java
│   ├── NameMangler.java
│   ├── IliModelHelper.java
│   ├── IomObjectIliWrapper.java
│   ├── PooledValidationContext.java
│   ├── InMemoryValidationContext.java
│   ├── ValidationMetrics.java
│   ├── RuleTester.java
│   ├── RuleTestResult.java
│   ├── RuleEvaluationResult.java
│   ├── RuleExecutionException.java
│   ├── TrustManager.java
│   ├── ProjectTemplateGenerator.java
│   └── ModelApiGenerator.java
├── ilivalidator/     # ilivalidator-Integration
│   ├── GroovyCheckIoxPlugin.java
│   ├── GroovyValidationPreparer.java
│   └── PreparedGroovyValidation.java
├── model/            # Datenmodell
│   ├── RuleId.java
│   ├── RuleSeverity.java
│   ├── TargetClass.java
│   ├── RuleSource.java
│   └── RuleDefinition.java
└── worker/           # Worker-Prozess (Phase 10)
    ├── WorkerProcessManager.java
    ├── WorkerMain.java
    └── WorkerProtocol.java
```

---

## Kern-Konzepte

### Eine generische INTERLIS-Funktion

Statt fur jede Groovy-Regel eine eigene Java-Klasse zu erstellen, gibt es
genau eine generische Funktion:

```java
GroovyCheckIoxPlugin implements InterlisFunction {
    String getQualifiedIliName() → "GroovyValidationRuntime.check"
    Value evaluate(...) → sucht Regel aus Registry und fuhrt sie aus
}
```

### Settings-basierte Registry

Die `RuleRegistry` wird uber das ilivalidator-`Settings`-Objekt transportiert:

```java
RuleRegistry.storeIn(settings, registry);   // Vor der Validierung
RuleRegistry.requireFrom(settings);         // In GroovyCheckIoxPlugin.init()
```

**Keine** statischen globalen Registries. Jede Validierung hat ihre eigene.

### Generiertes INTERLIS-Modell

Der `ValidationModelGenerator` erzeugt ein temporares `.ili`-File mit
VIEW TOPICs und PROJECTION Views. Dieses Modell wird mit ili2c kompiliert
und als `additionalModels` in die ilivalidator-Konfiguration eingefugt.

### Delegations-basierte DSL

Die DSL nutzt Groovy's Closure-Delegation:

```java
RulesDsl ← delegate der rules { } Closure
DslContext ← delegate der mandatory { } Closure
RecordedRuleBuilder ← sammelt DSL-Aufrufe (on, message, where, check)
```

### Worker-Isolation

Der `WorkerProcessManager` startet einen separaten JVM-Prozess mit `WorkerMain`.
Kommunikation via stdin/stdout im JSON-Format (`WorkerProtocol`).

---

## Wichtige Entscheidungen (ADRs)

- **0009-typed-model-api-generation.md**: Generierte typisierte Modell-API
  fur IDE-Unterstutzung (Phase 8)

---

## Weitere Entwicklung

- [DSL erweitern](extending-the-dsl.md) – Neue Regeltypen hinzufugen
