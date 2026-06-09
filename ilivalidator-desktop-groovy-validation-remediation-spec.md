# Implementierungsspezifikation: Stabilisierung der Groovy-Prüfregeln in `ilivalidator-desktop`

**Zielrepository:** `https://github.com/edigonzales/ilivalidator-desktop`  
**Ausgangsbranch:** `groovy-validation`  
**Ziel:** Produktionsreife, robuste und nachvollziehbare Integration dynamischer Groovy-Prüfregeln in `ilivalidator-desktop`  
**Zielgruppe dieses Dokuments:** LLM-Coding-Agenten und menschliche Reviewer  
**INTERLIS-Werkzeugversionen:** ili2c **5.6.8**, ilivalidator **1.15.0**  
**Status dieses Dokuments:** Verbindliche Umsetzungsspezifikation

---

## 1. Auftrag

Der bestehende Branch `groovy-validation` enthält bereits wesentliche Bausteine für dynamische Groovy-Prüfregeln:

- Groovy-DSL;
- Rule Compiler;
- Regelmodell;
- generiertes INTERLIS-Zusatzmodell;
- ilivalidator-Custom-Function;
- objektübergreifenden `ValidationContext`;
- Trust-Modell;
- GUI zur Verwaltung von Regeldateien;
- Regelwerkstatt;
- typisierte Modell-API-Generierung;
- separaten Worker-Prozess.

Die vorhandene Umsetzung ist konzeptionell vielversprechend, enthält aber mehrere funktionale, architektonische und UX-bezogene Mängel. Der Coding-Agent muss diese Mängel **systematisch und phasenweise** beheben.

Der Agent darf nicht einfach einzelne Symptome patchen. Er muss:

1. die Ausführungspfade vereinheitlichen;
2. die Semantik zwischen In-Process-, Worker-, Test- und Werkstatt-Ausführung angleichen;
3. alle Groovy-Ausführungen unter ein konsistentes Trust- und Lifecycle-Modell stellen;
4. die INTERLIS-Modellauflösung korrekt und kompatibel zu ili2c/ilivalidator behandeln;
5. echte End-to-End-Tests mit realem ili2c und ilivalidator ergänzen;
6. Dead Code, doppelte Zuständigkeiten und irreführende Abstraktionen entfernen;
7. die UI so korrigieren, dass Status, Vertrauen, Gültigkeit und tatsächliche Ausführung klar unterscheidbar sind;
8. nach jeder Phase einen lauffähigen, getesteten Zwischenstand herstellen.

---

## 2. Nicht verhandelbare Regeln für den Coding-Agenten

### 2.1 Keine ungeprüften INTERLIS-Artefakte

Erstellt oder verändert der Agent eine Datei mit einer der folgenden Endungen, muss sie vor Abschluss des Arbeitsschritts extern geprüft werden:

- `.ili`: mit **ili2c 5.6.8**;
- `.xtf`, `.xml` mit INTERLIS-Transferinhalt oder `.itf`: mit **ilivalidator 1.15.0**.

Dies gilt für:

- Testmodelle;
- Testtransferdateien;
- Beispielmodelle;
- Beispieltransferdateien;
- generierte Runtime-Modelle;
- generierte Zusatzmodelle;
- Ressourcen unter `src/test/resources`;
- Ressourcen unter `examples`;
- temporär erzeugte Artefakte, die als erwartete Test-Fixtures committed werden.

Es genügt **nicht**, nur den internen Java-Code des Projekts aufzurufen. Die Prüfung muss zusätzlich mit dem externen ili2c- beziehungsweise ilivalidator-Werkzeug erfolgen.

### 2.2 Verfügbare Werkzeuge

Der Agent soll zuerst die lokal installierten JAR-Dateien verwenden, sofern sie existieren:

```text
/Users/stefan/apps/ili2c-5.6.8/ili2c.jar
/Users/stefan/apps/ilivalidator-1.15.0/ilivalidator-1.15.0.jar
```

Falls diese Dateien nicht existieren, muss der Agent die Werkzeuge aus dem Maven-Repository `https://jars.interlis.ch` beziehen:

```groovy
repositories {
    maven {
        url = uri("https://jars.interlis.ch")
    }
}
```

Relevante Koordinaten:

```text
ch.interlis:ili2c-tool:5.6.8
ch.interlis:ilivalidator:1.15.0
```

Bei Maven-resolvierter Ausführung sind die Main-Klassen zu verwenden:

```text
ch.interlis.ili2c.Main
org.interlis2.validator.Main
```

Der Agent muss die tatsächlich verwendete Werkzeugversion im Testlog festhalten.

### 2.3 Verbindliche CLI-Prüfungen

Beispiel für ein Modell:

```bash
java -jar /Users/stefan/apps/ili2c-5.6.8/ili2c.jar \
  --modeldir "%ILI_DIR;http://models.interlis.ch/;%JAR_DIR" \
  path/to/TestModel.ili
```

Beispiel für eine Transferdatei:

```bash
java -jar /Users/stefan/apps/ilivalidator-1.15.0/ilivalidator-1.15.0.jar \
  --modeldir "path/to/models;http://models.interlis.ch/" \
  --models TestModel \
  path/to/test.xtf
```

Die Werkzeuge liefern bei Erfolg Exit-Code `0`. Jeder andere Exit-Code muss den Build fehlschlagen lassen.

Die Prüfprotokolle sind unter folgender Struktur abzulegen:

```text
build/reports/interlis-validation/
├── ili2c/
│   ├── <fixture-name>.log
│   └── ...
└── ilivalidator/
    ├── <fixture-name>.log
    └── ...
```

### 2.4 Keine erfundenen APIs

Der Agent darf keine Methoden, Settings-Keys oder INTERLIS-Syntax aufgrund blosser Vermutung verwenden.

Vor Verwendung muss er:

- die vorhandene Projektimplementierung prüfen;
- die APIs der tatsächlich verwendeten Versionen prüfen;
- vorhandene Tests und Dokumentation konsultieren;
- bei Unsicherheit einen kleinen reproduzierbaren Test schreiben.

### 2.5 Kleine, abschliessbare Phasen

Jede Phase muss:

- kompilieren;
- alle bestehenden Tests bestehen;
- neue Tests für die Änderung enthalten;
- keine bekannten temporären Dateien hinterlassen;
- eine kurze technische Dokumentation enthalten;
- als eigenständiger Commit abgeschlossen werden können.

Der Agent darf nicht gleichzeitig mehrere grosse Phasen halb implementieren.

### 2.6 Keine stillen Fehler

Verboten sind insbesondere:

```java
catch (Exception ignored) {
}
```

oder:

```java
catch (IOException e) {
    return null;
}
```

Ausnahmen sind nur zulässig, wenn:

- das Ignorieren fachlich begründet ist;
- ein Debug-Log oder Diagnoseeintrag erzeugt wird;
- der Cleanup bestmöglich weitergeführt werden muss;
- der ursprüngliche Fehler nicht verdeckt wird.

### 2.7 Keine GUI-Blockierung

Auf dem Swing Event Dispatch Thread dürfen nicht ausgeführt werden:

- Groovy-Kompilierung;
- `script.run()`;
- ili2c-Kompilierung;
- ilivalidator-Lauf;
- Dateihashing grosser Dateien;
- Start und Kommunikation mit Worker-Prozessen;
- Lesen kompletter Transferdateien.

Alle solchen Aktionen sind in einem Hintergrundtask auszuführen.

### 2.8 Kein Merge bei roten oder fehlenden End-to-End-Tests

Ein grüner Unit-Test-Build genügt nicht. Vor Merge müssen mindestens folgende reale End-to-End-Pfade grün sein:

1. Validierung ohne Groovy-Regeln;
2. In-Process-Validierung mit einer gültigen Groovy-Regel;
3. Worker-Validierung mit derselben Regel;
4. Worker-Validierung mit Syntaxfehler;
5. Worker-Abbruch;
6. Worker-Timeout;
7. Cross-Object-Regel;
8. INTERLIS-2.3-Test;
9. INTERLIS-2.4-Test;
10. externer ili2c-/ilivalidator-Fixture-Check.

---

## 3. Zielbild

### 3.1 Fachlicher Ablauf

```text
Benutzer wählt Regeldatei
        │
        ▼
RuleTrustService
  - kanonischer Pfad
  - SHA-256
  - Vertrauensstatus
  - unveränderliche Snapshot-Datei
        │
        ▼
RuleCompiler
  - Groovy parsen und ausführen
  - RuleSet erzeugen
  - Diagnosen
  - DependencyPlan
        │
        ▼
GeneratedValidationModelService
  - Zielmodelle auflösen
  - INTERLIS-Version bestimmen
  - deterministisches Zusatzmodell erzeugen
  - mit ili2c kompilieren
        │
        ▼
GroovyValidationContributor
  - Custom Function ergänzen
  - Registry laufbezogen hinterlegen
  - Modelle und modeldir ergänzen
        │
        ▼
ilivalidator
  - normaler Validierungslauf
  - Groovy-Funktion wird aus generiertem Constraint aufgerufen
```

### 3.2 Ausführungsarchitektur

Der produktive Standardpfad mit Groovy-Regeln läuft in einem separaten Worker-Prozess.

```text
Desktop JVM
  ├── GUI
  ├── Trust-Entscheidung
  ├── Request-Aufbau
  └── WorkerProcessController
          │ JSON Lines Protocol
          ▼
Worker JVM
  ├── RuleCompiler
  ├── GeneratedValidationModelService
  ├── ilivalidator
  └── strukturierte Result-/Diagnoseausgabe
```

Der In-Process-Modus darf für Entwicklung und gezielte Tests bestehen bleiben, muss aber denselben fachlichen Kern verwenden.

### 3.3 Ein gemeinsamer Kern

Folgende vier Pfade dürfen keine voneinander abweichende Regel-Semantik besitzen:

- produktiver Worker;
- In-Process-Ausführung;
- Unit-/Integrationstest-Harness;
- Regelwerkstatt.

Alle vier müssen dieselbe Klasse zur Regelauswertung beziehungsweise dieselben `ValidationContext`-Contracts verwenden.

---

## 4. Zielpakete

Die bestehende Paketstruktur darf schrittweise angepasst werden. Zielstruktur:

```text
ch.interlis.ilivalidatordesktop
├── config
│   ├── AppPreferences
│   ├── ValidationProfile
│   ├── ValidationProfileMapper
│   ├── RuleFileEntry
│   ├── RuleTrustEntry
│   └── RuleTrustStore
├── core
│   ├── ValidationConfiguration
│   ├── ValidationExecutionRequest
│   ├── ValidationRunResult
│   ├── ValidationService
│   ├── InProcessValidationExecutor
│   ├── WorkerValidationExecutor
│   └── SettingsMapper
├── validation.groovy
│   ├── api
│   │   ├── IliObject
│   │   ├── IliReference
│   │   ├── ValidationContext
│   │   └── RulePredicate
│   ├── compiler
│   │   ├── RuleCompiler
│   │   ├── CompiledRuleBundle
│   │   ├── RuleCompilationResult
│   │   ├── RuleDiagnostic
│   │   └── GroovyCompilerFactory
│   ├── context
│   │   ├── AbstractIndexedValidationContext
│   │   ├── ObjectPoolValidationContext
│   │   ├── InMemoryValidationContext
│   │   ├── ValidationContextFactory
│   │   ├── RuleDependencyPlan
│   │   └── ValidationMetrics
│   ├── dsl
│   │   ├── ValidationRuleScript
│   │   ├── RulesDsl
│   │   ├── MandatoryRuleDsl
│   │   └── ClosureRulePredicate
│   ├── model
│   │   ├── RuleSet
│   │   ├── RuleDefinition
│   │   ├── RuleId
│   │   ├── RuleSeverity
│   │   ├── RuleSource
│   │   └── TargetClass
│   ├── interlis
│   │   ├── GeneratedValidationModelService
│   │   ├── GeneratedValidationModel
│   │   ├── InterlisLanguageVersion
│   │   ├── InterlisModelResolver
│   │   ├── GroovyValidationContributor
│   │   ├── GroovyCheckIoxPlugin
│   │   ├── PreparedGroovyValidation
│   │   └── RuleRegistry
│   ├── trust
│   │   ├── RuleTrustService
│   │   ├── RuleSourceSnapshot
│   │   ├── RuleTrustStatus
│   │   └── RuleHash
│   └── worker
│       ├── WorkerMain
│       ├── WorkerProcessController
│       ├── WorkerProtocol
│       ├── WorkerRequest
│       ├── WorkerEvent
│       ├── WorkerResult
│       └── WorkerError
└── ui
    ├── GroovyRulesPanel
    ├── GroovyRulesDialog
    ├── RuleTrustDialog
    ├── DiagnosticsPanel
    └── workshop
```

Eine physische Verschiebung aller Klassen ist nicht zwingend in einem einzigen Schritt erforderlich. Fachliche Zuständigkeiten müssen jedoch am Ende dieser Struktur entsprechen.

---

# 5. Phase 0: Baseline, reproduzierbarer Build und Bestandsaufnahme

## 5.1 Ziel

Vor funktionalen Änderungen muss der aktuelle Branch reproduzierbar gebaut und sein Ist-Zustand dokumentiert werden.

## 5.2 Aufgaben

1. Branch `groovy-validation` auschecken.
2. Java-Toolchain feststellen.
3. `./gradlew clean test` ausführen.
4. alle Tests und Testressourcen inventarisieren;
5. vorhandene Warnungen und fehlschlagende Tests dokumentieren;
6. prüfen, ob Java 17 oder Java 25 verbindlich sein soll;
7. README, Build und Spezifikationen auf denselben Java-Stand bringen.

## 5.3 Java-Version

Die Implementierung darf vorerst auf Java 17 bleiben, sofern keine vorhandene Funktion Java 25 benötigt.

Verbindlich:

- `build.gradle`;
- README;
- Architektur-Dokumentation;
- CI;
- Entwicklungsanleitung

müssen dieselbe Mindestversion nennen.

Kein automatisches Upgrade auf Java 25 ohne separaten, begründeten Commit.

## 5.4 Neue Gradle-Aufgaben

Es sind mindestens folgende Tasks zu ergänzen:

```text
verifyIliFixtures
verifyTransferFixtures
verifyInterlisFixtures
groovyValidationE2E
```

`verifyInterlisFixtures` hängt von den ersten beiden Tasks ab.

## 5.5 Werkzeugauflösung

Eine Hilfsklasse oder ein Gradle-Helper soll die Werkzeuge in dieser Reihenfolge auflösen:

```text
1. Gradle Property:
   -Pili2cJar=/path/to/ili2c.jar
   -PilivalidatorJar=/path/to/ilivalidator.jar

2. Umgebungsvariablen:
   ILI2C_JAR
   ILIVALIDATOR_JAR

3. lokale Standardpfade:
   /Users/stefan/apps/ili2c-5.6.8/ili2c.jar
   /Users/stefan/apps/ilivalidator-1.15.0/ilivalidator-1.15.0.jar

4. Maven-resolvierter Classpath aus jars.interlis.ch
```

Die Auflösung darf nicht stillschweigend eine andere Version verwenden.

## 5.6 Akzeptanzkriterien

- `./gradlew clean test verifyInterlisFixtures` ist ausführbar;
- verwendete Werkzeugversionen erscheinen im Buildlog;
- jeder Fixture-Check schreibt ein eigenes Log;
- ungültige Fixture führt reproduzierbar zu rotem Build;
- erwartbar ungültige Fixtures werden nicht als normale „muss gültig sein“-Fixtures behandelt, sondern über explizite Negativtests geprüft.

---

# 6. Phase 1: Konfigurationsmodell vereinheitlichen

## 6.1 Problem

`ValidationOptions` bezeichnet sich als immutable, enthält aber öffentliche veränderliche Felder. Optionen werden mehrfach manuell kopiert und im Worker verlustbehaftet von `Settings` nach `ValidationOptions` und zurück konvertiert.

## 6.2 Neue Klasse `ValidationConfiguration`

Datei:

```text
src/main/java/ch/interlis/ilivalidatordesktop/core/ValidationConfiguration.java
```

Vorgeschlagene Form:

```java
public record ValidationConfiguration(
    List<String> modelNames,
    List<String> modelDirectories,
    List<String> referenceData,
    List<String> referenceMappings,
    String validationScope,
    boolean allObjectsAccessible,
    String configFile,
    String metaConfigFile,
    boolean forceTypeValidation,
    boolean disableAreaValidation,
    boolean disableConstraintValidation,
    boolean multiplicityOff,
    boolean singlePass,
    boolean allowItfAreaHoles,
    boolean simpleBoundary,
    boolean skipPolygonBuilding,
    List<String> mandatoryBaskets,
    List<String> optionalBaskets,
    List<String> bannedBaskets,
    Map<String, String> runtimeParameters,
    String textLogFile,
    boolean logTime,
    String xtfLogFile,
    String csvLogFile,
    boolean verbose,
    boolean trace,
    String pluginFolder,
    String proxyHost,
    String proxyPort
) {
    public ValidationConfiguration {
        modelNames = immutableList(modelNames);
        modelDirectories = immutableList(modelDirectories);
        referenceData = immutableList(referenceData);
        referenceMappings = immutableList(referenceMappings);
        mandatoryBaskets = immutableList(mandatoryBaskets);
        optionalBaskets = immutableList(optionalBaskets);
        bannedBaskets = immutableList(bannedBaskets);
        runtimeParameters = immutableMap(runtimeParameters);
        validationScope = normalize(validationScope);
        // alle weiteren Strings normalisieren
    }

    public static ValidationConfiguration defaults() { ... }
}
```

Keine Liste oder Map darf nach Konstruktion veränderlich sein.

## 6.3 Builder

Ergänzen:

```java
public static Builder builder()
public Builder toBuilder()
```

Der Builder dient der GUI. Der Kern arbeitet ausschliesslich mit dem Record.

## 6.4 `SettingsMapper`

`SettingsMapper` bleibt die **einzige** Klasse, die `ValidationConfiguration` in ilivalidator-`Settings` übersetzt.

Signatur:

```java
public static Settings toSettings(ValidationConfiguration configuration)
```

Zusätzlich:

```java
public static Map<String, String> toSerializableSettings(
    ValidationConfiguration configuration
)
```

Diese Methode muss exakt dieselben String-Settings liefern, die `toSettings()` setzt.

Nicht mehr zulässig:

```text
Settings -> ValidationOptions -> Settings
```

Der Worker übernimmt die serialisierten Settings direkt.

## 6.5 `ValidationProfileMapper`

Neue Klasse:

```java
public final class ValidationProfileMapper {
    public static ValidationConfiguration toConfiguration(
        ValidationProfile profile,
        GlobalApplicationSettings globals
    );

    public static ValidationProfile fromConfiguration(
        String profileName,
        ValidationConfiguration configuration,
        List<RuleFileEntry> ruleFiles
    );
}
```

Die lange manuelle Feldkopie in `MainFrame` ist zu entfernen.

## 6.6 Migration von `ValidationOptions`

Vorgehen:

1. neue Klasse ergänzen;
2. `SettingsMapper` umstellen;
3. Core-Requests umstellen;
4. UI-Mapping umstellen;
5. Worker umstellen;
6. Tests migrieren;
7. `ValidationOptions` entfernen.

Keine dauerhafte parallele Nutzung beider Modelle.

## 6.7 Tests

- Defaultwerte;
- Nullnormalisierung;
- unveränderliche Listen;
- vollständiges Settings-Mapping;
- `multiplicityOff`;
- Runtime-Parameter;
- Worker-Serialisierung;
- Profile-Roundtrip.

## 6.8 Akzeptanzkriterien

- keine öffentlichen veränderlichen Optionsfelder;
- kein Mapping `Settings -> Configuration`;
- Worker und In-Process erhalten byte-/wertmässig dieselben Settings;
- Test vergleicht alle Settings-Keys beider Pfade.

---

# 7. Phase 2: Trust-Modell und unveränderliche Regel-Snapshots

## 7.1 Problem

Groovy-„Kompilierung“ führt `script.run()` aus. Der bestehende „Prüfen“-Button und die Werkstatt können daher Code vor einer Vertrauensbestätigung ausführen. Zusätzlich besteht ein Time-of-check-to-time-of-use-Risiko: Eine Datei kann nach Hashprüfung verändert werden.

## 7.2 Neue Typen

### `RuleHash`

```java
public record RuleHash(String algorithm, String hexValue) {
    public RuleHash {
        if (!"SHA-256".equals(algorithm)) {
            throw new IllegalArgumentException(...);
        }
        // Hexformat validieren
    }
}
```

### `RuleTrustStatus`

```java
public enum RuleTrustStatus {
    MISSING,
    UNREADABLE,
    UNTRUSTED,
    TRUSTED_UNCHANGED,
    TRUSTED_CHANGED
}
```

### `RuleSourceSnapshot`

```java
public record RuleSourceSnapshot(
    Path originalPath,
    Path canonicalPath,
    Path snapshotPath,
    RuleHash hash,
    long size,
    Instant capturedAt
) implements AutoCloseable {
    @Override
    public void close() throws IOException { ... }
}
```

Der Snapshot liegt in einem laufbezogenen Temp-Verzeichnis und enthält genau die Bytes, deren Hash bestätigt wurde.

## 7.3 `RuleTrustStore`

Trust-Informationen sind von den Validierungsprofilen zu trennen.

```java
public interface RuleTrustStore {
    Optional<RuleTrustEntry> find(Path canonicalPath);
    void trust(RuleTrustEntry entry);
    void revoke(Path canonicalPath);
    void clear();
}
```

```java
public record RuleTrustEntry(
    String canonicalPath,
    RuleHash hash,
    Instant trustedAt
) {}
```

Persistenz kann weiterhin über `java.util.prefs` oder eine lokale JSON-Datei erfolgen. Bevorzugt:

```text
~/.ilivalidator-desktop/trusted-rules.json
```

Trust-Daten dürfen nicht in exportierte oder teilbare Profile eingebettet werden.

## 7.4 `RuleTrustService`

```java
public final class RuleTrustService {
    public RuleTrustStatus evaluate(Path file);
    public RuleSourceSnapshot snapshot(Path file) throws IOException;
    public void trust(RuleSourceSnapshot snapshot);
    public void revoke(Path file);
}
```

Anforderungen:

- `toRealPath()` verwenden;
- Symlinks konsistent behandeln;
- Hash streamend berechnen;
- Snapshot atomar schreiben;
- Snapshot nach Fehlern entfernen;
- keine `null`-Rückgaben;
- klare Exceptions.

## 7.5 UI-Ablauf

Vor jeder Aktion, die `script.run()` auslösen kann:

1. Trust-Status ermitteln;
2. Snapshot erstellen;
3. bei `UNTRUSTED` oder `TRUSTED_CHANGED` Dialog anzeigen;
4. bei Abbruch Snapshot löschen und Aktion beenden;
5. bei „einmal ausführen“ Snapshot verwenden, TrustStore unverändert lassen;
6. bei „vertrauen und ausführen“ Hash im TrustStore speichern;
7. ausschliesslich Snapshot kompilieren.

Der Dialog darf nur einmal pro Datei und Aktion erscheinen.

## 7.6 `RuleTrustDialog`

Umbenennung des bestehenden Dialogs ist erlaubt.

Anforderungen:

- klare Überschrift: „Groovy-Regeldatei ausführen?“;
- Text: „Groovy-Regeln sind ausführbarer Programmcode.“;
- vollständiger kanonischer Pfad;
- kurzer Hash plus Kopiermöglichkeit für vollständigen Hash;
- Buttons:
  - `Abbrechen`;
  - `Einmal ausführen`;
  - `Vertrauen und ausführen`;
- Defaultbutton: `Abbrechen`;
- Escape: `Abbrechen`;
- kein Default auf „Ausführen“.

## 7.7 Tests

- neue Datei;
- unveränderte vertrauenswürdige Datei;
- geänderte Datei;
- Symlink;
- Datei wird während Snapshot-Erstellung verändert;
- nicht lesbare Datei;
- Snapshot-Cleanup;
- TrustStore-Persistenz;
- Trust-Informationen fehlen in Profil-JSON.

## 7.8 Akzeptanzkriterien

- kein Aufruf von `RuleCompiler.compile()` mit Originalpfad nach Trust-Prüfung;
- kein `script.run()` vor Trust-Entscheidung;
- Werkstatt und „Prüfen“ benutzen denselben Trust-Service;
- einmaliges Ausführen persistiert kein Vertrauen;
- geänderte Datei erfordert neue Entscheidung.

---

# 8. Phase 3: Rule Compiler, DSL-Semantik und ClassLoader-Lifecycle

## 8.1 Ziel

Der Compiler muss klar zwischen Quelle, kompiliertem Bundle, Diagnosen und Lifecycle unterscheiden.

## 8.2 Neue Schnittstelle `RuleCompiler`

```java
public interface RuleCompiler {
    RuleCompilationResult compile(RuleSourceSnapshot source);
    MultiRuleCompilationResult compileAll(List<RuleSourceSnapshot> sources);
}
```

## 8.3 `CompiledRuleBundle`

```java
public final class CompiledRuleBundle implements AutoCloseable {
    private final RuleSet ruleSet;
    private final RuleDependencyPlan dependencyPlan;
    private final List<RuleSourceSnapshot> sources;
    private final GroovyClassLoader classLoader;

    public RuleSet ruleSet();
    public RuleDependencyPlan dependencyPlan();
    public List<RuleSourceSnapshot> sources();

    @Override
    public void close() throws Exception;
}
```

Der `GroovyClassLoader` darf erst geschlossen werden, wenn keine Rule Closure mehr ausgeführt wird.

`MultiRuleCompiler` darf den Loader nicht direkt nach Rückgabe des `RuleSet` schliessen.

## 8.4 Compiler-Factory

```java
public final class GroovyCompilerFactory {
    public GroovyClassLoader create(ClassLoader parent);
}
```

Zentral konfigurieren:

- `ValidationRuleScript` als Base Class;
- UTF-8;
- verbotene AST-Konstrukte;
- deaktiviertes `@Grab`.

## 8.5 `@Grab` explizit blockieren

Es genügt nicht, darauf zu vertrauen, dass kein Resolver konfiguriert sei.

Der Agent soll einen AST-Customizer oder Compile-Phase-Check implementieren, der mindestens blockiert:

```text
@Grab
@Grapes
@GrabConfig
@GrabExclude
@GrabResolver
```

Diagnosecode:

```text
SECURITY_GRAB_NOT_ALLOWED
```

## 8.6 Closure-Rückgabewert

`check` und `where` müssen einen Boolean liefern.

Verbindliche Semantik:

- `Boolean.TRUE`: bestanden;
- `Boolean.FALSE`: nicht bestanden beziehungsweise Filter nicht erfüllt;
- `null`: Laufzeitfehler;
- jeder andere Typ: Laufzeitfehler.

Fehlermeldung:

```text
Rule '<id>' check closure must return Boolean but returned <class-name>
```

Nicht mehr zulässig: beliebiger Nicht-Boolean-Wert gilt als `true`.

## 8.7 Closure-Arity

Erlaubt:

```groovy
check { self -> ... }
check { self, ctx -> ... }
```

Nicht erlaubt:

- 0 Parameter;
- mehr als 2 Parameter.

Fehler müssen beim Aufbau des `RuleSet` diagnostiziert werden.

## 8.8 Rule-Source-Positionen

`ValidationRuleScript.getProtectionDomain().getCodeSource()` darf nicht zur Bestimmung der Quelldatei verwendet werden.

Stattdessen ist der tatsächliche `RuleSourceSnapshot` beim Erzeugen des Skripts beziehungsweise über Binding/Thread-local Compiler Context zu übergeben.

`RuleSource` enthält:

```java
public record RuleSource(
    Path file,
    int declarationLine,
    int declarationColumn
) {}
```

Mindestens die Startzeile von:

```groovy
mandatory('...')
warning('...')
```

soll erfasst werden.

## 8.9 RuleSet-Hashes

Zwei Hashes unterscheiden:

```java
public record RuleSetHashes(
    RuleHash sourceHash,
    RuleHash modelShapeHash
) {}
```

- `sourceHash`: Hash über Dateipfade in deterministischer Reihenfolge und exakte Snapshot-Bytes;
- `modelShapeHash`: Hash über Eigenschaften, die das generierte INTERLIS-Modell beeinflussen.

Der bisherige `contentHash()` ist umzubenennen oder zu ersetzen.

Hashdaten müssen längenpräfigiert oder über ein kanonisches JSON-Format geschrieben werden, damit Konkatenationskollisionen vermieden werden.

## 8.10 Duplicate IDs

Die Prüfung auf doppelte IDs darf nur an einer zentralen Stelle erfolgen.

`MultiRuleCompiler` erzeugt für jeden Konflikt eine Diagnose mit:

- ID;
- erster Datei und Zeile;
- zweiter Datei und Zeile.

Danach wird kein teilweise nutzbares `RuleSet` zurückgegeben.

## 8.11 Tests

- Syntaxfehler;
- DSL-Fehler;
- doppelte IDs in einer Datei;
- doppelte IDs über Dateien;
- `@Grab`;
- 0/1/2/3 Closure-Parameter;
- Boolean/null/String-Rückgabe;
- Helper-Klasse, die nach Compiler-Rückgabe lazy geladen wird;
- ClassLoader wird erst bei Bundle-Close geschlossen;
- korrekte Quelldatei und Zeile.

## 8.12 Akzeptanzkriterien

- `RuleSet` ohne lebenden Loader kann nicht versehentlich zurückgegeben werden;
- Compiler und Multi-Compiler benutzen denselben Ausführungspfad;
- keine doppelte Duplicate-ID-Prüfung;
- Diagnosen sind stabil und strukturiert.

---

# 9. Phase 4: INTERLIS-Modellauflösung und generiertes Zusatzmodell

## 9.1 Problem

Die aktuelle Vorabkompilierung reduziert `modeldir` auf lokale `Path`-Verzeichnisse. Dadurch gehen URLs und Platzhalter wie `%ILI_DIR`, `%ITF_DIR` oder `%JAR_DIR` verloren.

## 9.2 Neue Klasse `InterlisModelResolver`

```java
public interface InterlisModelResolver {
    ResolvedModelContext resolve(
        List<String> modelNames,
        List<String> modelDirectories,
        List<String> transferFiles
    );
}
```

```java
public record ResolvedModelContext(
    TransferDescription transferDescription,
    InterlisLanguageVersion languageVersion,
    List<String> effectiveModelDirectories,
    List<String> resolvedModelNames
) {}
```

Die Implementierung muss dieselbe Modellrepository-Semantik verwenden wie ili2c/ilivalidator.

Nicht zulässig:

```java
Path.of(modelDir)
Files.isDirectory(path)
```

als einzige Auflösung.

## 9.3 Platzhalter

Mindestens zu unterstützen:

```text
%ILI_DIR
%ITF_DIR
%JAR_DIR
```

Die exakte Semantik ist an den tatsächlich verwendeten ili2c-/ilivalidator-Versionen auszurichten.

Bei mehreren Transferdateien darf nicht pauschal nur das Verzeichnis der ersten Datei berücksichtigt werden.

## 9.4 `InterlisLanguageVersion`

```java
public enum InterlisLanguageVersion {
    INTERLIS_2_3("2.3"),
    INTERLIS_2_4("2.4");

    private final String syntaxVersion;
}
```

Eine Mischung inkompatibler Zielmodelle ist mit klarer Diagnose abzulehnen.

## 9.5 Runtime-Modelle

Statt eines einzigen hartcodierten Runtime-Modells sind zwei geprüfte Ressourcen vorzusehen:

```text
src/main/resources/.../GroovyValidationRuntime-2.3.ili
src/main/resources/.../GroovyValidationRuntime-2.4.ili
```

Beide müssen durch `verifyIliFixtures` mit ili2c 5.6.8 geprüft werden.

Keine Tests, die zur Laufzeit blind `"INTERLIS 2.4;"` durch `"INTERLIS 2.3;"` ersetzen.

## 9.6 `GeneratedValidationModelService`

```java
public interface GeneratedValidationModelService {
    GeneratedValidationModel generate(
        RuleSet ruleSet,
        ResolvedModelContext modelContext
    );
}
```

```java
public record GeneratedValidationModel(
    String modelName,
    InterlisLanguageVersion languageVersion,
    String content,
    RuleSetHashes hashes,
    List<String> importedModels,
    List<RuleDiagnostic> diagnostics
) {}
```

## 9.7 Determinismus

Für identische Inputs muss bytegleich dasselbe Modell entstehen.

Nicht erlaubt:

```java
VERSION LocalDate.now()
```

Mögliche Lösung:

```text
VERSION "1.0.0"
```

oder eine aus `modelShapeHash` abgeleitete, stabile Version.

Der Modellname darf beispielsweise lauten:

```text
GeneratedGroovyValidation_A37F8291
```

Der vollständige Hash muss in Metadaten oder Kommentar dokumentiert werden.

## 9.8 Topic-Namen

View-Topic-Namen müssen Modell und Topic berücksichtigen:

```text
<Model>_<Topic>_GroovyChecks
```

Anschliessend über einen zentralen `InterlisNameMangler` legalisieren.

Kollisionen müssen erkannt und deterministisch aufgelöst werden.

## 9.9 Imports

Imports:

- deterministisch sortieren;
- Duplikate entfernen;
- Runtime-Modell genau einmal importieren;
- nur tatsächlich benötigte Zielmodelle importieren.

## 9.10 Zielklassen prüfen

Jede Zielklasse muss gegen `TransferDescription` geprüft werden.

Ein unbekanntes Ziel ist ein Compiler-/Vorbereitungsfehler, keine blosse Warnung:

```text
UNKNOWN_TARGET_CLASS
```

## 9.11 Meldungstexte escapen

`ilivalid.msg` muss korrekt behandeln:

- doppelte Anführungszeichen;
- Backslashes;
- Zeilenumbrüche;
- Tabs;
- sonstige Kontrollzeichen.

Es ist ein eigener Test mit problematischen Meldungen zu erstellen. Das generierte Modell muss danach mit ili2c geprüft werden.

## 9.12 Entfernen von Dead Code

Zu entfernen oder tatsächlich zu verwenden:

- ungenutztes `ruleTargetClasses`;
- Platzhalter-URL `https://example.org/...`;
- sonstige Generatorfelder ohne Auswirkung.

Die `AT`-URI ist durch eine projektspezifische stabile URI zu ersetzen, beispielsweise:

```text
https://github.com/edigonzales/ilivalidator-desktop
```

## 9.13 Externe Tests

Für mindestens je ein generiertes 2.3- und 2.4-Modell:

1. Modell erzeugen;
2. in `build/generated-test-models` schreiben;
3. mit ili2c 5.6.8 prüfen;
4. Testtransferdatei mit ilivalidator 1.15.0 prüfen.

## 9.14 Akzeptanzkriterien

- URLs und Platzhalter funktionieren;
- 2.3 und 2.4 werden nativ erzeugt;
- identischer Input ergibt bytegleichen Output;
- kein datumsabhängiger Inhalt;
- unbekannte Zielklasse stoppt den Lauf vor ilivalidator;
- alle generierten Testmodelle bestehen ili2c.

---

# 10. Phase 5: Einheitlicher `ValidationContext`

## 10.1 Ziel

`ObjectPoolValidationContext`, `InMemoryValidationContext` und Werkstatt müssen dieselbe Semantik besitzen.

## 10.2 `RuleDependencyPlan`

```java
public record RuleDependencyPlan(
    Set<String> targetClasses,
    Set<String> queriedClasses,
    Set<AttributeKey> indexedAttributes,
    boolean requiresAllObjects
) {
    public Set<String> allRequiredClasses() { ... }
}
```

```java
public record AttributeKey(
    String scopedClassName,
    String attributeName
) {}
```

## 10.3 Ermittlung der Abhängigkeiten

Da beliebiger Groovy-Code statisch nicht zuverlässig analysierbar ist, ist für die erste robuste Version folgende Strategie verbindlich:

- alle Transferobjekte in `objectsByClass` und `objectsByTid` aufnehmen;
- Attributindizes lazy pro `(Klasse, Attribut)` erzeugen;
- nicht nur Zielklassen indexieren.

`RuleDependencyPlan` darf zunächst konservativ `requiresAllObjects = true` setzen.

Spätere Optimierung ist möglich, darf aber die Semantik nicht verändern.

## 10.4 Gemeinsame abstrakte Basis

```java
public abstract class AbstractIndexedValidationContext
        implements ValidationContext, AutoCloseable {

    protected abstract Iterable<IliObject> loadAllObjects();

    // gemeinsame Implementierung:
    // objects, count, exists, unique, findByTid, findAll,
    // lazy attribute indices, parameters, metrics, close
}
```

Alternativ darf Komposition statt Vererbung verwendet werden. Entscheidend ist, dass die Query-Logik nicht doppelt implementiert wird.

## 10.5 Indexschlüssel

Der aktuelle globale Index nur nach Attributname ist zu ersetzen.

Nicht:

```text
attributeName -> value -> objects
```

Sondern:

```text
scopedClassName -> attributeName -> normalizedValue -> objects
```

oder ein äquivalenter zusammengesetzter Schlüssel.

So werden gleichnamige Attribute verschiedener Klassen sauber getrennt.

## 10.6 Wertnormalisierung

`IomObject` liefert viele Werte als String. Indizes müssen dieselbe Semantik wie `IliObject.raw()` beziehungsweise die API-Methoden verwenden.

Für die erste Version:

- Text, Enum, Boolean, Zahl und Datum werden als kanonische Strings indexiert;
- Query-Methoden normalisieren erwartete Werte gleich;
- `null` wird nicht als normaler Wert indexiert;
- Gleichheit muss zwischen Test- und Produktivkontext identisch sein.

## 10.7 Duplikaterkennung ohne O(n²)

Beim Aufbau von Klassenlisten dürfen nicht wiederholt `List.contains()`-Aufrufe auf Wrappern erfolgen.

Stattdessen:

- stabile Objektidentität über Basket-ID plus TID;
- bei fehlender TID Identitätswrapper oder Sequenz-ID;
- `HashSet<ObjectIdentity>` für bereits gesehene Objekte.

## 10.8 Lifecycle

Nach `close()`:

- alle Maps leeren;
- Zustand auf `closed = true`;
- spätere Query führt zu `IllegalStateException`;
- keine stille Wiederinitialisierung.

## 10.9 `ValidationContextFactory`

```java
public interface ValidationContextFactory {
    ValidationContext fromObjectPool(ObjectPool objectPool);
    ValidationContext fromObjects(Collection<IomObject> objects);
}
```

Werkstatt und Tests verwenden `fromObjects`.

## 10.10 Gemeinsame Contract-Tests

Abstrakte Testklasse:

```java
abstract class ValidationContextContractTest {
    protected abstract ValidationContext createContext(
        Collection<IomObject> objects
    );

    @Test void findsObjectsByActualClass();
    @Test void findsReferencedClassWithoutRulesOnThatClass();
    @Test void uniqueAcrossMultipleClasses();
    @Test void existsWithSameAttributeNameInDifferentClasses();
    @Test void findByTid();
    @Test void nullValues();
    @Test void rejectsQueriesAfterClose();
}
```

Diese Tests müssen mindestens für:

- In-Memory-Kontext;
- produktiven ObjectPool-Kontext

ausgeführt werden.

## 10.11 Akzeptanzkriterien

- eine Regel auf Klasse A kann Klasse B abfragen, auch wenn B kein Regelziel ist;
- Werkstatt, Test-Harness und produktiver Lauf liefern dieselben Resultate;
- Standard-Unique ist nicht O(n²);
- Context wird pro Validierungslauf genau einmal aufgebaut.

---

# 11. Phase 6: Gemeinsamer Evaluationskern und ilivalidator-Integration

## 11.1 `RuleEvaluator`

Neue Klasse:

```java
public final class RuleEvaluator {
    public RuleEvaluationResult evaluate(
        RuleDefinition rule,
        IliObject self,
        ValidationContext context
    );
}
```

Diese Klasse enthält exakt einmal:

- `where`-Auswertung;
- `check`-Auswertung;
- Boolean-Typprüfung;
- Exception-Mapping;
- Metriken;
- strukturierte Laufzeitdiagnose.

Sowohl `RuleTester` als auch `GroovyCheckIoxPlugin` müssen diese Klasse verwenden.

## 11.2 `RuleTestEngine`

`RuleTester` durch klaren Batch-Pfad ergänzen oder ersetzen:

```java
public final class RuleTestEngine {
    public List<RuleTestResult> testAll(
        CompiledRuleBundle bundle,
        Collection<IomObject> objects
    );
}
```

Ablauf:

1. Context einmal aus allen Objekten erstellen;
2. über jedes Objekt iterieren;
3. tatsächlichen `objectTag()` verwenden;
4. passende Regeln bestimmen;
5. gemeinsamen `RuleEvaluator` aufrufen;
6. Context schliessen.

Keine Methode darf Objekte verschiedener Klassen unter einem künstlichen einheitlichen Klassenschlüssel speichern.

## 11.3 `GroovyCheckIoxPlugin`

Änderungen:

- ungenutzte Konstanten entfernen;
- `RuleEvaluator` injizieren oder intern erzeugen;
- Context genau einmal lazy erzeugen;
- Context am Laufende schliessen.

Falls die `InterlisFunction`-API keinen expliziten Close-Hook besitzt, muss der Context in einem laufbezogenen Objekt liegen, dessen Lifecycle durch `PreparedGroovyValidation` oder den Validator-Executor kontrolliert wird.

## 11.4 Laufzeitfehler

Ein Fehler in `where` oder `check` muss:

- eine strukturierte technische Diagnose erzeugen;
- die Regel-ID enthalten;
- TID und Objektklasse enthalten;
- keine vollständigen Transferdaten loggen;
- für die Constraint-Auswertung `Undefined` liefern;
- im Endresultat klar als Regel-Ausführungsfehler erkennbar sein.

## 11.5 `GroovyValidationContributor`

Ersetzt oder bereinigt `GroovyValidationPreparer.contributeToSettings()`.

```java
public final class GroovyValidationContributor {
    public PreparedGroovyValidation prepare(
        CompiledRuleBundle bundle,
        ValidationConfiguration configuration,
        List<String> dataFiles
    );

    public void contribute(
        Settings settings,
        PreparedGroovyValidation prepared
    );
}
```

## 11.6 Custom Functions nicht überschreiben

Vorhandene Custom Functions müssen erhalten bleiben.

Pseudocode:

```java
Map<String, Class<?>> merged = new LinkedHashMap<>();
Object existing = settings.getTransientObject(
    Validator.CONFIG_CUSTOM_FUNCTIONS
);
if (existing instanceof Map<?, ?> map) {
    // typgeprüft kopieren
}
if (merged.putIfAbsent(FUNCTION_NAME, GroovyCheckIoxPlugin.class) != null) {
    // Kollision prüfen und diagnostizieren
}
settings.setTransientObject(..., Map.copyOf(merged));
```

Bei bestehender anderer Implementierung unter demselben Namen muss der Lauf mit klarer Diagnose abbrechen.

## 11.7 Modelle und Verzeichnisse

Listen nicht über ad-hoc String-Konkatenation manipulieren.

Hilfsklasse:

```java
public final class SemicolonSetting {
    public static List<String> parse(String value);
    public static String joinDistinct(List<String> values);
    public static String appendDistinct(String existing, List<String> additions);
}
```

Reihenfolge erhalten, Duplikate vermeiden.

## 11.8 Temp-Verzeichnisse

`PreparedGroovyValidation`:

- besitzt das gesamte Temp-Root;
- löscht rekursiv mit `Files.walkFileTree`;
- protokolliert Cleanup-Fehler;
- ist idempotent schliessbar;
- löscht auch nach Vorbereitungsausnahme.

`prepare()` muss intern folgendem Muster entsprechen:

```java
Path tempRoot = Files.createTempDirectory(...);
boolean success = false;
try {
    ...
    success = true;
    return prepared;
} finally {
    if (!success) {
        deleteRecursively(tempRoot);
    }
}
```

## 11.9 Tests

- bestehende Custom Function bleibt erhalten;
- Funktionsnamenskollision;
- Modellnamen werden genau einmal ergänzt;
- modeldir wird genau einmal ergänzt;
- Temp-Cleanup bei Erfolg;
- Temp-Cleanup bei ili2c-Fehler;
- Runtimefehler enthält Regel-ID und TID;
- Test-Harness und Plugin liefern gleiche Passed/Failed/Skipped-Semantik.

## 11.10 Akzeptanzkriterien

- kein paralleler Evaluationscode;
- keine überschriebenen bestehenden Custom Functions;
- alle Ressourcen werden geschlossen;
- keine Temp-Verzeichnisse nach erfolgreichen oder fehlerhaften Tests.

---

# 12. Phase 7: Worker-Protokoll vollständig neu ordnen

## 12.1 Problem

Der aktuelle Worker schreibt ein Resultat ohne `type: "result"`, während der Manager nur Nachrichten dieses Typs akzeptiert. Timeout und stderr-Verarbeitung sind ebenfalls unzuverlässig.

## 12.2 Protokollformat

JSON Lines, exakt eine JSON-Nachricht pro Zeile.

Jede Nachricht enthält:

```json
{
  "protocolVersion": "1.0",
  "requestId": "uuid",
  "type": "..."
}
```

## 12.3 Request

```java
public record WorkerRequest(
    String protocolVersion,
    String requestId,
    String type,
    WorkerRequestPayload payload
) {}
```

```java
public record WorkerRequestPayload(
    List<String> dataFiles,
    Map<String, String> validatorSettings,
    List<WorkerRuleSource> ruleSources,
    long timeoutMillis
) {}
```

`WorkerRuleSource` verweist auf Snapshot-Dateien, nicht auf veränderliche Originaldateien.

```java
public record WorkerRuleSource(
    String snapshotPath,
    String originalDisplayPath,
    String sha256
) {}
```

## 12.4 Events

Versiegelte Hierarchie oder explizite Records:

```java
public sealed interface WorkerEvent
    permits WorkerStarted,
            WorkerProgress,
            WorkerResult,
            WorkerFailure {
    String protocolVersion();
    String requestId();
    String type();
}
```

Typen:

```text
started
progress
result
failure
```

## 12.5 Resultat

```java
public record WorkerResult(
    String protocolVersion,
    String requestId,
    String type,
    ValidationRunResult payload
) implements WorkerEvent {}
```

`type` ist immer `"result"`.

Keine separate unbenutzte `ValidationResultMessage`-Abstraktion.

## 12.6 Fehler

```java
public record WorkerFailurePayload(
    String code,
    String message,
    String stage,
    String technicalDetails,
    boolean retryable
) {}
```

Codes mindestens:

```text
PROTOCOL_VERSION_MISMATCH
INVALID_REQUEST
RULE_COMPILATION_FAILED
MODEL_PREPARATION_FAILED
VALIDATION_FAILED_TECHNICALLY
WORKER_TIMEOUT
WORKER_CANCELLED
WORKER_CRASHED
WORKER_IO_ERROR
```

Fachliche Validierungsfehler sind kein Worker-Crash.

## 12.7 `WorkerProcessController`

Ersetzt oder bereinigt `WorkerProcessManager`.

Zuständigkeiten:

- Kommando bauen;
- Prozess starten;
- Request senden;
- stdout kontinuierlich lesen;
- stderr kontinuierlich lesen;
- unabhängigen Timeout planen;
- Cancellation;
- Resultat-Future abschliessen;
- Prozess und Streams schliessen;
- Temp-Verzeichnis löschen.

Nicht zuständig für:

- Aufbau fachlicher Validierungssettings;
- GUI;
- Rule-Kompilierung im Desktopprozess.

## 12.8 Eigener Executor

Mindestens:

```java
ExecutorService stdoutExecutor;
ExecutorService stderrExecutor;
ScheduledExecutorService timeoutExecutor;
```

Keine blockierende Prozess-I/O im globalen `ForkJoinPool`.

Threads müssen sprechende Namen besitzen und beim `close()` beendet werden.

## 12.9 Timeout

Der Timeout wird unabhängig von `readLine()` ausgelöst.

Ablauf:

1. Timer beim erfolgreichen Prozessstart setzen;
2. bei Ablauf `destroy()`;
3. kurze Grace Period;
4. `destroyForcibly()`;
5. Future mit `WORKER_TIMEOUT` abschliessen;
6. Timer bei Resultat oder Fehler canceln.

## 12.10 stderr

stderr wird permanent gelesen und in einen begrenzten Ringpuffer geschrieben.

Maximalgrösse beispielsweise:

```text
256 KiB
```

Bei Überschreitung älteste Daten verwerfen und Hinweis ergänzen.

So wird weder der Prozess blockiert noch unbegrenzt Speicher verbraucht.

## 12.11 Process Exit

Fälle:

- Resultat empfangen, Exit 0: Erfolg;
- Failure-Event empfangen: strukturierter Fehler;
- EOF ohne Resultat: `WORKER_CRASHED`;
- Exit ungleich 0: `WORKER_CRASHED` plus stderr;
- ungültiges JSON: `WORKER_PROTOCOL_ERROR`;
- falsche Request-ID: Protokollfehler;
- falsche Version: Protokollfehler.

## 12.12 Packaging

Das Startkommando darf nicht blind annehmen, dass `System.getProperty("java.class.path")` in jeder Distribution korrekt ist.

Tests:

- Gradle-Testclasspath;
- `installDist`;
- `distZip` entpackt;
- macOS;
- Linux;
- Windows, sofern CI vorhanden.

Bei modularer oder jpackage-basierter Distribution ist der Worker-Classpath explizit zu konstruieren.

## 12.13 Worker-Settings

Die GUI muss standardmässig nur anbieten:

- isolierter Prozess an/aus;
- Heap automatisch oder benutzerdefiniert;
- Timeout.

GC-Auswahl ist aus der normalen UI zu entfernen oder unter „Entwickleroptionen“ zu verschieben.

Standard:

```text
isolierter Prozess = true
Heap = automatisch
Timeout = 600 Sekunden
GC = G1, intern fest
```

## 12.14 Reale Worker-Integrationstests

Keine reinen Mocktests. Mindestens:

1. Worker startet und meldet `started`;
2. gültige Validierung liefert `result`;
3. Syntaxfehler liefert fachliches Resultat oder `RULE_COMPILATION_FAILED`;
4. `System.exit(7)` im Regel-Top-Level beendet nicht die Desktop-Test-JVM;
5. Endlosschleife führt zu Timeout;
6. Cancellation beendet Prozess;
7. stderr-Flut blockiert nicht;
8. ungültige JSON-Ausgabe wird erkannt;
9. Temp-Verzeichnis wird entfernt;
10. Resultat entspricht dem In-Process-Resultat.

Für gefährliche Fixtures eigene Testregeldateien unter klar gekennzeichnetem Pfad:

```text
src/test/resources/.../worker-dangerous/
```

Diese Dateien niemals im Desktopprozess ausführen.

## 12.15 Akzeptanzkriterien

- erfolgreicher Workerpfad ist real getestet;
- Timeout funktioniert auch bei vollständig stiller Endlosschleife;
- stderr kann den Worker nicht blockieren;
- `close()` ist in jedem Pfad garantiert;
- kein unbenutztes Protokoll-DTO.

---

# 13. Phase 8: Facade und Ausführungsservices

## 13.1 Ziel

`IlivalidatorFacade` ist aktuell zu gross und enthält UI-nahe Orchestrierung, Worker-Aufbau, Settings-Mapping und In-Process-Logik.

## 13.2 Neue Schnittstelle

```java
public interface ValidationExecutor {
    CompletableFuture<ValidationRunResult> execute(
        ValidationExecutionRequest request,
        ValidationProgressListener listener
    );

    void cancel();
    boolean isRunning();
}
```

Implementierungen:

```text
InProcessValidationExecutor
WorkerValidationExecutor
```

## 13.3 `ValidationExecutionRequest`

```java
public record ValidationExecutionRequest(
    List<String> dataFiles,
    ValidationConfiguration configuration,
    List<RuleSourceSnapshot> trustedRuleSources
) {
    public ValidationExecutionRequest {
        // immutable defensive copies
    }
}
```

## 13.4 `ValidationService`

```java
public final class ValidationService {
    private final InProcessValidationExecutor inProcessExecutor;
    private final WorkerValidationExecutor workerExecutor;

    public CompletableFuture<ValidationRunResult> validate(
        ValidationExecutionRequest request,
        ExecutionMode mode,
        ValidationProgressListener listener
    );
}
```

```java
public enum ExecutionMode {
    IN_PROCESS,
    WORKER
}
```

Auswahl des Modus erfolgt ausserhalb der Executor-Implementierungen.

## 13.5 Cancellation

Cancellation ist idempotent.

UI darf den Zustand nicht selbst vorzeitig auf „abgebrochen“ setzen. Erst das Resultat beziehungsweise Completion-Event bestimmt den finalen Zustand.

## 13.6 Fehlersemantik

Technische Exception und fachliches negatives Validierungsresultat trennen:

- `ValidationRunResult.ok() == false`: Daten oder Constraints ungültig;
- Exception/Future exceptional: technischer Ausführungsfehler;
- `status = CANCELLED`: benutzerinitiierter Abbruch;
- `status = TIMED_OUT`: Timeout.

## 13.7 Akzeptanzkriterien

- `IlivalidatorFacade` wird entfernt oder zu dünnem Adapter;
- Worker und In-Process teilen den fachlichen Kern;
- keine doppelten Request-/Settings-Aufbauten;
- genau ein aktiver Lauf.

---

# 14. Phase 9: Persistenz korrigieren

## 14.1 Bestehender Migrationsfehler

Die Migration des alten einzelnen Regelpfads speichert die neue Liste und löscht sie anschliessend wieder. Dies ist zu korrigieren.

## 14.2 `RuleFileEntry`

`RuleFileEntry` enthält nur Auswahlzustand:

```java
public record RuleFileEntry(
    String path,
    boolean enabled
) {}
```

Nicht mehr enthalten:

- `trusted`;
- `contentHash`.

Diese gehören in den `RuleTrustStore`.

## 14.3 Migration

Versionierte Preferences beziehungsweise JSON-Schema-Version einführen:

```text
ruleFiles.schemaVersion = 2
```

Migration:

- Legacy `lastRuleFile` nach Liste übernehmen;
- als untrusted behandeln;
- neuen Zustand speichern;
- erst nach erfolgreichem Speichern Legacy-Key entfernen;
- Migration idempotent gestalten.

## 14.4 Reset

`resetToDefaults()` muss explizit unterscheiden:

- Anwendungseinstellungen zurücksetzen;
- Regeldateiliste zurücksetzen;
- TrustStore löschen.

In der UI separate Checkbox oder separate Buttons:

```text
Einstellungen zurücksetzen
Gespeicherte Regeldateien entfernen
Vertrauensentscheidungen löschen
```

Keine unerwartete Löschung von Trust-Daten durch normalen UI-Reset.

## 14.5 Profile

Profile speichern:

- Regelpfade;
- aktiv/deaktiviert.

Profile speichern nicht:

- Truststatus;
- Hash;
- kanonische Snapshot-Pfade.

## 14.6 Tests

- Migration Legacy → v2;
- Neustart nach Migration;
- leere Liste;
- ungültiges JSON;
- teilweise beschädigter Eintrag;
- Profil-Roundtrip;
- Trust bleibt lokal;
- Resetvarianten.

---

# 15. Phase 10: Regeldialog und UX

## 15.1 Ziel

Vertrauen, Syntaxgültigkeit, Aktivierung und tatsächliche Ausführung müssen klar getrennt sein.

## 15.2 Tabellenmodell

Spalten:

```text
Aktiv | Datei | Vertrauen | Prüfung | Regeln | Letzte Prüfung
```

Statuswerte:

### Vertrauen

```text
Nicht bestätigt
Vertrauenswürdig
Datei geändert
Nicht lesbar
Fehlt
```

### Prüfung

```text
Ungeprüft
Wird geprüft …
Gültig
Fehler
```

„Vertrauenswürdig“ darf niemals als „Gültig“ dargestellt werden.

## 15.3 `RuleFileViewModel`

Keine Statusberechnung direkt im TableModel.

```java
public final class RuleFileViewModel {
    private RuleFileEntry entry;
    private RuleTrustStatus trustStatus;
    private RuleCheckStatus checkStatus;
    private int ruleCount;
    private Instant lastCheckedAt;
    private List<RuleDiagnostic> diagnostics;
}
```

## 15.4 Aktionen

Buttons:

```text
Hinzufügen
Entfernen
Prüfen
Datei öffnen
Projektvorlage erstellen
```

Aktivierung:

- `Entfernen`: nur bei Auswahl;
- `Prüfen`: nur bei existierender lesbarer Datei;
- `Datei öffnen`: nur bei existierender Datei.

## 15.5 Asynchrone Prüfung

„Prüfen“:

1. Trust-Flow;
2. Background Task starten;
3. Tabellenzeile auf „Wird geprüft …“;
4. Erfolg: Anzahl Regeln und Zeit aktualisieren;
5. Fehler: Diagnose anzeigen;
6. UI bleibt bedienbar.

## 15.6 Start der Validierung

Wenn eine aktivierte Regeldatei:

- fehlt;
- nicht lesbar ist;
- Trust abgelehnt wurde;
- nicht kompiliert werden kann,

darf sie nicht still übersprungen werden.

Standardverhalten: Validierung nicht starten.

Dialog:

```text
Die Validierung kann nicht gestartet werden.

2 aktivierte Regeldateien konnten nicht vorbereitet werden:
- rules-a.groovy: Datei fehlt
- rules-b.groovy: Vertrauen nicht bestätigt
```

Optionaler expliziter Button:

```text
Ohne diese Regeln fortfahren
```

Dieser darf nicht Default sein und muss im Resultat dokumentieren, welche Regeln ausgelassen wurden.

## 15.7 Pfadanzeige

In der Tabelle Dateiname anzeigen, vollständigen Pfad über:

- Tooltip;
- Kontextmenü „Pfad kopieren“;
- Detailsbereich.

## 15.8 Diagnosen

`DiagnosticsPanel` in eine tabellarische Darstellung umbauen:

```text
Schweregrad | Datei | Zeile | Spalte | Regel | Code | Meldung
```

Funktionen:

- sortierbar;
- kopierbar;
- Doppelklick öffnet Datei;
- Textumbruch oder Detailbereich;
- keine hartcodierten Light-Theme-Hintergründe;
- Farben aus `UIManager`.

Der Parameter `sourceFiles`, sofern nicht benötigt, ist zu entfernen.

## 15.9 Dark Mode

`App.main()` muss den gespeicherten Look-and-Feel-Wert vor dem Erzeugen irgendeiner Swing-Komponente anwenden.

Unter macOS darf nicht immer `NSAppearanceNameAqua` erzwungen werden.

Möglichkeiten:

- Light: Aqua/FlatLight;
- Dark: DarkAqua/FlatDark;
- System: keine erzwungene Appearance, SystemLAF beziehungsweise FlatLaf-Systementscheidung.

## 15.10 Fensterposition

Wenn „Fensterzustand merken“ aktiv:

- gespeicherte Bounds verwenden;
- nicht danach wieder zentrieren;
- Bounds gegen verfügbare Screens prüfen.

Wenn deaktiviert:

- Defaultgrösse;
- zentrieren;
- beim Schliessen nicht speichern.

## 15.11 Akzeptanzkriterien

- Truststatus und Compilerstatus sind getrennt;
- Regelanzahl ist real;
- keine stille Regelüberspringung;
- UI blockiert nicht;
- Dark Mode wird tatsächlich angewandt;
- Fensteroption funktioniert.

---

# 16. Phase 11: Regelwerkstatt korrigieren oder als experimentell ausgliedern

## 16.1 Entscheidung

Die Werkstatt darf erst als produktive Funktion sichtbar sein, wenn sie dieselbe Semantik wie der Produktivlauf liefert.

Bis dahin eine der beiden Varianten:

### Variante A – vollständig korrigieren

Bevorzugt, falls Aufwand vertretbar.

### Variante B – aus normalem Menü entfernen

Code darf unter Feature Flag oder Entwickleroption bestehen bleiben:

```text
-Dilivalidator.desktop.experimentalWorkshop=true
```

## 16.2 Korrektur von `RuleWorkshopController`

Aktuell wird jedes Objekt mit leerem Context getestet. Zu ersetzen durch:

```java
public List<RuleTestResult> testAgainstData(
    CompiledRuleBundle bundle,
    Path transferFile
)
```

Ablauf:

1. Transferdatei lesen;
2. alle Objekte sammeln;
3. einen gemeinsamen Context erstellen;
4. `RuleTestEngine.testAll()` aufrufen;
5. Context schliessen.

## 16.3 Trust

Auch „Kompilieren“, „Testen“ und „Modell anzeigen“ führen Top-Level-Code aus und benötigen Trust.

Bei ungespeichertem Editorinhalt:

- klar darauf hinweisen, dass der aktuell sichtbare Code ausgeführt wird;
- temporären Snapshot aus dem Editorinhalt erstellen;
- eigene einmalige Trust-Bestätigung pro Inhaltshash;
- niemals automatisch dauerhaft vertrauen.

## 16.4 Hintergrundtasks

Kompilieren, Testen und Modellgenerierung in `SwingWorker` oder `CompletableFuture` mit UI-Executor.

Buttons während Aktion sinnvoll deaktivieren.

## 16.5 Resultate

Keine reine Textwüste für tausende Objekte.

Darstellung:

- Zusammenfassung;
- Filter Passed/Failed/Error/Skipped;
- Tabelle;
- Detailansicht;
- Export als CSV optional.

## 16.6 Tests

- Cross-Object-Unique in Werkstatt;
- Exists auf Nicht-Zielklasse;
- Save/Discard;
- ungespeicherter Inhalt;
- Trust-Abbruch;
- mehrere Fenster;
- Schliessen während laufendem Test;
- keine permanenten globalen Logger- oder `System.out`-Umleitungen.

## 16.7 Akzeptanzkriterien

- Werkstattresultat entspricht Produktivresultat für dieselben Regeln und Daten;
- kein alternativer Evaluationskern;
- keine Codeausführung ohne Trust.

---

# 17. Phase 12: Typisierte Modell-API

## 17.1 Priorität

Diese Funktion ist nicht Teil der Stabilisierung des Kernpfads. Sie darf erst nach grünen Phasen 0–11 weitergeführt werden.

## 17.2 Sofortmassnahme

Bis zur vollständigen Integration:

- als experimentell markieren;
- nicht als notwendiger Teil eines normalen Validierungslaufs behandeln;
- keine zusätzliche Komplexität in `RuleCompiler` einbauen.

## 17.3 Anforderungen bei Weiterführung

`ModelApiGenerator` muss:

- Strukturen rekursiv korrekt behandeln;
- Vererbung berücksichtigen;
- Rollen und Referenzen korrekt abbilden;
- Namenskollisionen legalisieren;
- generierte Dateien deterministisch erzeugen;
- Manifest mit Modellhash schreiben;
- veraltete generierte Dateien entfernen;
- generierte Groovy-Dateien kompilieren;
- gegen echte Beispielregeln testen.

## 17.4 Generator-CLI oder Gradle-Task

Bevorzugt:

```text
./gradlew generateGroovyModelApi \
  -PiliModel=/path/to/model.ili \
  -PoutputDir=/path/to/project/src/main/groovy
```

## 17.5 Keine Behauptung von Compile-Time-Sicherheit ohne Test

Ein E2E-Test muss beweisen:

1. API generieren;
2. Beispielregel mit typisierten Wrappern kompilieren;
3. Attribut umbenennen;
4. Regenerieren;
5. alte Regel muss nachvollziehbar fehlschlagen.

---

# 18. Teststrategie

## 18.1 Testpyramide

### Unit-Tests

- Hashing;
- Truststatus;
- Settings-Mapping;
- DSL-Validierung;
- Namensmangling;
- Protokollserialisierung;
- Context-Queries.

### Contract-Tests

- Context-Implementierungen;
- Executor-Semantik;
- Settings-Gleichheit;
- RuleEvaluator.

### Integrationstests

- ili2c-Modellkompilierung;
- ilivalidator mit Custom Function;
- Workerprozess;
- Temp-Cleanup;
- Profile/Persistenz.

### UI-Tests

Mindestens für kritische Zustandsmodelle. Vollständige Robot-Tests sind optional, aber TableModel/ViewModel und Action-Enablement müssen ohne echte Fenster testbar sein.

### Externe E2E-Tests

Mit realen JARs ili2c 5.6.8 und ilivalidator 1.15.0.

## 18.2 Verbindliche Fixtures

Struktur:

```text
src/test/resources/groovy-validation/
├── models/
│   ├── v23/
│   │   └── GroovyValidationTest23.ili
│   └── v24/
│       └── GroovyValidationTest24.ili
├── data/
│   ├── v23-valid.xtf
│   ├── v23-invalid.xtf
│   ├── v24-valid.xtf
│   ├── v24-invalid.xtf
│   ├── cross-object-valid.xtf
│   └── cross-object-invalid.xtf
├── rules/
│   ├── title-required.groovy
│   ├── unique-across-classes.groovy
│   ├── exists-reference-class.groovy
│   ├── syntax-error.groovy
│   └── invalid-return-type.groovy
└── worker-dangerous/
    ├── system-exit.groovy
    ├── endless-loop.groovy
    └── stderr-flood.groovy
```

## 18.3 Fixture-Erzeugung

Werden Fixtures programmatisch erzeugt, muss der Test beziehungsweise Gradle-Task sie anschliessend extern prüfen.

Keine handgeschriebene XTF-Datei darf allein aufgrund eines XML-Parsers als gültig gelten.

## 18.4 Negativfixtures

Ungültige Transferdaten werden mit ilivalidator geprüft und müssen erwartbar einen Nicht-Null-Exitcode liefern. Der Test muss zusätzlich eine erwartete Fehlermeldung beziehungsweise Regel-ID nachweisen.

Nicht ausreichend:

```java
assertFalse(ok);
```

Zusätzlich beispielsweise:

```java
assertThat(log).contains("resource-identifier-unique");
```

## 18.5 Plattformmatrix

CI bevorzugt:

```text
macOS ARM64 oder macOS aktueller Runner
Linux x64
Windows x64
```

Mindestens:

- Java 17;
- UTF-8;
- Pfade mit Leerzeichen;
- nicht-ASCII-Pfade;
- unterschiedliche Pfadseparatoren.

---

# 19. Gradle-Anforderungen

## 19.1 Konfigurationen

Vorgeschlagen:

```groovy
configurations {
    ili2cTool
    ilivalidatorTool
}

dependencies {
    ili2cTool "ch.interlis:ili2c-tool:5.6.8"
    ilivalidatorTool "ch.interlis:ilivalidator:1.15.0"
}
```

Bei JavaExec:

```groovy
tasks.register("verifyExampleModel", JavaExec) {
    classpath = configurations.ili2cTool
    mainClass = "ch.interlis.ili2c.Main"
    args "--modeldir", "...", file("...")
}
```

Bei lokalem JAR darf `Exec` mit `java -jar` verwendet werden.

## 19.2 Tool-Abstraktion

Doppelte Gradle-Logik vermeiden. Gemeinsamen Helper schreiben:

```text
gradle/interlis-tools.gradle
```

oder BuildSrc-Klasse:

```text
buildSrc/src/main/groovy/.../InterlisToolResolver.groovy
```

## 19.3 Testabhängigkeiten

```text
check
 ├── test
 ├── verifyInterlisFixtures
 └── groovyValidationE2E
```

Externe E2E-Tests dürfen lokal etwas länger dauern, müssen aber in CI laufen.

## 19.4 Logs

Bei Fehlern vollständiges Toollog anzeigen, bei Erfolg im Report ablegen und nur Zusammenfassung ausgeben.

---

# 20. Logging und Datenschutz

## 20.1 Nicht loggen

- vollständigen Inhalt von Regeldateien;
- vollständige Transferobjekte;
- Passwörter oder Tokens aus Runtime-Parametern;
- komplette Umgebungsvariablen.

## 20.2 Loggen

- Rule-ID;
- Snapshot-Hash gekürzt;
- ursprünglicher Anzeigename der Datei;
- TID;
- Objektklasse;
- Phase;
- technische Exceptionklasse;
- Worker-Exitcode;
- Werkzeugversionen.

## 20.3 Stacktraces

- technische Detailansicht beziehungsweise Debuglog;
- nicht als primäre Benutzermeldung;
- Worker-Stacktrace über begrenzte Payload.

---

# 21. Performance-Anforderungen

## 21.1 Standardgrössen

Tests mindestens mit:

```text
100'000 Objekten
10 Zielklassen
20 Regeln
mehreren gleichnamigen Attributen
```

## 21.2 Ziele

- Context-Build linear zur Objektzahl;
- Unique-Lookup nach Indexaufbau im Wesentlichen O(1) plus Trefferzahl;
- keine `List.contains()`-Schleifen beim Indexaufbau;
- keine wiederholte Vollindexierung pro Regel;
- keine erneute Groovy-Kompilierung pro Objekt.

## 21.3 Messwerte

`ValidationMetrics` muss mindestens enthalten:

```text
totalObjects
indexedClasses
builtAttributeIndices
contextBuildDuration
ruleInvocationCount
queryCount
indexLookupCount
```

Metriken dürfen nicht die funktionale Semantik beeinflussen.

---

# 22. Fehlercodes

Stabile Diagnosecodes einführen.

## 22.1 Compiler

```text
RULE_IO_ERROR
GROOVY_SYNTAX_ERROR
GROOVY_COMPILE_ERROR
DSL_MISSING_TARGET
DSL_MISSING_MESSAGE
DSL_MISSING_CHECK
DSL_DUPLICATE_RULE_ID
DSL_INVALID_CLOSURE_ARITY
DSL_INVALID_RETURN_TYPE
SECURITY_GRAB_NOT_ALLOWED
```

## 22.2 INTERLIS-Vorbereitung

```text
MODEL_RESOLUTION_FAILED
UNKNOWN_TARGET_CLASS
MIXED_INTERLIS_VERSION
GENERATED_MODEL_INVALID
CUSTOM_FUNCTION_NAME_CONFLICT
RUNTIME_MODEL_MISSING
```

## 22.3 Worker

```text
WORKER_START_FAILED
WORKER_PROTOCOL_ERROR
WORKER_VERSION_MISMATCH
WORKER_TIMEOUT
WORKER_CANCELLED
WORKER_CRASHED
WORKER_IO_ERROR
```

## 22.4 Trust

```text
RULE_FILE_MISSING
RULE_FILE_UNREADABLE
RULE_FILE_UNTRUSTED
RULE_FILE_CHANGED
RULE_SNAPSHOT_FAILED
```

Die UI darf nicht anhand englischer Exceptiontexte Statuslogik ableiten. Sie verwendet Codes und lokalisierte Texte.

---

# 23. Zu entfernender oder zu vereinfachender Code

Der Agent muss nach Abschluss jeder Phase nach Dead Code suchen.

Mindestens prüfen:

- `ValidationModelGenerator.ruleTargetClasses`;
- ungenutzter `perFile`-Parameter bei Duplicate-Prüfung;
- doppelte Duplicate-ID-Prüfungen;
- ungenutzte Builder-Felder in `WorkerProcessManager`;
- ungenutzte Worker-Protokoll-DTOs;
- leere `GroovyRulesPanel.initialize()`;
- ungenutzte Variable `count` in `formatOptionsSummary`;
- ungenutzter `sourceFiles`-Parameter in `DiagnosticsPanel`;
- ungenutzte `CONTEXT_KEY`;
- ungenutzte Imports;
- Methoden, die nur alte Migrationspfade bedienen;
- dokumentierte Klassen, die nicht mehr existieren oder anders funktionieren.

Keine blosse Kommentierung mit `TODO`; tatsächlich entfernen oder sauber integrieren.

---

# 24. Dokumentation

## 24.1 Zu aktualisieren

```text
README.md
docs/development/current-architecture.md
docs/groovy-validation/quickstart.md
docs/groovy-validation/dsl-reference.md
docs/groovy-validation/security.md
docs/groovy-validation/worker-process.md
docs/groovy-validation/troubleshooting.md
```

## 24.2 `current-architecture.md`

Das bestehende Dokument darf nicht weiterhin behaupten, es gebe keine Groovy-Runtime.

Möglichkeiten:

- vollständig aktualisieren;
- oder in `baseline-architecture-before-groovy.md` umbenennen.

## 24.3 Security-Dokument

Muss klar sagen:

- Groovy ist ausführbarer Code;
- Worker ist keine Sandbox;
- Worker schützt hauptsächlich Desktopprozess, Speicher und Abbruchfähigkeit;
- Dateisystem- und Netzwerkzugriff werden nicht zuverlässig verhindert;
- nur vertrauenswürdige lokale Regeln verwenden.

## 24.4 Manuelle Testanleitung

Dokumentieren:

1. gültige Regel hinzufügen;
2. Trust bestätigen;
3. Datei prüfen;
4. Validierung ausführen;
5. Datei ändern;
6. erneute Trust-Abfrage beobachten;
7. Worker abbrechen;
8. Fehlerdiagnose öffnen.

---

# 25. Commit- und Arbeitsstrategie für den Agenten

Empfohlene Commits:

```text
1. test: add external ili2c and ilivalidator fixture verification
2. refactor: introduce immutable validation configuration
3. fix: separate rule trust store from profiles
4. refactor: introduce trusted rule source snapshots
5. fix: retain groovy classloader for compiled rule lifecycle
6. fix: enforce boolean DSL predicates and block Grab annotations
7. fix: resolve INTERLIS models with repository semantics
8. fix: generate deterministic 2.3 and 2.4 validation models
9. refactor: unify validation context implementations
10. refactor: share rule evaluator across plugin and test harness
11. fix: merge custom functions and guarantee temp cleanup
12. fix: replace worker protocol and implement reliable timeout
13. refactor: split validation executors from GUI facade
14. fix: migrate rule preferences and trust data
15. fix: clarify rule management UI states
16. fix: make rule workshop use production semantics
17. docs: update architecture, security and troubleshooting
```

Jeder Commit:

- baut;
- hat passende Tests;
- enthält keine zufälligen Formatierungsänderungen in unbeteiligten Dateien.

---

# 26. Globale Definition of Done

Die Arbeit ist erst abgeschlossen, wenn alle folgenden Punkte erfüllt sind.

## 26.1 Funktional

- normale Validierung ohne Regeln funktioniert unverändert;
- gültige Groovy-Regel wird über generierten INTERLIS-Constraint ausgeführt;
- Worker ist Standard;
- In-Process ist optional;
- Worker und In-Process liefern äquivalente Resultate;
- Cross-Object-Regeln sehen alle benötigten Klassen;
- Regelwerkstatt verwendet denselben Evaluationskern;
- 2.3 und 2.4 funktionieren ohne String-Replacement-Hack.

## 26.2 Sicherheit

- kein Groovy-Code vor Trust-Entscheidung;
- Snapshot verhindert Austausch nach Hashprüfung;
- `@Grab` ist blockiert;
- Worker schützt Desktop-JVM vor `System.exit`, OOM und Endlosschleife;
- Dokumentation bezeichnet Worker nicht als Sandbox.

## 26.3 Robustheit

- Worker-Resultat enthält korrekten Typ;
- unabhängiger Timeout;
- stderr wird kontinuierlich geleert;
- Cancellation funktioniert;
- Temp-Dateien werden immer entfernt;
- ClassLoader wird korrekt geschlossen;
- keine Custom Functions überschrieben.

## 26.4 Qualität

- keine öffentlichen mutablen Optionscontainer;
- keine doppelten Mapper;
- keine parallele Rule-Evaluationslogik;
- keine still geschluckten relevanten Exceptions;
- Dead Code entfernt;
- stabile Diagnosecodes.

## 26.5 UX

- Vertrauen und Gültigkeit getrennt;
- echte Regelanzahl;
- keine still übersprungenen aktivierten Regeln;
- Dark Mode funktioniert;
- Fensterzustand funktioniert;
- Diagnosen sind lesbar, kopierbar und dateibezogen.

## 26.6 Tests

- Unit-, Contract-, Integration- und E2E-Tests grün;
- echter Workerprozess getestet;
- gefährliche Regeln nur im Worker getestet;
- alle erzeugten `.ili`-Dateien mit ili2c geprüft;
- alle erzeugten `.xtf`-/`.itf`-Dateien mit ilivalidator geprüft;
- Logs unter `build/reports/interlis-validation`;
- CI auf den unterstützten Plattformen grün.

---

# 27. Abschlussbericht des Coding-Agenten

Nach Abschluss muss der Agent einen Bericht liefern mit:

```text
1. Zusammenfassung
2. geänderte Architektur
3. Liste neuer Klassen
4. Liste entfernter Klassen und Dead-Code-Bereinigungen
5. behobene Bugs
6. verbleibende Einschränkungen
7. ausgeführte Gradle-Tasks
8. verwendete ili2c-Version
9. verwendete ilivalidator-Version
10. geprüfte ILI-Dateien
11. geprüfte Transferdateien
12. Worker-E2E-Ergebnisse
13. manuelle UI-Tests
14. bekannte Risiken
```

Zusätzlich soll er die Ausgabe folgender Befehle zusammenfassen:

```bash
./gradlew clean test
./gradlew verifyInterlisFixtures
./gradlew groovyValidationE2E
./gradlew check
```

Der Agent darf die Arbeit nicht als abgeschlossen bezeichnen, wenn einer dieser Schritte fehlschlägt oder übersprungen wurde.

---

# 28. Referenzbefehle

## Modell direkt prüfen

```bash
ILI2C_JAR="${ILI2C_JAR:-/Users/stefan/apps/ili2c-5.6.8/ili2c.jar}"

java -jar "$ILI2C_JAR" \
  --modeldir "%ILI_DIR;http://models.interlis.ch/;%JAR_DIR" \
  src/test/resources/groovy-validation/models/v24/GroovyValidationTest24.ili
```

## Transferdatei direkt prüfen

```bash
ILIVALIDATOR_JAR="${ILIVALIDATOR_JAR:-/Users/stefan/apps/ilivalidator-1.15.0/ilivalidator-1.15.0.jar}"

java -jar "$ILIVALIDATOR_JAR" \
  --models GroovyValidationTest24 \
  --modeldir "src/test/resources/groovy-validation/models/v24;http://models.interlis.ch/" \
  src/test/resources/groovy-validation/data/v24-valid.xtf
```

## Negativfixture prüfen

```bash
set +e
java -jar "$ILIVALIDATOR_JAR" \
  --models GroovyValidationTest24 \
  --modeldir "src/test/resources/groovy-validation/models/v24;http://models.interlis.ch/" \
  src/test/resources/groovy-validation/data/v24-invalid.xtf \
  > build/reports/interlis-validation/ilivalidator/v24-invalid.log 2>&1
STATUS=$?
set -e

if [ "$STATUS" -eq 0 ]; then
  echo "Expected invalid fixture to fail, but validation succeeded."
  exit 1
fi

grep -q "EXPECTED_RULE_OR_ERROR_TEXT" \
  build/reports/interlis-validation/ilivalidator/v24-invalid.log
```

---

# 29. Letzte Anweisung an den Coding-Agenten

Beginne nicht mit kosmetischen UI-Änderungen.

Arbeite in dieser Reihenfolge:

1. externe INTERLIS-Fixture-Prüfung;
2. immutable Konfiguration;
3. Trust und Snapshots;
4. Compiler- und ClassLoader-Lifecycle;
5. INTERLIS-Modellauflösung und Modellgenerator;
6. Context und Evaluator;
7. ilivalidator-Integration;
8. Worker;
9. Persistenz;
10. UI;
11. Werkstatt;
12. typisierte API;
13. Dokumentation und vollständige E2E-Abnahme.

Bei jeder neu erzeugten oder veränderten INTERLIS-Datei gilt weiterhin:

> Kein Commit ohne erfolgreiche Prüfung mit ili2c beziehungsweise ilivalidator.
