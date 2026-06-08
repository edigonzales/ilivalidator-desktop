# Spezifikation: Dynamische Groovy-Prüfregeln für ilivalidator-desktop

**Dokumenttyp:** Umsetzungs- und Architekturspezifikation für einen LLM-Coding-Agenten  
**Projekt:** `ilivalidator-desktop`  
**Repository:** <https://codeberg.org/edigonzales/ilivalidator-desktop>  
**Status:** Entwurf zur schrittweisen Umsetzung  
**Stand:** 7. Juni 2026  
**Zielsprache der Anwendung:** Java  
**Regelsprache:** Groovy  
**Validierungs-Engine:** ilivalidator / iox-ili / ili2c  

---

## 1. Auftrag an den Coding-Agenten

Erweitere `ilivalidator-desktop` um eine optionale, dynamische Prüfregel-Engine auf Basis von Groovy.

Anwenderinnen und Anwender sollen zusätzliche fachliche Regeln formulieren und zur Laufzeit zusammen mit einer normalen ilivalidator-Validierung ausführen können, ohne:

- ein Java-Plugin entwickeln zu müssen;
- ein JAR bauen und installieren zu müssen;
- ein zusätzliches INTERLIS-Modell manuell schreiben zu müssen;
- interne Klassen von ilivalidator oder iox-ili kennen zu müssen;
- einen eigenen Java-Classpath konfigurieren zu müssen.

Die Lösung muss die bestehenden Mechanismen von ilivalidator verwenden und darf nicht zu einer zweiten, fachlich konkurrierenden Validierungs-Engine werden.

Der zentrale Mechanismus ist:

1. Eine Groovy-Datei beschreibt zusätzliche Regeln in einer kleinen, typisierten DSL.
2. Die Anwendung kompiliert und prüft diese Regeldatei.
3. Die Anwendung generiert zur Laufzeit ein zusätzliches INTERLIS-Validierungsmodell.
4. Dieses Modell enthält Views beziehungsweise Projektionen auf Klassen des Fachmodells.
5. Die generierten Constraints rufen eine einzige generische INTERLIS-Funktion auf.
6. Die generische Funktion delegiert an die passende Groovy-Regel.
7. ilivalidator führt die Regeln im normalen Validierungslauf aus und erzeugt normale Validierungsfehler.

Die gesamte Umsetzung ist in kleine, aufeinander aufbauende Phasen zu zerlegen. Jede Phase muss ein funktionierendes, dokumentiertes und gut getestetes Produkt ergeben. Keine Phase darf nur unfertigen Infrastrukturcode hinterlassen.

---

## 2. Problemstellung

ilivalidator unterstützt benutzerdefinierte INTERLIS-Funktionen. Eine solche Funktion wird normalerweise als Java-Klasse implementiert, registriert und in einem INTERLIS-Constraint verwendet.

Das ist leistungsfähig, für kurzfristige Prüfanforderungen jedoch zu aufwendig:

- Java-Quellcode erstellen;
- Abhängigkeiten konfigurieren;
- Plugin-Schnittstellen implementieren;
- JAR bauen;
- Plugin installieren;
- Funktionssignatur in einem INTERLIS-Modell deklarieren;
- zusätzliche Constraints in ein passendes Modell aufnehmen;
- Modellverzeichnisse und `additionalModels` konfigurieren.

Gesucht ist ein deutlich niederschwelligerer Weg:

```groovy
rules {
    mandatory('title-present') {
        on 'MyModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { self, ctx ->
            self.text('title') != null
        }
    }
}
```

Die Anwendung übernimmt daraus automatisch:

- das Laden und Kompilieren des Skripts;
- die Registrierung der Funktion;
- die Generierung des zusätzlichen INTERLIS-Modells;
- die Zuordnung zu Klassen;
- die Fehlerbehandlung;
- die Integration in den bestehenden Desktop-Validierungslauf.

---

## 3. Leitprinzipien

### 3.1 ilivalidator bleibt die maßgebende Engine

Die Groovy-Regeln sollen in den normalen Constraint-Auswertungsprozess von ilivalidator eingebunden werden.

Sie sollen nicht unabhängig alle Objekte iterieren und eigene Fehlerlisten erzeugen, sofern dies nicht für spezielle spätere Regeltypen ausdrücklich vorgesehen wird.

Vorteile:

- einheitliche Validierungssemantik;
- vorhandene ilivalidator-Konfiguration bleibt wirksam;
- normale Fehlerausgaben und Logformate;
- normale Behandlung von Baskets, Objekt-IDs, Constraints und Meldungen;
- keine doppelte Implementierung der Objektiteration;
- kein konkurrierendes Regelmodell.

### 3.2 Eine stabile generische INTERLIS-Funktion

Nicht jede Groovy-Regel erhält eine eigene Java-Klasse oder INTERLIS-Funktion.

Es gibt genau eine generische Funktion, konzeptionell:

```ili
FUNCTION check(ruleId : TEXT): BOOLEAN;
```

Ein generierter Constraint verwendet sie beispielsweise so:

```ili
MANDATORY CONSTRAINT
    GroovyValidationRuntime.check("identifier-unique");
```

Die Java-Implementierung der Funktion:

1. erhält die `ruleId`;
2. erhält von iox-ili das aktuelle Hauptobjekt;
3. sucht die kompilierte Regel in einem `RuleRegistry`;
4. führt `where` und `check` aus;
5. liefert einen iox-ili-`Value` zurück.

### 3.3 Generiertes INTERLIS-Modell statt Manipulation des Metamodells

Die Anwendung generiert eine temporäre `.ili`-Datei und kompiliert diese normal mit ili2c.

Nicht vorgesehen ist eine direkte, interne Manipulation von `TransferDescription`, `Viewable`, `Constraint` und weiteren ili2c-Metamodellobjekten.

Gründe:

- verständliche und inspizierbare Artefakte;
- reguläre Prüfung durch ili2c;
- weniger Kopplung an ili2c-Interna;
- leichter zu debuggen;
- generiertes Modell kann für Supportzwecke aufbewahrt werden;
- Versionswechsel sind besser beherrschbar.

### 3.4 Groovy ist optional

Ohne ausgewählte Regeldateien muss sich `ilivalidator-desktop` exakt wie bisher verhalten.

Die neue Funktion darf insbesondere nicht:

- bestehende Validierungen verlangsamen, wenn sie nicht verwendet wird;
- bestehende Konfigurationen ungültig machen;
- zusätzliche Pflichtfelder in der GUI einführen;
- Groovy-spezifische Fehler bei normalen Validierungen erzeugen.

### 3.5 Kleine, statisch beschreibbare DSL

Die DSL darf nicht primär über `methodMissing`, `propertyMissing`, freie Maps oder beliebige Magie implementiert werden.

Stattdessen:

- konkrete Java- oder Groovy-DSL-Klassen;
- `@DelegatesTo`;
- `@ClosureParams`, wo sinnvoll;
- explizite Interfaces;
- möglichst viele statisch bekannte Methoden;
- nachvollziehbare Fehlermeldungen;
- gute IDE-Unterstützung.

### 3.6 Einfache Regeln müssen sehr einfach sein

Ein Minimalbeispiel soll vollständig verständlich sein:

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'

        check { self ->
            self.text('title') != null
        }
    }
}
```

### 3.7 Komplexe Regeln bleiben möglich

Später sollen unter anderem möglich sein:

- Prüfung über mehrere Klassen;
- Existenzprüfungen;
- Eindeutigkeit über mehrere Klassen;
- Zugriff auf Rollen und Strukturen;
- Abfragen über andere Objekte;
- Parameter;
- Referenzdaten;
- wiederverwendbare Hilfsfunktionen;
- typisierte, aus INTERLIS-Modellen generierte APIs.

---

## 4. Ziele

### 4.1 Funktionale Ziele

Die Anwendung muss mindestens Folgendes unterstützen:

1. Auswahl einer oder mehrerer Groovy-Regeldateien.
2. Aktivieren und Deaktivieren einzelner Regeldateien.
3. Kompilierung vor dem Validierungslauf.
4. Verständliche Anzeige von Groovy-Syntax- und Typfehlern.
5. Definition mehrerer Regeln pro Datei.
6. Zuordnung einer Regel zu einer oder mehreren INTERLIS-Klassen.
7. Benutzerdefinierte Fehlermeldung pro Regel.
8. Optionale `where`-Bedingung.
9. Boolean-`check`-Prädikat.
10. Zugriff auf Attribute des aktuellen `IomObject`.
11. Zugriff auf alle relevanten Objekte des Validierungslaufs über einen kontrollierten Kontext.
12. Generierung eines zusätzlichen INTERLIS-Modells.
13. Automatische Ergänzung von Modellverzeichnis und `additionalModels`.
14. Ausführung als normaler ilivalidator-Constraint.
15. Rückverfolgung eines Fehlers zur Regel-ID und Quelldatei.
16. Speichern der Regeldatei-Zuordnung in der Desktop-Konfiguration.
17. Optionales Anzeigen oder Exportieren des generierten INTERLIS-Modells.
18. Umfangreiche Dokumentation und ausführbare Beispiele.

### 4.2 Qualitätsziele

- Deterministisches Verhalten.
- Reproduzierbare generierte Modellnamen.
- Keine globalen statischen Regelregister.
- Saubere Freigabe von ClassLoadern und temporären Dateien.
- Thread-sichere Ausführung oder klar dokumentierte Beschränkung.
- Gute Testabdeckung.
- Klare Trennung von UI, Regelkompilierung, Modellgenerierung und Validierungsintegration.
- Verständliche Fehlermeldungen ohne interne Stacktraces als primäre Anzeige.
- Keine versteckte Netzwerknutzung.
- Keine automatische Ausführung fremder Groovy-Dateien ohne sichtbare Benutzeraktion.
- Rückwärtskompatibilität mit bestehenden Validierungsabläufen.

### 4.3 Dokumentationsziele

Die Dokumentation muss so aufgebaut sein, dass ein Anwender innerhalb weniger Minuten ein erstes Beispiel ausführen kann.

Sie muss enthalten:

- „In fünf Minuten zur ersten Regel“;
- Installation und Voraussetzungen;
- GUI-Anleitung;
- DSL-Referenz;
- Objektzugriff;
- Kontext-API;
- Fehlerbehandlung;
- Sicherheitsmodell;
- Debugging;
- viele vollständige Beispielprojekte;
- Testdaten für jedes Beispiel;
- erwartete Resultate;
- Hinweise für IntelliJ IDEA, Eclipse/STS und VS Code;
- Entwicklerdokumentation zur Architektur;
- Anleitung zum Erweitern der DSL.

---

## 5. Nicht-Ziele der ersten Version

Folgende Punkte sind ausdrücklich keine Voraussetzung für das erste produktive Release:

- vollständige IDE innerhalb von `ilivalidator-desktop`;
- automatische Code-Completion in der Groovy-Konsole;
- Ausführung nicht vertrauenswürdiger Skripte in derselben JVM;
- allgemeines Dependency-Management über `@Grab`;
- Maven- oder Gradle-Abhängigkeiten pro Regeldatei;
- dynamische Java-Plugin-Generierung;
- direkte Bearbeitung von ili2c-Metamodellobjekten;
- beliebige neue INTERLIS-Funktionssignaturen pro Regel;
- Unterstützung aller denkbaren INTERLIS-Constraint-Arten;
- Hot Reload während einer laufenden Validierung;
- Remote-Regel-Repositories;
- Regel-Marktplatz;
- automatische Veröffentlichung von Regeln;
- serverseitige Multi-Tenant-Ausführung;
- garantierte Sandbox innerhalb derselben JVM.

---

## 6. Begriffe

| Begriff | Bedeutung |
|---|---|
| Fachmodell | Das INTERLIS-Modell der zu validierenden Transferdatei |
| Regeldatei | Eine `.groovy`-Datei mit einer oder mehreren zusätzlichen Regeln |
| Regelset | Kompiliertes Ergebnis einer oder mehrerer Regeldateien |
| Regel | Einzelne fachliche Prüfung mit ID, Zielklasse, Meldung und Prädikat |
| DSL | Benutzerfreundliche Groovy-API zur Beschreibung der Regeln |
| Zusatzmodell | Temporär generiertes INTERLIS-Modell mit zusätzlichen Constraints |
| Runtime-Modell | Kleines stabiles INTERLIS-Modell mit Deklaration von `check` |
| Rule Registry | Laufzeitregister aller kompilierten Regeln eines Validierungslaufs |
| Rule Compiler | Komponente, die Groovy-Dateien lädt, kompiliert und in ein Regelset überführt |
| Model Generator | Komponente, die aus dem Regelset das Zusatzmodell erzeugt |
| Validation Context | Kontrollierte API für objektübergreifende Abfragen |
| Rule Workshop | Spätere GUI zum Entwickeln und Testen von Regeln |
| Groovy Console | Bestehende Swing-Konsole aus dem Apache-Groovy-Projekt |

---

## 7. Verbindliche Phase 0: Bestandsaufnahme des realen Repositories

Vor der ersten Codeänderung muss der Agent das aktuelle Repository vollständig analysieren.

Diese Phase ist verpflichtend, weil diese Spezifikation keine unbestätigten Klassennamen aus dem Repository voraussetzen darf.

### 7.1 Zu untersuchende Punkte

- Java-Version und Toolchain.
- Gradle- oder Maven-Version.
- verwendete Groovy-Version, falls bereits vorhanden.
- aktuelle Versionen von ilivalidator, iox-ili und ili2c.
- Einstiegspunkt der Anwendung.
- GUI-Framework und Look-and-Feel.
- Aufbau des Hauptfensters.
- bestehende Dialoge und Komponenten.
- Konfigurationsmodell.
- Persistenz der Benutzereinstellungen.
- Ausführung des Validierungslaufs.
- Threading-Modell.
- Fehler- und Logdarstellung.
- vorhandene Tests.
- vorhandene Testdaten.
- Packaging für macOS, Windows und Linux.
- Modularisierung und Paketstruktur.
- CI-Konfiguration.
- Lizenzierung.
- bereits vorhandene Funktionen für Zusatzmodelle, Modellverzeichnisse oder Plugins.

### 7.2 Ergebnis

Erzeuge:

```text
docs/development/current-architecture.md
```

Das Dokument muss enthalten:

- tatsächliche Paket- und Klassenstruktur;
- Sequenzdiagramm des bestehenden Validierungslaufs;
- Datenfluss von GUI zu ilivalidator;
- relevante Erweiterungspunkte;
- Abweichungen von dieser Spezifikation;
- konkreten Migrationsplan;
- Risiken.

### 7.3 Akzeptanzkriterien Phase 0

- Anwendung unverändert baubar.
- Alle bestehenden Tests laufen.
- Ein dokumentierter manueller Smoke-Test wurde ausgeführt.
- Keine Produktionslogik verändert.
- Architekturbericht ist vollständig.
- Die später verwendeten Klassennamen wurden auf den echten Code angepasst.

---

## 8. Zielarchitektur

### 8.1 Überblick

```text
┌───────────────────────────────────────────────┐
│              ilivalidator-desktop             │
├───────────────────────────────────────────────┤
│ GUI                                           │
│  ├─ Auswahl Transferdatei                     │
│  ├─ normale Validator-Konfiguration           │
│  └─ zusätzliche Prüfregeln                    │
├───────────────────────────────────────────────┤
│ Application / Validation Orchestration        │
│  ├─ ValidationRequest                         │
│  ├─ ValidationService                         │
│  └─ AdditionalValidationProvider              │
├───────────────────────────────────────────────┤
│ Groovy Validation Module                      │
│  ├─ GroovyRuleCompiler                        │
│  ├─ RuleSet / RuleDefinition                  │
│  ├─ RuleRegistry                              │
│  ├─ ValidationModelGenerator                  │
│  ├─ GroovyCheckIoxPlugin                      │
│  ├─ IliObject                                 │
│  └─ ValidationContext                         │
├───────────────────────────────────────────────┤
│ ilivalidator / iox-ili / ili2c                │
└───────────────────────────────────────────────┘
```

### 8.2 Modulgrenzen

Bevorzugt wird eine modulare Struktur. Sie darf an den realen Build angepasst werden.

Konzeptionell:

```text
ilivalidator-desktop/
├── app/                         # bestehende Desktop-Anwendung
├── groovy-validation-api/       # DSL und öffentliche Regel-API
├── groovy-validation-engine/    # Compiler, Registry, Modellgenerator
├── groovy-validation-examples/  # vollständige Beispiele
└── docs/
```

Falls das Repository aktuell nur ein Gradle-Modul besitzt, darf die erste Phase Pakete statt Subprojekte verwenden. Die öffentliche API und Engine müssen dennoch sauber getrennt bleiben.

Empfohlene Pakete:

```text
<base>.validation.groovy.api
<base>.validation.groovy.dsl
<base>.validation.groovy.engine
<base>.validation.groovy.ilivalidator
<base>.validation.groovy.model
<base>.validation.groovy.diagnostics
<base>.ui.rules
```

---

## 9. Kern-Datenmodell

### 9.1 `RuleId`

Regel-IDs müssen stabil, lesbar und innerhalb eines geladenen Regelsets eindeutig sein.

Beispiel:

```java
public record RuleId(String value) {
    public RuleId {
        if (value == null || !value.matches("[a-zA-Z][a-zA-Z0-9_.-]*")) {
            throw new IllegalArgumentException("Invalid rule id: " + value);
        }
    }
}
```

### 9.2 `RuleSource`

```java
public record RuleSource(
        Path file,
        int line,
        int column
) {
}
```

Die genaue Position soll, soweit Groovy dies ermöglicht, während der DSL-Auswertung erfasst werden. Ist das im MVP nicht zuverlässig möglich, muss mindestens die Datei und die Regel-ID gespeichert werden.

### 9.3 `RuleSeverity`

Mindestens:

```java
public enum RuleSeverity {
    ERROR,
    WARNING
}
```

Zu klären ist, wie dies auf ilivalidator-`validationKind` und Konfiguration abgebildet wird.

### 9.4 `TargetClass`

```java
public record TargetClass(String scopedName) {
}
```

Später:

```java
public interface IliClassRef<T extends IliObject> {
    String scopedName();
    Class<T> wrapperType();
}
```

### 9.5 `RuleDefinition`

Konzeptionell:

```java
public interface RuleDefinition {
    RuleId id();
    String message();
    RuleSeverity severity();
    List<TargetClass> targets();
    Optional<RulePredicate> where();
    RulePredicate check();
    RuleSource source();
    Map<String, Object> metadata();
}
```

### 9.6 `RulePredicate`

```java
@FunctionalInterface
public interface RulePredicate {
    boolean evaluate(IliObject self, ValidationContext context) throws Exception;
}
```

Intern muss auch ein dreistufiges Ergebnis möglich sein:

```java
public sealed interface RuleEvaluationResult {
    record Passed() implements RuleEvaluationResult {}
    record Failed(Map<String, Object> messageArguments)
            implements RuleEvaluationResult {}
    record Skipped(String reason)
            implements RuleEvaluationResult {}
}
```

Für die erste DSL darf ein Boolean zurückgegeben werden. Die Engine wandelt ihn in `Passed` oder `Failed` um.

### 9.7 `RuleSet`

```java
public record RuleSet(
        List<RuleDefinition> rules,
        List<Path> sourceFiles,
        String contentHash
) {
}
```

Validierungen:

- keine doppelte ID;
- mindestens eine Zielklasse;
- nichtleere Meldung;
- gültige Zielklassennamen;
- deterministischer Hash.

---

## 10. DSL-Spezifikation

### 10.1 Minimale Datei

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'

        check { self ->
            self.text('title') != null
        }
    }
}
```

### 10.2 Mehrere Regeln

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }

    mandatory('identifier-present') {
        on 'Example.Topic.Dataset'
        message 'Der Identifier fehlt.'
        check { self -> self.text('identifier') != null }
    }
}
```

### 10.3 Mehrere Zielklassen

```groovy
def resourceTypes = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries',
    'Catalog.Topic.DatasetIssue'
]

rules {
    mandatory('identifier-present') {
        on resourceTypes
        message 'Der Identifier fehlt.'
        check { self -> self.text('identifier') != null }
    }
}
```

### 10.4 `where`

```groovy
rules {
    mandatory('publication-date-required') {
        on 'Catalog.Topic.Dataset'
        message 'Publizierte Datensätze benötigen ein Publikationsdatum.'

        where { self ->
            self.enumValue('status') == 'published'
        }

        check { self ->
            self.date('publicationDate') != null
        }
    }
}
```

Semantik:

```text
where == false  → Regel gilt für dieses Objekt nicht → bestanden/übersprungen
where == true   → check ausführen
kein where      → check immer ausführen
```

### 10.5 Severity

```groovy
rules {
    warning('description-recommended') {
        on 'Catalog.Topic.Dataset'
        message 'Eine Beschreibung wird empfohlen.'
        check { self -> self.text('description') != null }
    }
}
```

Alternativ:

```groovy
mandatory('description-recommended') {
    severity WARNING
    // ...
}
```

Die DSL soll nur eine Schreibweise offiziell dokumentieren. Eine zweite Form ist nicht nötig, sofern sie keinen klaren Mehrwert hat.

### 10.6 Message-Parameter

Einfach:

```groovy
message 'Der Identifier fehlt.'
```

Mit Platzhaltern:

```groovy
message 'Der Identifier {identifier} ist nicht eindeutig.'
```

Die Engine muss definieren, welche Platzhalter verfügbar sind:

- Attribute des aktuellen Objekts;
- `tid`;
- `objectTag`;
- explizit zurückgegebene Meldungsargumente.

Spätere erweiterte Form:

```groovy
fail(
    identifier: identifier,
    duplicateCount: matches.size()
)
```

### 10.7 Parameterisierte Regeln

```groovy
rules {
    parameter 'minimumTitleLength', type: Integer, defaultValue: 5

    mandatory('title-long-enough') {
        on 'Catalog.Topic.Dataset'
        message 'Der Titel ist zu kurz.'

        check { self, ctx ->
            def title = self.text('title')
            title == null || title.length() >= ctx.parameter('minimumTitleLength')
        }
    }
}
```

Parameter sind nicht Teil des MVP, sollen aber architektonisch berücksichtigt werden.

### 10.8 Wiederverwendbare Hilfsmethoden

Normales Groovy bleibt möglich:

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

### 10.9 DSL-Implementierung

Beispiel:

```java
public abstract class ValidationRuleScript extends Script {

    private final RuleSetBuilder builder = new RuleSetBuilder();

    public final void rules(
            @DelegatesTo(
                    value = RulesDsl.class,
                    strategy = Closure.DELEGATE_ONLY
            )
            Closure<?> closure) {

        DslSupport.configure(closure, new RulesDsl(builder));
    }

    public final RuleSet buildRuleSet() {
        return builder.build();
    }
}
```

```java
public final class RulesDsl {

    public void mandatory(
            String id,
            @DelegatesTo(
                    value = MandatoryRuleDsl.class,
                    strategy = Closure.DELEGATE_ONLY
            )
            Closure<?> closure) {
        // ...
    }

    public void warning(
            String id,
            @DelegatesTo(
                    value = MandatoryRuleDsl.class,
                    strategy = Closure.DELEGATE_ONLY
            )
            Closure<?> closure) {
        // ...
    }
}
```

### 10.10 Compiler-Konfiguration

Der Rule Compiler muss mindestens:

- eine spezielle Script Base Class konfigurieren;
- einen kontrollierten ClassLoader verwenden;
- verständliche Compilerdiagnosen erzeugen;
- optional statisches Type Checking aktivieren;
- `@Grab` standardmässig verbieten;
- Quellnamen erhalten;
- UTF-8 verwenden;
- wiederholte Kompilierung unterstützen.

Zu prüfen:

```java
CompilerConfiguration configuration = new CompilerConfiguration();
configuration.setScriptBaseClass(ValidationRuleScript.class.getName());
```

### 10.11 Keine implizite Ausführung beim Laden

Eine Regeldatei wird beim Kompilieren zwar als Script instanziiert und ausgeführt, um das `RuleSet` aufzubauen. Fachliche `check`-Closures dürfen dabei aber nicht ausgeführt werden.

Nebenwirkungen auf Top-Level-Ebene sind technisch möglich. Die Dokumentation muss davon abraten.

Optional kann die Engine später Top-Level-Code stärker einschränken.

---

## 11. Objekt-API

Die Benutzer sollen nicht direkt mit der vollständigen rohen `IomObject`-API arbeiten müssen.

### 11.1 `IliObject`

```java
public interface IliObject {

    String tid();

    String objectTag();

    boolean isDefined(String attribute);

    String text(String attribute);

    Optional<String> optionalText(String attribute);

    BigDecimal number(String attribute);

    Optional<BigDecimal> optionalNumber(String attribute);

    Boolean bool(String attribute);

    String enumValue(String attribute);

    LocalDate date(String attribute);

    LocalDateTime dateTime(String attribute);

    IliObject struct(String attribute);

    List<IliObject> structures(String attribute);

    IliReference reference(String roleOrAttribute);

    Object raw(String attribute);

    IomObject unwrap();
}
```

### 11.2 Semantik undefinierter Werte

Es muss eindeutig dokumentiert und getestet werden:

- `text()` liefert `null` oder wirft?
- `optionalText()` liefert `Optional.empty()`.
- Wie werden leere Strings behandelt?
- Wie werden numerische Werte geparst?
- Wie werden INTERLIS-Formattypen behandelt?
- Wie werden BOOLEAN, ENUM, OID und Referenzen abgebildet?
- Was geschieht bei falschem Attributnamen?
- Was geschieht bei falschem Zugriffstyp?

Empfehlung:

- bequeme Methoden dürfen bei undefiniertem Wert `null` liefern;
- falscher Attributname oder falscher Typ erzeugt eine `RuleExecutionException`;
- optionale Methoden stehen zusätzlich bereit;
- das Verhalten wird in Beispielen klar gezeigt.

### 11.3 Pfade

Später:

```groovy
self.path('owner->organisation->name').text()
```

Im MVP nicht nötig. Rollen und Strukturen können zunächst über explizite Methoden zugänglich sein.

### 11.4 Geometrien

Geometrieunterstützung soll nicht im ersten Minimalumfang liegen, aber die API darf sie nicht verhindern.

Mögliche spätere API:

```groovy
self.geometry('geometry')
self.polyline('geometry')
self.surface('geometry')
```

Keine direkte Bindung an JTS in der öffentlichen DSL ohne bewusste Architekturentscheidung.

---

## 12. Validation Context

### 12.1 Grundidee

Der Kontext stellt kontrollierte, nachvollziehbare Abfragen über andere Objekte bereit.

```java
public interface ValidationContext {

    Iterable<IliObject> objects(String scopedClassName);

    long count(String scopedClassName);

    long count(
            Collection<String> scopedClassNames,
            Predicate<IliObject> predicate);

    boolean exists(
            String scopedClassName,
            Predicate<IliObject> predicate);

    Optional<IliObject> findByTid(String tid);

    Object parameter(String name);

    String currentFileName();

    TransferDescription transferDescription();
}
```

### 12.2 Komfortfunktionen

```java
boolean exists(
        String className,
        String attributeName,
        Object expectedValue);

boolean unique(
        Collection<String> classNames,
        String attributeName,
        Object value);

List<IliObject> findAll(
        String className,
        Predicate<IliObject> predicate);
```

### 12.3 Performance

Naive Vollscans pro Objekt können quadratische Laufzeit verursachen.

Deshalb muss der Kontext intern Indizes ermöglichen:

```java
LookupIndex index(
        Collection<String> classNames,
        String attributeName);
```

Oder automatisch:

```groovy
ctx.uniqueAcross(
    resourceTypes,
    'identifier',
    self.text('identifier')
)
```

Die Engine baut den benötigten Index einmal pro Validierungslauf und Regelkonfiguration auf.

### 12.4 Lebenszyklus

- Ein `ValidationContext` gehört genau zu einem Validierungslauf.
- Kein statischer globaler Zustand.
- Nach dem Lauf werden Datenpool, Indizes und ClassLoader freigegeben.
- Der Kontext darf nicht nach Abschluss verwendet werden.
- Parallel laufende Validierungen dürfen sich nicht beeinflussen.

### 12.5 Zugriff auf iox-ili-Infrastruktur

Die Implementierung darf intern den von `InterlisFunction` bereitgestellten `ObjectPool` beziehungsweise den über `Settings` zugänglichen Datenpool nutzen.

Die öffentliche DSL darf nicht direkt von internen Poolklassen abhängen.

---

## 13. Integration in iox-ili und ilivalidator

### 13.1 Generische Funktion

```java
public final class GroovyCheckIoxPlugin implements InterlisFunction {

    private RuleRegistry registry;

    @Override
    public void init(
            TransferDescription td,
            Settings settings,
            IoxValidationConfig validationConfig,
            ObjectPool objectPool,
            LogEventFactory logEventFactory) {

        this.registry = RuleRegistry.requireFrom(settings);
    }

    @Override
    public Value evaluate(
            String validationKind,
            String usageScope,
            IomObject mainObj,
            Value[] actualArguments) {

        // Argument validieren
        // Regel nachschlagen
        // IomObject wrappen
        // where/check ausführen
        // Fehler sauber behandeln
        // Value zurückgeben
    }

    @Override
    public String getQualifiedIliName() {
        return "GroovyValidationRuntime.check";
    }
}
```

### 13.2 Registrierung

Der Agent muss die tatsächlich verwendete ilivalidator-Version prüfen.

Bevorzugt wird die direkte Java-API:

```java
Map<String, Class<?>> functions = new HashMap<>();
functions.put(
        "GroovyValidationRuntime.check",
        GroovyCheckIoxPlugin.class);

settings.setTransientObject(
        IoxValidator.CONFIG_CUSTOM_FUNCTIONS,
        functions);
```

Die genaue Konstante und Typisierung müssen anhand der eingebundenen Version bestätigt werden.

### 13.3 Rule Registry in Settings

```java
settings.setTransientObject(
        GroovyValidationKeys.RULE_REGISTRY,
        ruleRegistry);
```

Keine statische `ThreadLocal`- oder Singleton-Lösung, solange die normale Settings-Weitergabe möglich ist.

### 13.4 Fehler bei Regelausführung

Ein Fehler innerhalb einer Regel darf nicht als unverständlicher ilivalidator-Absturz enden.

Die Engine muss unterscheiden:

- Regel liefert `false`: normaler fachlicher Validierungsfehler;
- Regel wirft `RuleExecutionException`: verständlicher technischer Regelfehler;
- Regel wirft andere Exception: in technische Diagnose umwandeln;
- unbekannte Regel-ID: interner Fehler;
- falsche Argumentzahl: interner Fehler;
- `RuleRegistry` fehlt: Integrationsfehler.

Die konkrete Semantik, ob eine technische Regel-Ausnahme den ganzen Lauf abbricht oder als Fehler protokolliert wird, ist eine offene Frage. Empfohlen wird im MVP: Validierung abbrechen und klar melden, da ein Weiterlauf unvollständige Resultate erzeugen könnte.

---

## 14. Generiertes INTERLIS-Modell

### 14.1 Runtime-Modell

Es gibt ein stabiles Modell im Projekt, beispielsweise:

```ili
INTERLIS 2.4;

MODEL GroovyValidationRuntime
  AT "https://example.org/ilivalidator-desktop"
  VERSION "1.0.0" =

  FUNCTION check(ruleId : TEXT) : BOOLEAN;

END GroovyValidationRuntime.
```

Zu prüfen ist die genaue INTERLIS-Syntax und ob getrennte Runtime-Modelle für INTERLIS 2.3 und 2.4 benötigt werden.

### 14.2 Zusatzmodell pro Regelset

Beispiel:

```ili
INTERLIS 2.4;

MODEL GeneratedGroovyValidation_A37F8291
  AT "https://example.org/ilivalidator-desktop"
  VERSION "2026-06-07" =

  IMPORTS
    CatalogModel,
    GroovyValidationRuntime;

  VIEW TOPIC Checks =
    DEPENDS ON CatalogModel.Catalog;

    VIEW Rule_identifier_unique_Dataset
      PROJECTION OF CatalogModel.Catalog.Dataset;
    =
      ALL OF Dataset;

      !!@ name = identifier_unique
      !!@ ilivalid.msg_de =
        "Der Identifier {identifier} ist nicht eindeutig."
      MANDATORY CONSTRAINT
        GroovyValidationRuntime.check("identifier-unique");

    END Rule_identifier_unique_Dataset;

  END Checks;

END GeneratedGroovyValidation_A37F8291.
```

### 14.3 Modellname

Der Name muss reproduzierbar sein:

```text
GeneratedGroovyValidation_<HASH>
```

Hash-Eingaben:

- normalisierter Inhalt aller Regeldateien;
- DSL-/Engine-Version;
- Zielmodellnamen;
- INTERLIS-Sprachversion;
- relevante Generatoroptionen.

Keine zufällige UUID als primärer Modellname.

### 14.4 Name-Mangling

Regel-IDs können Zeichen enthalten, die in INTERLIS-Bezeichnern nicht zulässig sind.

Es ist ein deterministisches Verfahren zu definieren:

```text
identifier-unique
→ Rule_identifier_unique
```

Kollisionen müssen erkannt und durch kurzen Hash aufgelöst werden.

### 14.5 Imports und Topics

Der Generator muss:

- alle benötigten Modelle importieren;
- pro referenziertem Topic passende `VIEW TOPIC`s erzeugen;
- `DEPENDS ON` korrekt setzen;
- mehrere Zieltopics unterstützen;
- mehrere Regeln pro Klasse unterstützen;
- mehrere Regeln mit gleicher ID verbieten;
- Regeln über mehrere Klassen in mehrere Views expandieren.

### 14.6 Modellversion 2.3 und 2.4

Der Generator muss die benötigte Sprachversion aus dem kompilierten Fachmodell ableiten.

Zu testen:

- reines 2.3-Modell;
- reines 2.4-Modell;
- Imports;
- gemischte Repository-Situationen;
- ungültige Kombinationen.

### 14.7 Validierung des generierten Modells

Vor dem Datenlauf:

1. Zusatzmodell erzeugen.
2. Mit den gleichen Modellrepositories und Modellpfaden kompilieren.
3. Bei Fehlern den Validierungslauf nicht starten.
4. Verständliche Generator- oder ili2c-Diagnose anzeigen.
5. Möglichkeit „Generiertes Modell anzeigen“ anbieten.

### 14.8 Temporäre Dateien

```text
<temp>/ilivalidator-desktop/<run-id>/
├── models/
│   ├── GroovyValidationRuntime.ili
│   └── GeneratedGroovyValidation_A37F8291.ili
├── diagnostics/
└── metadata.json
```

Normalfall: nach erfolgreichem oder fehlgeschlagenem Lauf löschen.

Option:

```text
Entwicklungsartefakte behalten
```

Dann Verzeichnis anzeigen beziehungsweise öffnen.

---

## 15. Einbindung in den Desktop-Validierungslauf

### 15.1 Keine Groovy-Logik im Hauptfenster

Die GUI darf nur Konfigurationsdaten erfassen.

Nicht im UI-Code:

- Groovy kompilieren;
- Zusatzmodell erzeugen;
- ClassLoader verwalten;
- ilivalidator-Settings manipulieren;
- Regelkontext aufbauen.

### 15.2 Erweiterter Request

An den realen Code anzupassen:

```java
public record ValidationRequest(
        List<Path> transferFiles,
        ValidatorConfiguration validatorConfiguration,
        List<RuleSetReference> additionalRuleSets
) {
}
```

```java
public record RuleSetReference(
        Path path,
        boolean enabled
) {
}
```

### 15.3 Provider-Schnittstelle

```java
public interface AdditionalValidationProvider {

    PreparedAdditionalValidation prepare(
            ValidationRequest request,
            ValidationPreparationContext context)
            throws AdditionalValidationException;
}
```

```java
public interface PreparedAdditionalValidation
        extends AutoCloseable {

    List<String> additionalModelNames();

    List<Path> additionalModelDirectories();

    void contributeTo(Settings settings);

    List<Diagnostic> diagnostics();

    @Override
    void close();
}
```

### 15.4 Null-Implementierung

```java
NoAdditionalValidationProvider
```

Damit bleibt der normale Ablauf einfach testbar.

### 15.5 Orchestrierung

```text
ValidationRequest
  → normale Parameter prüfen
  → Regeln vorbereiten
  → Settings und Modellpfade ergänzen
  → ilivalidator starten
  → Ergebnisse sammeln
  → Ressourcen schließen
```

Immer `try-with-resources`.

---

## 16. GUI-Spezifikation

### 16.1 Hauptfenster

Die neue Funktion soll kompakt sein.

Beispiel:

```text
Zusätzliche Prüfregeln
  catalog-rules.groovy, geometry-rules.groovy    [Verwalten …]
```

Ohne Auswahl:

```text
Zusätzliche Prüfregeln
  Keine ausgewählt                              [Verwalten …]
```

Keine große Skriptliste direkt im Hauptfenster.

### 16.2 Dialog „Zusätzliche Prüfregeln“

Tabelle:

| Aktiv | Regeldatei | Status | Regeln |
|---|---|---|---:|
| ✓ | `catalog-rules.groovy` | gültig | 4 |
| ✓ | `geometry-rules.groovy` | noch nicht geprüft | – |
|  | `experimental.groovy` | deaktiviert | 2 |

Aktionen:

- Hinzufügen …
- Entfernen
- Aktivieren/Deaktivieren
- Prüfen
- Datei öffnen
- Im Dateimanager anzeigen
- Beispiel erstellen …
- Später: In Regelwerkstatt öffnen …

### 16.3 Prüfung ohne Datenvalidierung

„Prüfen“ soll:

- Groovy kompilieren;
- DSL validieren;
- Zielklassen gegen Modelle prüfen, sofern Modelle bekannt sind;
- Zusatzmodell erzeugen und kompilieren;
- keine Transferdatei validieren.

### 16.4 Ergebnisdarstellung

Drei Kategorien:

1. **Regeldatei**
   - Syntaxfehler;
   - Typfehler;
   - doppelte ID;
   - fehlender `check`;
   - ungültiger Zielname.

2. **Generiertes Modell**
   - Zielklasse existiert nicht;
   - Topic/Import ungültig;
   - ili2c-Kompilierfehler.

3. **Fachliche Validierung**
   - normale Fehler pro Objekt und Regel.

### 16.5 Leere Bereiche vermeiden

Zusätzliche Tabs oder Panels nur anzeigen, wenn es Inhalt gibt.

Beispiel:

- Tab „Prüfregeln“ nur bei Regel-Diagnosen;
- Tab „Generiertes Modell“ nur auf Benutzeraktion oder bei Fehler;
- bestehende Resultatanzeige bleibt primär.

### 16.6 Barrierearme Bedienung

- vollständige Tastaturbedienung;
- sinnvolle Fokusreihenfolge;
- verständliche Beschriftungen;
- keine ausschließliche Farbcodierung;
- Status zusätzlich als Text und Icon;
- Dialog skalierbar;
- HiDPI-kompatibel;
- System-Look-and-Feel berücksichtigen.

---

## 17. Zukünftige Groovy-Regelwerkstatt

### 17.1 Rolle

Die Groovy-Konsole kann später als Ausgangspunkt für eine integrierte Regelwerkstatt dienen.

Nicht im ersten MVP erforderlich.

### 17.2 Variante A: separate Groovy Console

Menü:

```text
Werkzeuge → Groovy-Prüfregelwerkstatt …
```

Start mit vorbereiteten Bindings:

```java
Binding binding = new Binding();
binding.setVariable("model", modelApi);
binding.setVariable("objects", sampleObjects);
binding.setVariable("validation", validationApi);

Console console = new Console(
        applicationClassLoader,
        binding,
        compilerConfiguration);
console.run();
```

### 17.3 Risiken der unveränderten Konsole

- beliebiger Groovy-Code;
- `System.exit`;
- Endlosschleifen;
- globales Abfangen von `System.out` und `System.err`;
- globale Preferences;
- eigenes Fenster und Menüs;
- keine spezifische Regelsemantik;
- keine garantierte Sandbox;
- mögliche visuelle Inkonsistenz.

### 17.4 Variante B: spezialisierter Editor

Langfristig bevorzugt:

- Wiederverwendung von `ConsoleTextEditor` oder einer alternativen Editor-Komponente;
- eigene Aktionen:
  - Kompilieren;
  - Regelset prüfen;
  - mit Transferdatei testen;
  - speichern;
  - generiertes Modell anzeigen;
- keine allgemeine „beliebiges Skript ausführen“-Semantik.

### 17.5 Trennung von Produktivlauf und Werkstatt

Eine in der Werkstatt bearbeitete Datei muss gespeichert und anschließend durch den normalen Rule Compiler geladen werden.

Die Werkstatt darf keinen alternativen Produktionspfad einführen.

---

## 18. Sicherheit und Vertrauensmodell

### 18.1 Klare Aussage

Groovy-Code ist Programmcode, keine sichere deklarative Konfiguration.

Eine Regel kann grundsätzlich:

- Dateien lesen und schreiben;
- Netzwerkverbindungen öffnen;
- Prozesse starten;
- Umgebungsvariablen lesen;
- Java-Klassen verwenden;
- Endlosschleifen ausführen;
- Speicher verbrauchen;
- die JVM beeinflussen.

### 18.2 MVP-Vertrauensmodell

Die erste Version unterstützt ausschließlich lokal ausgewählte, vertrauenswürdige Regeldateien.

Vor der ersten Ausführung einer neuen Datei:

```text
Groovy-Prüfregeln sind ausführbarer Programmcode.
Führen Sie nur Dateien aus vertrauenswürdigen Quellen aus.
```

Optional Checkbox:

```text
Diese Regeldatei als vertrauenswürdig markieren
```

Vertrauen anhand von:

- kanonischem Pfad;
- Inhalts-Hash;
- Zeitstempel nur als Zusatzsignal.

Bei Inhaltsänderung erneute Bestätigung.

### 18.3 Verbot von `@Grab`

Standardmässig:

- keine dynamischen Downloads;
- keine impliziten externen Abhängigkeiten;
- reproduzierbare Ausführung;
- offline-fähig.

### 18.4 Spätere Prozessisolation

Langfristiges Ziel:

```text
Desktop-JVM
  → Validation Request
  → separater Worker-Prozess
  → Result Events
```

Vorteile:

- Worker kann beendet werden;
- JVM-Absturz betrifft nicht die GUI;
- Speicherlimit;
- Timeout;
- saubererer Classpath;
- bessere Isolation.

Die Architektur des MVP muss einen späteren Worker erlauben.

### 18.5 Keine falsche Sandbox-Zusage

Eine in-process Groovy-Ausführung darf nie als „sandboxed“ bezeichnet werden.

---

## 19. ClassLoader und Ressourcen

### 19.1 Eigener ClassLoader pro Kompilierung oder Rule Set

```java
try (GroovyClassLoader loader = new GroovyClassLoader(parent, config)) {
    // compile
}
```

Zu beachten:

- Closures und Klassen benötigen den Loader während des Validierungslaufs.
- Daher nicht direkt nach dem Kompilieren schließen.
- `PreparedAdditionalValidation.close()` schließt Loader und Ressourcen nach dem Lauf.

### 19.2 Keine Leaks

Tests müssen wiederholte Validierungen ausführen und prüfen:

- keine unbegrenzte Zunahme von geladenen Klassen;
- temporäre Dateien werden entfernt;
- Dateien bleiben unter Windows nicht gesperrt;
- keine statischen Referenzen auf Scriptklassen;
- keine Listener-Leaks.

### 19.3 Caching

MVP: optional ohne Cache.

Später:

```text
Cache-Key =
  SHA-256(
    rule contents
    + engine version
    + Groovy version
    + model signature
  )
```

Cache darf nur immutable Ergebnisse enthalten.

---

## 20. Diagnosemodell

### 20.1 `Diagnostic`

```java
public record Diagnostic(
        DiagnosticSeverity severity,
        DiagnosticStage stage,
        String code,
        String message,
        Optional<Path> file,
        OptionalInt line,
        OptionalInt column,
        Optional<RuleId> ruleId,
        Optional<Throwable> cause
) {
}
```

### 20.2 Stufen

```java
public enum DiagnosticStage {
    RULE_LOADING,
    GROOVY_COMPILATION,
    DSL_VALIDATION,
    TARGET_MODEL_RESOLUTION,
    INTERLIS_MODEL_GENERATION,
    INTERLIS_MODEL_COMPILATION,
    RULE_EXECUTION,
    VALIDATION_INTEGRATION
}
```

### 20.3 Benutzeranzeige

Primär:

```text
catalog-rules.groovy:18
Regel "identifier-unique"

Unbekannte Eigenschaft "identifire".
Meinten Sie "identifier"?
```

Technische Details einklappbar:

- Exception-Klasse;
- Stacktrace;
- generiertes Modell;
- Engine-Version;
- Hash;
- Modellpfade.

### 20.4 Exit- und Laufstatus

Mindestens:

```java
SUCCESS
VALIDATION_FAILED
RULE_CONFIGURATION_FAILED
RULE_EXECUTION_FAILED
VALIDATOR_FAILED
CANCELLED
```

---

## 21. Teststrategie

### 21.1 Testpyramide

1. Unit-Tests.
2. Komponenten-Tests.
3. Integrationstests mit ili2c/iox-ili/ilivalidator.
4. GUI-Tests, soweit im Projekt üblich.
5. End-to-End-Smoke-Tests.
6. Packaging-Tests.

### 21.2 Unit-Tests

Für:

- `RuleId`;
- RuleSet-Validierung;
- DSL-Builder;
- Name-Mangling;
- Hash-Bildung;
- Meldungsplatzhalter;
- Objektwrapper;
- Zahl-/Datum-Konvertierung;
- Kontext-Indizes;
- Diagnosemapping;
- temporäre Ressourcen;
- Konfigurationsserialisierung.

### 21.3 Compiler-Tests

- gültiges leeres Skript;
- eine Regel;
- mehrere Regeln;
- Syntaxfehler;
- unbekannte DSL-Methode;
- fehlender `check`;
- doppelte ID;
- ungültige ID;
- mehrere Dateien;
- Helper-Methode;
- importierte Java-Klasse;
- verbotenes `@Grab`;
- UTF-8 und Umlaute;
- Closure mit einem Parameter;
- Closure mit zwei Parametern;
- Ausnahme im Top-Level-Code.

### 21.4 Generator-Tests

Golden-Master-Tests für generierte `.ili`-Dateien:

- eine Klasse;
- mehrere Klassen;
- mehrere Topics;
- zwei Regeln auf gleicher Klasse;
- Sonderzeichen in IDs;
- lange Namen;
- Kollisionen;
- 2.3;
- 2.4;
- Meldungs-Metaattribute;
- Warning versus Error, sofern unterstützt.

Golden Masters nur verwenden, wenn sie lesbar und bewusst gepflegt werden. Zusätzlich semantisch mit ili2c kompilieren.

### 21.5 Integrationstests

Jedes Beispiel enthält:

```text
model.ili
valid.xtf
invalid.xtf
rules.groovy
expected-errors.*
README.md
```

Der Test muss:

1. Modell kompilieren.
2. Regeldatei kompilieren.
3. Zusatzmodell generieren.
4. ungültige Datei validieren;
5. erwartete Fehler prüfen;
6. gültige Datei validieren;
7. keine unerwarteten Fehler prüfen.

### 21.6 Performance-Tests

Mindestens:

- 100;
- 10 000;
- 100 000 Objekte, soweit CI-tauglich;
- Eindeutigkeitsregel mit Index;
- naive Implementierung als Negativvergleich;
- mehrere Regeln;
- wiederholte Läufe.

Messgrößen:

- Vorbereitung;
- Modellkompilierung;
- Datenvalidierung;
- Speichernutzung;
- Indexaufbau;
- Regelaufrufe.

Keine harten plattformabhängigen Zeitlimits als alleinige Akzeptanz. Regressionen relativ dokumentieren.

### 21.7 Nebenläufigkeit

Falls Desktop mehrere Läufe parallel zulässt:

- zwei Regelsets;
- gleiche Regel-ID in beiden Läufen;
- verschiedene Modelle;
- keine Registry-Vermischung;
- getrennte temporäre Verzeichnisse.

Falls Parallelität nicht unterstützt wird, muss dies dokumentiert und in der UI verhindert werden.

### 21.8 GUI-Tests

- Datei hinzufügen;
- Datei entfernen;
- aktivieren/deaktivieren;
- ungültige Regel anzeigen;
- Konfiguration speichern/laden;
- Dialog abbrechen;
- Validierung ohne Regeln;
- Validierung mit Regeln;
- lange Dateinamen;
- fehlende Datei;
- geänderte Datei;
- Vertrauenswarnung.

### 21.9 Plattformen

CI nach bestehender Projektunterstützung, bevorzugt:

- macOS ARM64;
- Linux x64;
- Windows x64.

Besonders testen:

- Dateisperren auf Windows;
- Pfade mit Leerzeichen;
- Nicht-ASCII-Pfade;
- temporäre Verzeichnisse;
- systemabhängige Zeilenenden.

---

## 22. Dokumentationsstruktur

```text
docs/
├── groovy-validation/
│   ├── index.md
│   ├── quickstart.md
│   ├── gui.md
│   ├── rule-files.md
│   ├── dsl-reference.md
│   ├── object-api.md
│   ├── context-api.md
│   ├── messages.md
│   ├── parameters.md
│   ├── performance.md
│   ├── security.md
│   ├── troubleshooting.md
│   ├── ide-intellij.md
│   ├── ide-eclipse-sts.md
│   ├── ide-vscode.md
│   ├── generated-model.md
│   └── migration-and-versioning.md
├── development/
│   ├── current-architecture.md
│   ├── groovy-validation-architecture.md
│   ├── extending-the-dsl.md
│   ├── testing.md
│   └── release-checklist.md
└── examples/
    └── index.md
```

### 22.1 Quickstart-Anforderung

Der Quickstart darf höchstens folgende Nutzeraktionen benötigen:

1. Beispieldatei herunterladen oder mit Anwendung erzeugen.
2. Transferdatei auswählen.
3. Regeldatei auswählen.
4. „Validieren“ drücken.

Er muss die erwartete Fehlermeldung als Screenshot oder Text zeigen.

### 22.2 Jedes Beispiel muss ausführbar sein

Keine isolierten Codefragmente ohne Modell und Testdaten.

Jedes Beispiel erhält:

- vollständige Regeldatei;
- vollständiges INTERLIS-Modell;
- gültige Transferdatei;
- ungültige Transferdatei;
- erwartete Ausgabe;
- Ausführung über GUI;
- optional Ausführung über Test- oder CLI-Harness;
- Erklärung Zeile für Zeile;
- typische Fehler.

---

## 23. Beispielkatalog

### Beispiel 01: Pflichtwert

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }
}
```

### Beispiel 02: Textlänge

```groovy
rules {
    mandatory('title-length') {
        on 'Example.Topic.Dataset'
        message 'Der Titel muss mindestens fünf Zeichen enthalten.'

        check { self ->
            def title = self.text('title')
            title == null || title.trim().length() >= 5
        }
    }
}
```

### Beispiel 03: Bedingte Pflicht

```groovy
rules {
    mandatory('publication-date') {
        on 'Example.Topic.Dataset'
        message 'Publizierte Datensätze benötigen ein Publikationsdatum.'

        where { self ->
            self.enumValue('status') == 'published'
        }

        check { self ->
            self.date('publicationDate') != null
        }
    }
}
```

### Beispiel 04: Zahlenvergleich

```groovy
rules {
    mandatory('minimum-not-greater-than-maximum') {
        on 'Example.Topic.Measurement'
        message 'Der Minimalwert darf nicht größer als der Maximalwert sein.'

        check { self ->
            def min = self.number('minimum')
            def max = self.number('maximum')
            min == null || max == null || min <= max
        }
    }
}
```

### Beispiel 05: Mehrere Klassen

```groovy
def resources = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries',
    'Catalog.Topic.DatasetIssue'
]

rules {
    mandatory('identifier-present') {
        on resources
        message 'Der Identifier fehlt.'
        check { self -> self.text('identifier') != null }
    }
}
```

### Beispiel 06: Existenz in anderer Klasse

```groovy
rules {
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

### Beispiel 07: Eindeutigkeit in einer Klasse

```groovy
rules {
    mandatory('identifier-unique') {
        on 'Catalog.Topic.Dataset'
        message 'Der Identifier {identifier} ist nicht eindeutig.'

        check { self, ctx ->
            def identifier = self.text('identifier')
            identifier == null ||
                ctx.unique(
                    ['Catalog.Topic.Dataset'],
                    'identifier',
                    identifier
                )
        }
    }
}
```

### Beispiel 08: Eindeutigkeit über mehrere Klassen

```groovy
def resources = [
    'Catalog.Topic.Dataset',
    'Catalog.Topic.DatasetSeries',
    'Catalog.Topic.DatasetIssue'
]

rules {
    mandatory('resource-identifier-unique') {
        on resources
        message 'Der Identifier {identifier} ist in den Ressourcen nicht eindeutig.'

        check { self, ctx ->
            def identifier = self.text('identifier')
            identifier == null ||
                ctx.unique(resources, 'identifier', identifier)
        }
    }
}
```

### Beispiel 09: Strukturen

```groovy
rules {
    mandatory('distribution-download-url') {
        on 'Catalog.Topic.Dataset'
        message 'Jede Distribution benötigt eine Download-URL.'

        check { self ->
            self.structures('distributions').every {
                it.text('downloadUrl') != null
            }
        }
    }
}
```

### Beispiel 10: Wiederverwendbare Hilfsmethode

```groovy
boolean blank(String value) {
    value == null || value.trim().isEmpty()
}

rules {
    mandatory('title-and-description') {
        on 'Catalog.Topic.Dataset'
        message 'Titel und Beschreibung müssen ausgefüllt sein.'

        check { self ->
            !blank(self.text('title')) &&
            !blank(self.text('description'))
        }
    }
}
```

### Beispiel 11: Warnung

```groovy
rules {
    warning('contact-recommended') {
        on 'Catalog.Topic.Dataset'
        message 'Eine Kontaktstelle wird empfohlen.'

        check { self ->
            self.text('contactPoint') != null
        }
    }
}
```

### Beispiel 12: Fehler in einer Regel

Bewusst fehlerhaft:

```groovy
rules {
    mandatory('broken') {
        on 'Catalog.Topic.Dataset'
        message 'Test'
        check { self -> self.identifire }
    }
}
```

Dokumentiert wird:

- erwartete Compiler- oder Laufzeitdiagnose;
- Datei;
- Zeile;
- Regel-ID;
- Korrektur.

### Beispiel 13: Große Datenmenge und Index

Demonstriert:

- 100 000 Objekte;
- `ctx.unique`;
- dokumentierter Indexaufbau;
- Performancevergleich.

### Beispiel 14: INTERLIS 2.3

Vollständiges 2.3-Modell und XTF/ITF, soweit passend.

### Beispiel 15: INTERLIS 2.4

Vollständiges 2.4-Modell und Transferdatei.

---

## 24. IDE-Unterstützung

### 24.1 Grundsatz

Die DSL-Klassen müssen als normale Abhängigkeit verfügbar sein.

### 24.2 IntelliJ IDEA

Unterstützung durch:

- `@DelegatesTo`;
- `@ClosureParams`;
- Java-/GroovyDoc;
- generische Typen;
- optional generierte Modell-API.

### 24.3 Eclipse/STS

Unterstützung durch:

- statische DSL-API;
- Groovy-Eclipse;
- optional `.dsld` als Ergänzung.

Die `.dsld` darf nicht die einzige Quelle der Typinformation sein.

### 24.4 VS Code

Dokumentiere eine robuste Schreibweise mit expliziten Typen:

```groovy
check { IliObject self, ValidationContext ctx ->
    self.text('identifier') != null
}
```

### 24.5 Spätere generierte Modell-API

Beispiel:

```groovy
import static generated.CatalogModel.*

rules {
    mandatory('identifier-present') {
        on Dataset

        check { DatasetObject self, ValidationContext ctx ->
            self.identifier != null
        }
    }
}
```

Dies ist eine spätere Phase und nicht Voraussetzung für den MVP.

---

## 25. Phasenplan

Jede Phase endet mit einem nutzbaren Produkt, automatisierten Tests und Dokumentation.

---

### Phase 0: Repository- und Architekturaufnahme

**Produkt:** unveränderte Anwendung plus belastbare Integrationsdokumentation.

#### Aufgaben

- Repository analysieren.
- Build lokal ausführen.
- Tests ausführen.
- Anwendung starten.
- bestehenden Validierungsfluss dokumentieren.
- reale Integrationspunkte identifizieren.
- Versionen dokumentieren.
- Risiken und Abweichungen erfassen.

#### Tests

- bestehende Test-Suite;
- manueller Smoke-Test;
- reproduzierbarer Build.

#### Dokumentation

- `current-architecture.md`;
- aktualisierte Entwicklungsanleitung.

#### Definition of Done

- Keine fachliche Änderung.
- Alle Ausgangstests grün.
- Architekturbericht reviewbar.

---

### Phase 1: Regelmodell und Groovy-Compiler als isolierte Bibliothek

**Produkt:** Java-API, die eine `.groovy`-Datei in ein validiertes `RuleSet` kompiliert.

Noch keine ilivalidator- und GUI-Integration.

#### Umfang

- `RuleId`;
- `RuleDefinition`;
- `RuleSet`;
- `RuleSource`;
- DSL-Builder;
- `ValidationRuleScript`;
- `GroovyRuleCompiler`;
- Compilerdiagnosen;
- Verbot doppelter IDs;
- erste `mandatory`-Regel;
- `on`, `message`, `check`;
- ein oder zwei Closure-Parameter.

#### Testbarer API-Aufruf

```java
RuleCompilationResult result =
        compiler.compile(Path.of("rules.groovy"));
```

#### Tests

- mindestens alle Compiler-Tests aus Abschnitt 21.3;
- Mutation oder hohe Branch-Coverage für Buildervalidierung;
- Ressourcenfreigabe.

#### Dokumentation

- Mini-Quickstart für die Bibliothek;
- DSL-Minimalreferenz;
- drei kleine Regeldateien.

#### Definition of Done

- Regeldatei wird reproduzierbar kompiliert.
- Fehler enthalten Datei und Zeile.
- Kein ilivalidator erforderlich.
- Bibliothek ist unabhängig testbar.

---

### Phase 2: Objektwrapper und direkte Regelausführung im Test-Harness

**Produkt:** Ein kleines Test-Harness kann eine kompilierte Regel gegen ein einzelnes `IomObject` ausführen.

Noch keine generierten INTERLIS-Constraints.

#### Umfang

- `IliObject`;
- Text, Zahl, Enum, Datum;
- `RuleEvaluationResult`;
- `where`;
- `ValidationContext` als minimale In-Memory-Implementierung;
- verständliche Ausführungsfehler.

#### Test-Harness

```java
RuleTestResult result = ruleTester.test(
        ruleSet,
        testObjects,
        "Example.Topic.Dataset");
```

#### Tests

- alle Datentypen;
- undefinierte Werte;
- falsche Attribute;
- Exception in Closure;
- `where`;
- mehrere Objekte;
- einfache Existenzprüfung.

#### Dokumentation

- Objekt-API;
- Kontext-Grundlagen;
- Beispiele 01 bis 06.

#### Definition of Done

- Anwender können Regeln mit Testobjekten testen.
- Fehler sind nachvollziehbar.
- Keine GUI nötig.
- Keine Abhängigkeit von einem vollständigen Datenvalidierungslauf.

---

### Phase 3: INTERLIS-Modellgenerator

**Produkt:** Aus einem `RuleSet` und einem kompilierten Fachmodell wird ein gültiges zusätzliches INTERLIS-Modell erzeugt.

Noch keine produktive Ausführung der Groovy-Funktion in ilivalidator.

#### Umfang

- Zielklassenauflösung über `TransferDescription`;
- Modell-/Topic-Gruppierung;
- deterministische Namen;
- Name-Mangling;
- Imports;
- Views/Projektionen;
- Constraints mit `check(ruleId)`;
- Runtime-Modell;
- 2.3 und/oder 2.4 nach bestätigter Machbarkeit;
- Kompilierung mit ili2c.

#### Tests

- Golden Masters;
- ili2c-Kompilierung;
- mehrere Modelle;
- mehrere Topics;
- ungültige Zielklasse;
- Kollisionen;
- reproduzierbarer Hash.

#### Dokumentation

- Aufbau des generierten Modells;
- Debugging;
- Beispielausgaben.

#### Definition of Done

- Jedes unterstützte Beispiel erzeugt ein kompilierbares Zusatzmodell.
- Ungültige Ziele werden vor Datenvalidierung erkannt.
- Modell kann als Datei inspiziert werden.

---

### Phase 4: End-to-End-Integration mit ilivalidator ohne GUI

**Produkt:** Ein Integrationstest oder kleines CLI-Harness validiert XTF-Dateien mit Groovy-Regeln über den normalen ilivalidator-Mechanismus.

Dies ist der erste vollständige technische Durchstich.

#### Umfang

- `GroovyCheckIoxPlugin`;
- Rule Registry in `Settings`;
- Custom-Function-Registrierung;
- temporäres Modellverzeichnis;
- `additionalModels`;
- `PreparedAdditionalValidation`;
- Ressourcen-Lifecycle;
- Mapping auf normale Validierungsergebnisse.

#### End-to-End-Beispiel

```text
model.ili + invalid.xtf + rules.groovy
→ ilivalidator
→ erwarteter Fehler "Der Titel fehlt."
```

#### Tests

- gültige Datei;
- ungültige Datei;
- mehrere Regeln;
- mehrere Klassen;
- `where`;
- technische Exception;
- fehlende Registry;
- wiederholte Läufe;
- parallele Läufe, falls erlaubt.

#### Dokumentation

- Architekturdiagramm;
- Integrationsdetails;
- manuelle Ausführung über Test-Harness.

#### Definition of Done

- Die Regel wird nachweislich als ilivalidator-Constraint ausgeführt.
- Normale ilivalidator-Ausgabe enthält den erwarteten Fehler.
- Kein globaler Registry-Zustand.
- Alle Ressourcen werden geschlossen.

---

### Phase 5: Minimalintegration in ilivalidator-desktop

**Produkt:** Benutzer können im bestehenden Desktop-Workflow eine Groovy-Datei auswählen und mitvalidieren.

#### Umfang

- ein Dateiauswahlfeld oder kompakter erster Dialog;
- Regeldatei in `ValidationRequest`;
- Provider in bestehender Orchestrierung;
- Validierung im vorhandenen Hintergrund-Thread;
- Anzeige von Compiler- und Modellfehlern;
- bestehender Ablauf ohne Regeln unverändert.

#### Bewusst noch nicht

- mehrere komfortabel verwaltete Dateien;
- Persistenz komplexer Regelsets;
- Regelwerkstatt;
- generierte typisierte Modell-API.

#### Tests

- GUI-Smoke-Test;
- ohne Regeldatei;
- gültige Regeldatei;
- ungültige Regeldatei;
- fehlende Datei;
- Abbruch;
- erneuter Lauf.

#### Dokumentation

- GUI-Quickstart;
- Beispiel 01 als Download;
- Sicherheitswarnung.

#### Definition of Done

- Erste Regel kann von einem normalen Anwender ohne Kommandozeile ausgeführt werden.
- Bestehende Validierung bleibt vollständig funktionsfähig.
- Fehlermeldung ist verständlich.

---

### Phase 6: Vollständiger Regeldialog, Persistenz und Diagnose

**Produkt:** Alltagstaugliche Verwaltung mehrerer Regeldateien.

#### Umfang

- Dialog „Zusätzliche Prüfregeln“;
- Tabelle mit Status;
- aktiv/deaktiviert;
- Hinzufügen/Entfernen;
- „Prüfen“;
- Speichern in Anwendungskonfiguration;
- Erkennen geänderter Dateien;
- Vertrauensbestätigung;
- detaillierte Diagnose;
- generiertes Modell anzeigen;
- temporäre Artefakte behalten.

#### Tests

- Persistenz;
- Konfigurationsmigration;
- mehrere Dateien;
- doppelte IDs über Dateien;
- geänderte Datei;
- Vertrauens-Hash;
- Dateipfade;
- Windows-Locks.

#### Dokumentation

- vollständige GUI-Anleitung;
- Troubleshooting;
- Sicherheit.

#### Definition of Done

- Funktion ist für wiederkehrende Desktop-Nutzung geeignet.
- Mehrere Regeldateien sind beherrschbar.
- Diagnose ist supportfähig.

---

### Phase 7: Objektübergreifende Regeln und Performance-Indizes

**Produkt:** Effiziente Existenz- und Eindeutigkeitsprüfungen auch bei großen Datenmengen.

#### Umfang

- vollständiger `ValidationContext`;
- `exists`;
- `count`;
- `unique`;
- Indizes;
- mehrere Klassen;
- Referenzen, soweit sicher verfügbar;
- Performance-Metriken;
- Cache pro Lauf.

#### Tests

- Beispiele 06 bis 09;
- große Datenmengen;
- Vergleich mit Referenzresultat;
- keine O(n²)-Regression für Standard-Unique;
- Speicherfreigabe.

#### Dokumentation

- Performance-Leitfaden;
- gute und schlechte Regelmuster;
- komplexe Beispiele.

#### Definition of Done

- Eindeutigkeit über mehrere Ressourcenklassen funktioniert.
- Performance ist dokumentiert und angemessen.
- API bleibt einfach.

---

### Phase 8: IDE-fähiges Regelprojekt und generierte Modell-API

**Produkt:** Assistent beziehungsweise Gradle-Vorlage für größere, typisierte Regelprojekte.

#### Umfang

- Projektvorlage;
- DSL-Abhängigkeit;
- Beispieltests;
- optional Generator aus `TransferDescription`;
- `IliClassRef`;
- typisierte Objektwrapper;
- IntelliJ-/STS-Dokumentation.

#### GUI-Aktion

```text
Datei → Neues Prüfregelprojekt …
```

oder:

```text
Zusätzliche Prüfregeln → Beispielprojekt erstellen …
```

#### Tests

- generiertes Projekt baut;
- Beispielregel kompiliert;
- Modelländerung regeneriert API;
- keine veralteten generierten Klassen.

#### Dokumentation

- IDE-Anleitungen;
- Projektstruktur;
- Generatoroptionen.

#### Definition of Done

- Ein erzeugtes Projekt lässt sich ohne manuelle Classpath-Arbeit öffnen und testen.
- Completion funktioniert mindestens in IntelliJ IDEA nachvollziehbar.

---

### Phase 9: Groovy-Regelwerkstatt

**Produkt:** Integrierter Editor/Playground zum Entwickeln und Testen einfacher Regeln.

#### Stufe 9A

Separate eingebettete Groovy Console mit vorbereiteten Bindings.

#### Stufe 9B

Spezialisierter Editor auf Basis einer geeigneten Komponente.

#### Umfang

- Datei öffnen/speichern;
- Syntaxhervorhebung;
- kompilieren;
- gegen ausgewählte Transferdatei testen;
- Diagnose;
- generiertes Modell ansehen;
- keine alternative Produktionsausführung.

#### Tests

- Editor-Lifecycle;
- Save/Discard;
- Compilerfehler-Hyperlinks;
- keine dauerhafte Umleitung von `System.out`;
- mehrere Fenster;
- Schließen der Anwendung.

#### Dokumentation

- Regelwerkstatt;
- Grenzen gegenüber IDE;
- Sicherheitswarnung.

#### Definition of Done

- Einfache Regel kann vollständig innerhalb der Anwendung entwickelt und getestet werden.
- Produktivlauf verwendet weiterhin den normalen Rule Compiler.

---

### Phase 10: Separater Worker-Prozess

**Produkt:** Robuste, abbrechbare und besser isolierte Regelausführung.

#### Umfang

- Worker-Protokoll;
- Prozessstart;
- Ereignisstream;
- Timeout;
- Abbruch;
- Speicheroption;
- Crash-Diagnose;
- Version-Handshake;
- plattformübergreifendes Packaging.

#### Tests

- Endlosschleife;
- `System.exit`;
- OutOfMemory-Simulation, soweit praktikabel;
- Worker-Crash;
- Benutzerabbruch;
- GUI bleibt stabil;
- temporäre Dateien werden aufgeräumt.

#### Dokumentation

- Prozessarchitektur;
- Sicherheitsverbesserung;
- Fehlersuche.

#### Definition of Done

- Fehlhaftes Skript kann die Desktop-JVM nicht beenden.
- Lauf kann zuverlässig abgebrochen werden.
- Resultate bleiben mit In-Process-Version kompatibel.

---

## 26. Versions- und Kompatibilitätsstrategie

### 26.1 DSL-Version

Jede Rule Engine hat eine semantische DSL-Version:

```text
1.0
```

Optional in Regeldatei:

```groovy
dslVersion '1.0'
```

Oder über Projekt-/Konfigurationsmetadaten.

### 26.2 Rückwärtskompatibilität

- Patch-Versionen dürfen bestehende Regeln nicht brechen.
- Minor-Versionen dürfen additive DSL-Funktionen liefern.
- Breaking Changes erfordern neue Major-Version.
- Deprecations mit klarer Warnung und Migrationsanleitung.

### 26.3 Groovy-Version

Die Groovy-Version wird durch die Desktop-Anwendung kontrolliert.

Regeldateien dürfen nicht von einer lokal installierten Groovy-Version abhängen.

### 26.4 Engine-Metadaten

Diagnose und exportierte Artefakte enthalten:

- Desktop-Version;
- Engine-Version;
- DSL-Version;
- Groovy-Version;
- ilivalidator-Version;
- iox-ili-Version;
- ili2c-Version;
- Regelset-Hash.

---

## 27. Logging und Datenschutz

- Keine Regeldateiinhalte ungefragt in Logs schreiben.
- Dateipfade können sensible Informationen enthalten; technische Logs konfigurierbar.
- Keine Transferdaten vollständig protokollieren.
- Bei Regelfehlern nur benötigte Objekt-ID, Tag und relevante Werte.
- Stacktraces nur in technischer Detailansicht.
- Keine Telemetrie ohne ausdrückliche Projektentscheidung.

---

## 28. Coding-Regeln für den Agenten

1. Keine erfundenen Klassen aus dem Repository verwenden.
2. Phase 0 zuerst abschließen.
3. Bestehenden Stil und Build respektieren.
4. Kleine Commits pro funktionalem Schritt.
5. Keine GUI-Logik in Engineklassen.
6. Keine statischen globalen Registries.
7. Keine Catch-all-Blöcke, die Fehler verschlucken.
8. `Throwable` nur an klar begründeten Integrationsgrenzen abfangen.
9. Öffentliche APIs dokumentieren.
10. Jede neue Benutzerfunktion erhält mindestens einen End-to-End-Test.
11. Testdaten klein und lesbar halten.
12. Performancebeispiele getrennt von normalen Unit-Tests.
13. Temporäre Dateien immer über eine dedizierte Abstraktion verwalten.
14. Benutzertexte zentralisieren beziehungsweise vorhandenes i18n-System verwenden.
15. Deutsche und, falls bestehend, englische UI-Texte pflegen.
16. Keine Netzwerkabhängigkeit in Tests.
17. Keine `@Grab`-Downloads.
18. Keine automatische Ausführung einer Regel allein durch Auswahl oder Vorschau.
19. Validierung nicht auf dem Swing Event Dispatch Thread ausführen.
20. Abbruchsignale respektieren.
21. Alle offenen Designentscheidungen als ADR dokumentieren.

---

## 29. Architecture Decision Records

Mindestens folgende ADRs:

```text
docs/development/adr/
├── 0001-groovy-as-rule-language.md
├── 0002-generated-additional-interlis-model.md
├── 0003-single-generic-interlis-function.md
├── 0004-rule-registry-via-settings.md
├── 0005-in-process-trust-model.md
├── 0006-object-access-api.md
├── 0007-rule-context-indexing.md
└── 0008-future-worker-process.md
```

Jedes ADR enthält:

- Kontext;
- Entscheidung;
- Alternativen;
- Konsequenzen;
- Status.

---

## 30. Offene Fragen

Diese Fragen müssen während Phase 0 bis spätestens vor der jeweils betroffenen Phase geklärt und dokumentiert werden.

### 30.1 Repository und Plattform

1. Welche Java-Version verwendet `ilivalidator-desktop` aktuell?
2. Welche ilivalidator-/iox-ili-/ili2c-Versionen sind eingebunden?
3. Welche Betriebssysteme und Packaging-Formate sind offiziell unterstützt?
4. Ist die Anwendung ein Fat JAR, `jpackage`-Image oder etwas anderes?
5. Gibt es bereits ein Konfigurationsmodell für zusätzliche Modelle oder Plugins?
6. Unterstützt die Anwendung mehrere parallele Validierungen?
7. Wie funktioniert der bestehende Abbruch?

### 30.2 INTERLIS-Modellgenerierung

8. Benötigt das Runtime-Modell separate Varianten für 2.3 und 2.4?
9. Welche View-Syntax ist für alle Zielmodelle zuverlässig?
10. Können Constraints auf Projektionen in allen relevanten Modellvarianten verwendet werden?
11. Wie werden Klassen aus mehreren Topics gruppiert?
12. Wie werden Erweiterungen, abstrakte Klassen und Strukturen behandelt?
13. Können Regeln direkt auf Associations oder Structures zielen?
14. Welche Metaattribute verwendet ilivalidator genau für Namen und lokalisierte Meldungen?
15. Wie wird Warning-Semantik modelliert?

### 30.3 Funktionssemantik

16. Wie bildet iox-ili undefinierte Funktionsresultate ab?
17. Soll `where == false` als `true` oder als Skip zurückgegeben werden?
18. Was geschieht bei Ausnahme in einer Regel?
19. Soll eine technische Regel-Ausnahme den ganzen Lauf abbrechen?
20. Kann eine Regel eigene Meldungsparameter an ilivalidator übergeben, oder müssen Werte aus dem Objekt interpoliert werden?
21. Wird für jede Auswertung eine neue Funktionsinstanz erzeugt, und welche Performancefolgen hat dies?
22. Welche Objekte stehen im verwendeten ObjectPool tatsächlich zur Verfügung?

### 30.4 Datenzugriff

23. Wie werden Objekte aus mehreren Transferdateien unterschieden?
24. Sind alle Objekte vor der Constraint-Auswertung zugänglich?
25. Welche Auswirkungen hat Single-Pass-Validierung?
26. Wie werden externe Referenzen behandelt?
27. Welche Referenzdatenmechanismen sollen sichtbar gemacht werden?
28. Sollen Regeln Zugriff auf Dateiname und Basket-ID erhalten?
29. Wie werden INTERLIS-Strukturen zuverlässig gewrappt?
30. Welche Geometrietypen sollen später unterstützt werden?

### 30.5 DSL und IDE

31. Soll `@CompileStatic` standardmässig aktiv sein?
32. Soll dynamisches Groovy weiterhin erlaubt sein?
33. Sind explizite Typen in Closures empfohlen oder verpflichtend?
34. Wird eine `.dsld` für Eclipse gepflegt?
35. Soll die generierte Modell-API Java oder Groovy sein?
36. Wie wird die Modell-API bei Repository-Modellen erzeugt?
37. Wie wird verhindert, dass generierte API und echtes Modell auseinanderlaufen?

### 30.6 Sicherheit

38. Reicht ein Vertrauensdialog im ersten Release?
39. Sollen bestimmte AST-Konstrukte blockiert werden?
40. Soll Netzwerkzugriff organisatorisch oder technisch eingeschränkt werden?
41. Wann wird der Worker-Prozess verpflichtend?
42. Soll der Worker eine reduzierte Java-Modulmenge verwenden?
43. Wie werden Timeouts konfiguriert?
44. Wie wird ein geändertes, bereits vertrautes Skript erkannt?

### 30.7 GUI

45. Wo passt der kompakte Regelbereich in das aktuelle Hauptfenster?
46. Welche bestehende Resultatkomponente kann Diagnosen aufnehmen?
47. Gibt es bereits ein Dialogmuster für Dateilisten?
48. Wie werden Konfigurationen heute gespeichert?
49. Soll die Regelzuordnung pro Validierungskonfiguration oder global gelten?
50. Soll eine Regeldatei automatisch neu geladen werden, wenn sie sich ändert?
51. Soll die Anwendung vor der Validierung automatisch „Prüfen“ ausführen?
52. Wird ein eingebauter Editor wirklich benötigt oder reicht „In externer Anwendung öffnen“?

### 30.8 Lizenz und Distribution

53. Ist die Lizenz des Groovy-Console-Moduls mit der Distribution kompatibel?  
    Erwartung: Apache License 2.0, aber im Projekt konkret prüfen.
54. Welche zusätzlichen Groovy-Module werden benötigt?
55. Wie stark wächst das Distributionsartefakt?
56. Müssen Lizenztexte oder NOTICE-Dateien ergänzt werden?
57. Sind native Images oder restriktive Runtime-Images geplant?

---

## 31. Mindestlieferumfang des ersten produktiven Releases

Ein Release gilt als erster produktiver Stand, wenn mindestens Phase 0 bis Phase 6 abgeschlossen sind.

Es enthält:

- Groovy Rule Compiler;
- DSL mit `mandatory`, `on`, `message`, `where`, `check`;
- Objektzugriff für zentrale Datentypen;
- generiertes Zusatzmodell;
- iox-ili-Funktionsadapter;
- Integration in den normalen ilivalidator-Lauf;
- Auswahl mehrerer Regeldateien;
- Persistenz;
- verständliche Diagnose;
- Sicherheitswarnung;
- mindestens acht vollständige Beispiele;
- Quickstart;
- DSL-Referenz;
- Entwicklerdokumentation;
- Tests auf allen unterstützten Plattformen.

Objektübergreifende Eindeutigkeit kann je nach Priorität bereits im ersten Release enthalten sein. Falls nicht, muss klar dokumentiert sein, dass Phase 7 folgt.

---

## 32. Globale Definition of Done

Eine Phase oder das Gesamtprojekt ist nur fertig, wenn:

- Code kompiliert ohne Warnungen, die durch neue Änderungen verursacht werden;
- alle Tests grün sind;
- neue APIs dokumentiert sind;
- ein vollständiges Beispiel existiert;
- Fehlerfälle getestet sind;
- die Anwendung ohne Groovy-Regeln unverändert funktioniert;
- keine temporären Dateien zurückbleiben;
- keine ClassLoader-Leaks bekannt sind;
- UI nicht blockiert;
- Abbruch funktioniert;
- Sicherheitsgrenzen dokumentiert sind;
- offene Fragen aktualisiert wurden;
- ein manueller End-to-End-Test dokumentiert ist;
- Release Notes vorhanden sind.

---

## 33. Empfohlene erste Implementierungsreihenfolge

Der Agent soll nicht mit der GUI beginnen.

Empfohlener konkreter Durchstich:

1. Mini-INTERLIS-Modell mit einer Klasse und `title`.
2. gültige und ungültige XTF-Datei.
3. DSL mit genau einer `mandatory`-Regel.
4. Rule Compiler.
5. `IliObject.text`.
6. generiertes Zusatzmodell.
7. generische Funktion.
8. ilivalidator-Integrationstest.
9. technische Diagnose.
10. erst danach Desktop-Dateiauswahl.

Der erste echte End-to-End-Test soll folgende Aussage beweisen:

> Eine zur Laufzeit geladene Groovy-Regel wird über einen generierten INTERLIS-Constraint vom normalen ilivalidator ausgeführt und erzeugt für das erwartete Objekt die erwartete normale Validierungsfehlermeldung.

---

## 34. Referenzlinks

- ilivalidator: <https://github.com/claeis/ilivalidator>
- iox-ili: <https://github.com/claeis/iox-ili>
- ili2c: <https://github.com/claeis/ili2c>
- Apache Groovy: <https://groovy-lang.org/>
- Groovy Console: <https://groovy-lang.org/groovyconsole.html>
- Projekt: <https://codeberg.org/edigonzales/ilivalidator-desktop>

Die konkreten Versionen sind während Phase 0 aus dem Repository zu übernehmen und in der Architektur- und Anwenderdokumentation festzuhalten.
