# Spezifikation und LLM-Anweisung: moderne Desktop-GUI für ilivalidator

**Arbeitsname / Repo-Empfehlung:** `ilivalidator-desktop`  
**Alternative Repo-Namen:** `ilivalidator-gui`, `ilivalidator-flatlaf`, `ili-validator-desktop`  
**Empfehlung:** `ilivalidator-desktop`, weil das Endprodukt nicht nur ein GUI-Panel ist, sondern eine eigenständige Desktop-Anwendung rund um ilivalidator inklusive Profilen, Repository-Werkzeugen, Logging, Exporten und Einstellungen.

## 1. Zielbild

Es soll eine moderne, fachlich seriöse Desktop-Anwendung für ilivalidator entstehen. Die Anwendung ersetzt die heutige sehr dichte Swing-Maske durch ein ruhiges FlatLaf-basiertes GUI. Sie soll für einfache Fälle sofort verständlich sein, aber schrittweise alle Optionen des Kommandozeilenprogramms und der bestehenden ilivalidator-Konfigurationsmechanismen unterstützen.

Das Hauptprinzip lautet:

> **Ein Hauptfenster. Keine Wizard-Pflicht. Keine zusätzliche Startseite. Seltene oder globale Funktionen werden über modale Dialoge oder ausklappbare Expertenbereiche angeboten.**

Der normale Benutzer soll nur Folgendes sehen:

1. Transferdatei(en) auswählen oder per Drag & Drop ablegen.
2. optional Profil / Konfiguration wählen.
3. Validieren.
4. Ergebnis lesen.

Power-User sollen zusätzlich Zugriff auf alle ilivalidator-Optionen haben: Modell-Repositories, explizite Modellnamen, Referenzdaten, RefMapping, Scope, Runtime-Parameter, Basket-Vorgaben, ITF-/XTF-Geometrieoptionen, Log-Ausgaben, Plugins, Proxy, Meta-Konfiguration, Repository-Werkzeuge und ilidata.xml-Werkzeuge.

## 2. Technologieentscheid

- Sprache: **Java 25**. Gradle Groovy.
- GUI: **Swing**.
- Look & Feel: **FlatLaf**.
- Build: **Gradle** mit Java Toolchains.
- Zielplattformen: Windows, macOS, Linux.
- Architektur: klassische Swing-Desktop-App, keine WebView, kein JavaFX.
- Validierungs-Engine: ilivalidator wird als Bibliothek verwendet. Für Validierung zuerst `org.interlis2.validator.Validator.runValidation(...)`. Für Repository-/ilidata-Werkzeuge können in frühen Phasen direkte APIs oder ein separater Prozess verwendet werden, falls bestehende Klassen zu stark CLI-orientiert sind.

FlatLaf soll vor der Erzeugung irgendeiner Swing-Komponente initialisiert werden, z.B. mit `FlatLightLaf.setup()`.

## 3. Quellenlage und relevante ilivalidator-Funktionen

Die Analyse basiert auf folgenden ilivalidator-Komponenten:

- `org.interlis2.validator.Main`: Kommandozeilenargumente und Tool-Modi.
- `org.interlis2.validator.Validator`: zentrale API, Settings, Log-Setup, Modellauflösung, Referenzdaten, Runtime-Parameter, Validierung.
- `org.interlis2.validator.gui.MainFrame`: heutiges GUI.
- `docs/ilivalidator.rst`: Benutzeranleitung und Referenz.
- `CreateIliDataTool`, `UpdateIliDataTool`, `CheckRepoDataTool`: zusätzliche Repository-/ilidata-Werkzeuge.

### 3.1 Zentrale Validierungsfunktion

Die neue GUI soll die Validierung nicht neu implementieren, sondern eine saubere GUI-Schicht um die bestehende API bauen:

```java
boolean ok = Validator.runValidation(dataFiles, settings);
```

Dabei sind `dataFiles` die zu validierenden Transferdateien und `settings` ein `ch.ehi.basics.settings.Settings`-Objekt mit allen gewählten Optionen.

### 3.2 Bestehende Hauptoptionen aus der CLI

Die GUI muss langfristig mindestens folgende Optionen unterstützen.

| Kategorie | CLI-Option | Bedeutung | GUI-Platzierung |
|---|---|---|---|
| Start | `--gui` | GUI starten | nicht sichtbar, App startet direkt als GUI |
| Eingabe | positional `file.xtf`, `file.itf`, URL, `ilidata:...` | zu validierende Transferdaten | Hauptfenster, Abschnitt **Transferdatei(en)** |
| Modelle | `--models` | explizite Modellnamen, Semikolon-getrennt | ausklappbarer Abschnitt **Modelle** |
| Modelle | `--modeldir` | Modellverzeichnisse / Repositories | modaler Dialog **Repositories** oder Einstellungen |
| Referenzdaten | `--refdata` | Referenzdaten, auch `ilidata:DatasetId` | ausklappbarer Abschnitt **Referenzdaten** |
| Referenzdaten | `--refmapping` | Mapping zur Herleitung benötigter Referenzdaten | Abschnitt **Referenzdaten** |
| Referenzdaten | `--scope` | Validierungsumfang, z.B. Gemeinde-ID oder Kanton | Abschnitt **Referenzdaten** |
| Konfiguration | `--config` | Validierungs-Konfiguration, INI | Hauptfenster, Abschnitt **Profil / Konfiguration** |
| Konfiguration | `--metaConfig` | Meta-Konfiguration, INI | Abschnitt **Profil / Konfiguration**, erweitert |
| Runtime | `--runtimeParams` | INTERLIS-Laufzeitparameter `name=value;...` | Expertenbereich **Runtime-Parameter** |
| Basket-Umfang | `--mandatoryBaskets` | erforderliche Topics | Expertenbereich **Umfang der Transferdatei** |
| Basket-Umfang | `--optionalBaskets` | erlaubte optionale Topics | Expertenbereich **Umfang der Transferdatei** |
| Basket-Umfang | `--bannedBaskets` | verbotene Topics | Expertenbereich **Umfang der Transferdatei** |
| Validierung | `--forceTypeValidation` | Typprüfungs-Konfiguration einschränken | Expertenbereich **Prüfungen** |
| Validierung | `--disableAreaValidation` | AREA-Topologieprüfung ausschalten | Expertenbereich **Prüfungen / Geometrie** |
| Validierung | `--disableConstraintValidation` | Constraints ausschalten | Expertenbereich **Prüfungen** |
| Validierung | `--multiplicityOff` | Multiplizitätsprüfung global ausschalten | Expertenbereich **Prüfungen** |
| Referenzen | `--allObjectsAccessible` | alle referenzierten Objekte sind zugänglich | Abschnitt **Referenzdaten**, mit Hilfetext |
| ITF | `--allowItfAreaHoles` | ITF AREA-Holes erlauben | Expertenbereich **ITF / Geometrie** |
| XTF/Geometrie | `--simpleBoundary` | nur einfache BOUNDARY-Elemente zulassen | Expertenbereich **XTF / Geometrie** |
| ITF | `--skipPolygonBuilding` | Polygonbildung überspringen | Expertenbereich **ITF / Geometrie** |
| Performance | `--singlePass` | zweite Validierungspässe überspringen | Expertenbereich **Performance** |
| Log | `--log` | Text-Logdatei schreiben | Abschnitt **Ausgabe / Logging** |
| Log | `--logtime` | Zeitstempel in Logdatei | Abschnitt **Ausgabe / Logging** |
| Log | `--xtflog` | IliVErrors-XTF schreiben | Abschnitt **Ausgabe / Logging** |
| Log | `--csvlog` | IliVErrors-CSV schreiben | Abschnitt **Ausgabe / Logging** |
| Plugins | `--plugins` | Plugin-Ordner mit JARs | globale Einstellungen **Plugins** |
| Netzwerk | `--proxy` | Proxy-Host | globale Einstellungen **Netzwerk / Proxy** |
| Netzwerk | `--proxyPort` | Proxy-Port | globale Einstellungen **Netzwerk / Proxy** |
| Debug | `--verbose` | detailliertere Meldungen | Expertenbereich **Debug / Log** |
| Debug | `--trace` | Trace-Meldungen | Expertenbereich **Debug / Log** |
| Info | `--help` | Hilfe anzeigen | Hilfe-Dialog / Dokumentation |
| Info | `--version` | Version anzeigen | About-Dialog |

### 3.3 Repository- und ilidata-Werkzeuge

ilivalidator enthält zusätzlich Tool-Modi, die nicht direkt Teil eines einzelnen Validierungslaufs sind. Diese gehören nicht ins einfache Validierungsformular, sondern in einen separaten Bereich **Werkzeuge**.

| Tool-Modus | CLI-Optionen | GUI-Platzierung |
|---|---|---|
| Repository-Daten prüfen | `--check-repo-data repositoryUrl` | Tab oder Screen **Werkzeuge → Repository prüfen** |
| neues ilidata.xml erzeugen | `--createIliData --ilidata out.xml --repos folderOrUrl [--srcfiles files.txt]` | **Werkzeuge → ilidata.xml erzeugen** |
| ilidata.xml aktualisieren | `--updateIliData --ilidata out.xml --repos repository --datasetId datasetId newVersionOfData.xml` | **Werkzeuge → ilidata.xml aktualisieren** |

Hinweis: `CreateIliDataTool` und `UpdateIliDataTool` sind im Quellcode als `@Deprecated` markiert und geben eine Meldung aus, dass das neue `ilimanager`-Tool verwendet werden soll. Das GUI soll diese Werkzeuge trotzdem unterstützen, aber die Oberfläche muss einen Hinweis anzeigen: **„Dieses Werkzeug ist historisch / deprecated; wenn verfügbar, soll ilimanager bevorzugt werden.“**

### 3.4 INI-Konfigurationen und Meta-Konfigurationen

Die GUI muss langfristig nicht nur CLI-Schalter setzen, sondern auch mit bestehenden INI-Konfigurationen umgehen können.

Globale INI-Konfigurationsparameter im Abschnitt `PARAMETER`, die unterstützt oder zumindest angezeigt/bearbeitet werden sollen:

- `additionalModels`
- `validation`
- `areaOverlapValidation`
- `constraintValidation`
- `defaultGeometryTypeValidation`
- `allowOnlyMultiplicityReduction`
- `allObjectsAccessible`
- `multiplicity`
- `disableRounding`
- `simpleBoundary`
- `disableAreAreasMessages`
- `verifyModelVersion`
- `mandatoryBaskets`
- `optionalBaskets`
- `bannedBaskets`

Meta-Konfigurationen sollen folgende Einträge kennen:

- `[CONFIGURATION] baseConfig`
- `[CONFIGURATION] org.interlis2.validator.config`
- `[CONFIGURATION] ch.interlis.referenceData`
- `[ch.ehi.ilivalidator] models`
- `[ch.ehi.ilivalidator] config`
- `[ch.ehi.ilivalidator] forceTypeValidation`
- `[ch.ehi.ilivalidator] disableAreaValidation`
- `[ch.ehi.ilivalidator] disableConstraintValidation`
- `[ch.ehi.ilivalidator] multiplicityOff`
- `[ch.ehi.ilivalidator] allObjectsAccessible`
- `[ch.ehi.ilivalidator] allowItfAreaHoles`
- `[ch.ehi.ilivalidator] simpleBoundary`
- `[ch.ehi.ilivalidator] skipPolygonBuilding`
- `[ch.ehi.ilivalidator] mandatoryBaskets`
- `[ch.ehi.ilivalidator] optionalBaskets`
- `[ch.ehi.ilivalidator] bannedBaskets`
- `[ch.ehi.ilivalidator] refmapping`

Zusätzlich muss der Editor unbekannte INI-Sektionen und unbekannte Keys erhalten können, damit bestehende Fachkonfigurationen nicht zerstört werden.

## 4. UX-Konzept

### 4.1 Fenstertypen

Es gibt nur wenige Fenstertypen:

1. **Hauptfenster**: Validierung, Ergebnis, optional Werkzeuge. Siehe "./mockups/mockup1.png"
2. **Einstellungsdialog**: modal, globale Einstellungen.
3. **Repository-Dialog**: modal, Modell-Repositories / `--modeldir`.
4. **Dateiauswahl-Dialoge**: systemnahe JFileChooser-Dialoge.
5. **About/Hilfe-Dialog**: modal oder Browser-Link.

Kein separater Startdialog. Kein Wizard als Pflichtweg.

### 4.2 Hauptfenster: Standardansicht

Das Hauptfenster zeigt standardmässig nur die wichtigsten Dinge.

```text
┌──────────────────────────────────────────────────────────────────────┐
│ ilivalidator                    [Repositories] [Einstellungen] [?]   │
├──────────────────────────────────────────────────────────────────────┤
│ 1. Transferdatei(en)                                                │
│ ┌──────────────────────────────────────────────────────────────────┐ │
│ │ Dateien hier ablegen oder Datei(en) auswählen…                  │ │
│ └──────────────────────────────────────────────────────────────────┘ │
│ Datei-Liste mit Status, Grösse, Entfernen-Aktion                    │
│                                                                      │
│ 2. Profil / Konfiguration                                           │
│ [Standard] [Konfiguration wählen…] [Meta-Konfiguration…]             │
│                                                                      │
│ 3. Validierung                                                       │
│ [ Validieren ] [Optionen anzeigen] [Optionen zurücksetzen]           │
│                                                                      │
│ Ergebnis                                                             │
│ ┌──────────────────────────────────────────────────────────────────┐ │
│ │ Statusbanner: erfolgreich / fehlgeschlagen / läuft              │ │
│ │ Tabs: Übersicht | Meldungen | Roh-Log                           │ │
│ └──────────────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────────┘
```

### 4.3 Hauptfenster: erweiterte Optionen

Wenn **Optionen anzeigen** geklickt wird, erscheint unterhalb oder rechts ein ausklappbarer Bereich mit Gruppen. Der einfache Workflow bleibt sichtbar.

Empfohlene Gruppen:

1. **Modelle**
   - Modellermittlung: automatisch / explizit.
   - Explizite Modellnamen.
   - Button: Repositories bearbeiten.
2. **Referenzdaten**
   - Referenzdaten-Dateien / `ilidata:...`.
   - RefMapping-Dateien / `ilidata:...`.
   - Scope.
   - Toggle `allObjectsAccessible` mit Erklärung.
3. **Prüfungen**
   - Constraint-Prüfung deaktivieren.
   - AREA-Prüfung deaktivieren.
   - Multiplizität deaktivieren.
   - forceTypeValidation.
   - singlePass.
4. **ITF / XTF / Geometrie**
   - skipPolygonBuilding.
   - allowItfAreaHoles.
   - simpleBoundary.
5. **Umfang der Transferdatei**
   - mandatoryBaskets.
   - optionalBaskets.
   - bannedBaskets.
   - Hilfetext zu `ANY`.
6. **Runtime-Parameter**
   - Tabelleneditor `Parametername` / `Wert`.
   - Export als Semikolon-Liste.
7. **Ausgabe / Logging**
   - Text-Logdatei.
   - Zeitstempel.
   - XTF-Log.
   - CSV-Log.
   - verbose.
   - trace.

### 4.4 Ergebnisbereich

Das heutige Popup nach der Validierung soll ersetzt werden. Das Ergebnis bleibt im Hauptfenster sichtbar.

Statusvarianten:

```text
✓ Validierung erfolgreich
  0 Fehler, 2 Warnungen, 1 Hinweis | Dauer: 4.2 s | beendet: 2026-06-02 15:42
```

```text
✕ Validierung fehlgeschlagen
  12 Fehler, 4 Warnungen | Dauer: 6.9 s | beendet: 2026-06-02 15:42
```

```text
⏳ Validierung läuft…
  Modelle werden kompiliert… | Objekte gelesen: 12'345
```

Tabs:

- **Übersicht**: Status, Datenfiles, Modelle, Anzahl Fehler/Warnungen/Hinweise, Dauer, verwendete Optionen.
- **Meldungen**: strukturierte Tabelle.
- **Roh-Log**: unveränderter ilivalidator-Logtext.

Meldungstabelle:

| Spalte | Inhalt |
|---|---|
| Typ | Fehler, Warnung, Hinweis, Info |
| Meldung | Originalmeldung |
| Datei | Datenquelle, falls bekannt |
| Objekt / Zeile | aus Meldung oder Logger, falls ermittelbar |
| Modell / Element | falls ermittelbar |
| Aktion | kopieren, Details anzeigen |

### 4.5 Einstellungen-Dialog

Der Einstellungsdialog ist modal und enthält globale, selten geänderte Dinge. Siehe auch  "./mockups/mockup2.png"

```text
┌────────────────────────────────────────────────────────────┐
│ Einstellungen                                              │
├───────────────┬────────────────────────────────────────────┤
│ Allgemein     │ Sprache                                    │
│ Darstellung   │ Look & Feel: FlatLaf Light/Dark/System     │
│ Repositories  │ Default-Modellrepositories                 │
│ Netzwerk      │ Proxy Host / Port                          │
│ Plugins       │ Plugin-Ordner                              │
│ Logging       │ Default-Logverhalten                       │
│ Erweitert     │ Settings-Datei, Debug, Reset               │
├───────────────┴────────────────────────────────────────────┤
│ [Zurücksetzen]                         [OK] [Abbrechen]    │
└────────────────────────────────────────────────────────────┘
```

### 4.6 Repository-Werkzeuge

Die Werkzeuge sollen in einem separaten Hauptfenster-Tab oder über eine linke, sehr schmale Navigation erreichbar sein. Nicht in der Standard-Validierungsansicht.

Empfohlen:

- Haupt-Tab **Validierung**.
- Haupt-Tab **Werkzeuge**.
- Innerhalb von Werkzeuge drei Cards:
  - Repository prüfen.
  - ilidata.xml erzeugen.
  - ilidata.xml aktualisieren.

## 5. Architektur

### 5.1 Module

Empfohlene Gradle-Struktur:

```text
ilivalidator-desktop/
├── settings.gradle.kts
├── build.gradle.kts
├── app/
│   ├── build.gradle.kts
│   └── src/main/java/ch/interlis/ilivalidatordesktop/...
├── docs/
│   ├── gui-spec.md
│   └── screenshots/
└── README.md
```

Falls das Projekt direkt im ilivalidator-Repository umgesetzt wird, soll die Paketstruktur entsprechend angepasst werden, aber die Trennung in UI, Core-Adapter, Settings und Ergebnisdaten bleibt gleich.

### 5.2 Package-Struktur

```text
ch.interlis.ilivalidatordesktop
├── App.java
├── ui
│   ├── MainFrame.java
│   ├── HeaderPanel.java
│   ├── TransferFilesPanel.java
│   ├── ProfilePanel.java
│   ├── RunPanel.java
│   ├── AdvancedOptionsPanel.java
│   ├── ResultPanel.java
│   ├── MessagesTablePanel.java
│   ├── RawLogPanel.java
│   ├── SettingsDialog.java
│   ├── RepositoryDialog.java
│   └── tools
│       ├── ToolsPanel.java
│       ├── CheckRepositoryPanel.java
│       ├── CreateIliDataPanel.java
│       └── UpdateIliDataPanel.java
├── core
│   ├── IlivalidatorFacade.java
│   ├── ValidationRunRequest.java
│   ├── ValidationRunResult.java
│   ├── ValidationOptions.java
│   ├── RepositoryToolRequest.java
│   ├── LogCaptureListener.java
│   └── SettingsMapper.java
├── config
│   ├── AppPreferences.java
│   ├── RecentFiles.java
│   ├── ValidationProfile.java
│   ├── ProfileRepository.java
│   └── IniConfigModel.java
└── util
    ├── SwingTasks.java
    ├── FileDropSupport.java
    ├── UiText.java
    └── Icons.java
```

### 5.3 Zentrale Datenobjekte

```java
public record ValidationRunRequest(
    List<String> dataFiles,
    ValidationOptions options
) {}
```

```java
public final class ValidationOptions {
    public List<String> modelNames;
    public List<String> modelDirectories;
    public List<String> referenceData;
    public List<String> referenceMappings;
    public String validationScope;
    public String configFile;
    public String metaConfigFile;
    public Map<String, String> runtimeParameters;
    public List<String> mandatoryBaskets;
    public List<String> optionalBaskets;
    public List<String> bannedBaskets;
    public boolean forceTypeValidation;
    public boolean disableAreaValidation;
    public boolean disableConstraintValidation;
    public boolean multiplicityOff;
    public boolean allObjectsAccessible;
    public boolean allowItfAreaHoles;
    public boolean simpleBoundary;
    public boolean skipPolygonBuilding;
    public boolean singlePass;
    public String textLogFile;
    public boolean logTime;
    public String xtfLogFile;
    public String csvLogFile;
    public boolean verbose;
    public boolean trace;
    public String pluginFolder;
    public String proxyHost;
    public String proxyPort;
}
```

```java
public record ValidationRunResult(
    boolean ok,
    Instant startedAt,
    Instant finishedAt,
    Duration duration,
    List<ValidationMessage> messages,
    String rawLog,
    Map<String, String> runMetadata
) {}
```

```java
public record ValidationMessage(
    Severity severity,
    String message,
    String dataSource,
    String objectOrLine,
    String modelElement
) {}
```

### 5.4 Settings-Mapping

Die Klasse `SettingsMapper` ist zentral. Sie übersetzt GUI-Optionen in ilivalidator-Settings.

Beispiele:

```java
settings.setValue(Validator.SETTING_MODELNAMES, joinSemicolon(options.modelNames));
settings.setValue(Validator.SETTING_ILIDIRS, joinSemicolon(options.modelDirectories));
settings.setValue(Validator.SETTING_REF_DATA, joinSemicolon(options.referenceData));
settings.setValue(Validator.SETTING_REF_MAPPING_DATA, joinSemicolon(options.referenceMappings));
settings.setValue(Validator.SETTING_VALIDATION_SCOPE, blankToNull(options.validationScope));
settings.setValue(Validator.SETTING_CONFIGFILE, blankToNull(options.configFile));
settings.setValue(Validator.SETTING_META_CONFIGFILE, blankToNull(options.metaConfigFile));
settings.setValue(Validator.SETTING_RUNTIME_PARAMETERS, toRuntimeParameterString(options.runtimeParameters));
settings.setValue(Validator.SETTING_MANDATORY_BASKETS, joinSemicolon(options.mandatoryBaskets));
settings.setValue(Validator.SETTING_OPTIONAL_BASKETS, joinSemicolon(options.optionalBaskets));
settings.setValue(Validator.SETTING_BANNED_BASKETS, joinSemicolon(options.bannedBaskets));
```

Für Boolean-Optionen nur dann Werte setzen, wenn die Option aktiviert ist. Dadurch bleibt das Default-Verhalten von ilivalidator erhalten.

Beispiele:

```java
if (options.disableAreaValidation) {
    settings.setValue(Validator.SETTING_DISABLE_AREA_VALIDATION, Validator.TRUE);
}
if (options.disableConstraintValidation) {
    settings.setValue(Validator.SETTING_DISABLE_CONSTRAINT_VALIDATION, Validator.TRUE);
}
if (options.multiplicityOff) {
    settings.setValue(Validator.SETTING_MULTIPLICITY_VALIDATION, ValidationConfig.OFF);
}
if (options.skipPolygonBuilding) {
    settings.setValue(ch.interlis.iox_j.validator.Validator.CONFIG_DO_ITF_LINETABLES,
        ch.interlis.iox_j.validator.Validator.CONFIG_DO_ITF_LINETABLES_DO);
}
if (options.singlePass) {
    settings.setValue(ch.interlis.iox_j.validator.Validator.CONFIG_DO_SINGLE_PASS,
        ch.interlis.iox_j.validator.Validator.CONFIG_DO_SINGLE_PASS_DO);
}
```

### 5.5 Threading

- Validierung darf nie auf dem Swing Event Dispatch Thread laufen.
- Für Phase 1 genügt `SwingWorker<ValidationRunResult, LogEvent>`.
- UI-Updates erfolgen ausschliesslich auf dem EDT.
- Während Validierung läuft:
  - Button **Validieren** deaktivieren.
  - Button **Abbrechen** anzeigen, wenn technisch möglich.
  - Datei-/Optionseingaben sperren oder vor Änderung warnen.

Abbrechen ist in Phase 1 optional. Ab Phase 4 soll geprüft werden, ob ein Prozess-basierter Runner für harte Abbrüche sinnvoller ist als ein Thread-Abbruch.

### 5.6 Logging

Die Anwendung braucht einen eigenen Log-Listener für `EhiLogger`.

Anforderungen:

- Roh-Log vollständig sammeln.
- Severity erkennen: Info, Warning, Error, Adaptation, Trace.
- Während des Laufs live in UI anzeigen.
- Nach dem Lauf Meldungen in Tabelle anzeigen.
- Log-Listener nach jedem Lauf sauber deregistrieren.
- Standard-Logger nicht dauerhaft kaputt machen.

Für Phase 1 darf die Tabelle aus einfachen Regex-Regeln entstehen. Später soll ein besseres Mapping implementiert werden.

## 6. Realisierungsphasen

Jede Phase muss ein lauffähiges Produkt liefern. Keine Phase darf nur Refactoring ohne startbare Anwendung sein.

### Phase 0: Projekt-Skelett und technischer Durchstich

**Ziel:** Startbare Java-25-Swing-App mit FlatLaf und ilivalidator-Abhängigkeit.

Funktionen:

- Gradle-Projekt mit Java Toolchain 25.
- `application`-Plugin.
- FlatLaf Light als Default.
- Hauptfenster mit Titel, Logo-Platzhalter und leerem Inhalt.
- Menü oder Header-Buttons: Einstellungen, Hilfe, Über.
- ilivalidator-Version im About-Dialog anzeigen.
- Einfacher Smoke-Test: App startet.

Akzeptanz:

- `./gradlew run` startet die App.
- Keine Swing-Komponente wird vor FlatLaf-Initialisierung erzeugt.
- Fenster öffnet auf Windows/macOS/Linux ohne Spezialcode.

### Phase 1: MVP-Validierung

**Ziel:** Ersatz für die heutige Basismaske: Datei wählen, optional Config, validieren, Roh-Log sehen.

Funktionen:

- Transferdateien per JFileChooser auswählen.
- Drag & Drop für lokale Dateien.
- Mehrere Dateien als Liste anzeigen.
- Config-Datei auswählen (`--config`).
- Meta-Config-Datei auswählen (`--metaConfig`).
- Explizite Modellnamen optional setzen (`--models`).
- Modell-Repositories als einfacher Text oder einfacher Dialog (`--modeldir`).
- Button **Validieren**.
- Validierung im Hintergrund.
- Ergebnisbanner erfolgreich/fehlgeschlagen.
- Roh-Log-Tab.
- Log leeren / Log kopieren.

Nicht in Phase 1:

- strukturierte Meldungstabelle muss noch nicht perfekt sein.
- Repository-Werkzeuge noch nicht.
- INI-Editor noch nicht.

Akzeptanz:

- Eine lokale `.xtf` oder `.itf` kann validiert werden.
- Eine ungültige Datei führt zu sichtbarem Fehlerstatus.
- App friert während Validierung nicht ein.
- Kein abschliessendes `JOptionPane` für Erfolg/Fehlschlag.

### Phase 2: Ergebnis- und Logging-Komfort

**Ziel:** Ergebnisse werden fachlich brauchbar dargestellt und exportierbar.

Funktionen:

- Tabs **Übersicht**, **Meldungen**, **Roh-Log**.
- Meldungstabelle mit Severity, Meldung, Datei, Objekt/Zeile, Modell/Element.
- Text-Logdatei (`--log`).
- Zeitstempel (`--logtime`).
- XTF-Log (`--xtflog`).
- CSV-Log (`--csvlog`).
- verbose (`--verbose`).
- trace (`--trace`).
- Ergebnis exportieren: Roh-Log, CSV der Meldungstabelle, ggf. JSON-Zusammenfassung.
- Statuszeile mit Dauer, Start/Ende, Anzahl Fehler/Warnungen/Hinweise.

Akzeptanz:

- Alle Log-Optionen sind im GUI erreichbar.
- Logdateien werden geschrieben, wenn ein Pfad gesetzt ist.
- Meldungstabelle bleibt auch bei grossem Log bedienbar.

### Phase 3: Modelle, Repositories und Referenzdaten

**Ziel:** Alle Funktionen rund um Modellauflösung und Referenzdaten sind sauber modelliert.

Funktionen:

- Repository-Dialog für `--modeldir` mit Liste:
  - lokaler Ordner,
  - HTTP(S)-Repository,
  - Platzhalter `%ITF_DIR`, `%JAR_DIR`.
- Standardwert anzeigen: `%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels`.
- Proxy-Einstellungen in globalem Settings-Dialog (`--proxy`, `--proxyPort`).
- Referenzdaten (`--refdata`) als Liste mit lokaler Datei, URL oder `ilidata:...`.
- RefMapping (`--refmapping`) als Liste.
- Scope (`--scope`) mit Hilfetext.
- `allObjectsAccessible` mit klarem Text:
  - Label: **Alle referenzierten Objekte sind zugänglich**.
  - Hilfetext: Aktivieren, wenn Daten + Referenzdaten zusammen alle Objekte enthalten, so dass externe Referenzen und Multiplizitäten vollständig geprüft werden können.
- Automatische Modellermittlung vs explizite Modellnamen deutlich anzeigen.

Akzeptanz:

- Validierung mit Referenzdaten funktioniert.
- `ilidata:...`-Eingaben werden nicht durch FileChooser kaputt gemacht, sondern als freie Quelle akzeptiert.
- Repository-Liste wird persistiert.

### Phase 4: Expertenoptionen vollständig für Validierungsläufe

**Ziel:** Alle Validierungsoptionen der CLI sind im GUI erreichbar.

Funktionen:

- Prüfungsoptionen:
  - `forceTypeValidation`
  - `disableAreaValidation`
  - `disableConstraintValidation`
  - `multiplicityOff`
  - `singlePass`
- Geometrie/ITF/XTF:
  - `skipPolygonBuilding`
  - `allowItfAreaHoles`
  - `simpleBoundary`
- Umfang:
  - mandatoryBaskets
  - optionalBaskets
  - bannedBaskets
  - Unterstützung des Spezialwerts `ANY`
- Runtime-Parameter:
  - Tabelleneditor `qualifizierter Parametername` / `Wert`
  - Import/Export als `name=value;name=value`
- Plugins:
  - globaler Plugin-Ordner (`--plugins`)
  - Anzeige, welche JARs gefunden wurden
  - optional Validierung, ob Ordner lesbar ist
- Profile:
  - aktuelle Optionen als Profil speichern
  - Profil laden
  - Profil duplizieren
  - Profil löschen

Akzeptanz:

- Jede CLI-Validierungsoption aus Abschnitt 3.2 ist über die GUI erreichbar.
- Profil speichert alle Optionen verlustfrei.
- Reset setzt nur GUI-Optionen zurück, nicht globale Repositories/Proxy.

### Phase 5: Repository- und ilidata-Werkzeuge

**Ziel:** Die nicht-validierenden Tool-Modi sind über einen separaten Werkzeuge-Bereich erreichbar.

Funktionen:

1. **Repository prüfen**
   - Eingabe: Repository-URL oder lokaler Ordner.
   - Option: Log-Ausgabe.
   - Funktion: `--check-repo-data`.
2. **ilidata.xml erzeugen**
   - Eingabe: Repository/Ordner (`--repos`).
   - Ausgabe: Ziel-`ilidata.xml` (`--ilidata`).
   - optional Datei-Liste (`--srcfiles`).
   - Funktion: `--createIliData`.
3. **ilidata.xml aktualisieren**
   - Eingabe: neue Datenversion.
   - Repository (`--repos`).
   - Dataset-ID (`--datasetId`).
   - Ausgabe-`ilidata.xml` (`--ilidata`).
   - Funktion: `--updateIliData`.

Technischer Hinweis:

- Da gewisse Tool-Klassen deprecated sind oder intern CLI-nah arbeiten, darf Phase 5 initial einen separaten Java-Prozess starten, um `System.exit`-Risiken und globale Logger-Nebenwirkungen zu isolieren.
- Später kann auf direkte API-Aufrufe umgestellt werden, wenn stabile öffentliche APIs vorhanden sind.

Akzeptanz:

- Alle drei Werkzeuge sind startbar.
- Ergebnis und Log erscheinen im GUI.
- Deprecated-Hinweis wird bei create/updateIliData angezeigt.

### Phase 6: INI-/MetaConfig-Editor und Polishing

**Ziel:** Umfangreiches Endprodukt für Fachanwender.

Funktionen:

- INI-Konfigurationsdatei öffnen, anzeigen, bearbeiten, speichern unter.
- Bekannte globale INI-Parameter als Formular.
- Unbekannte Sektionen/Keys im Roh-Editor erhalten.
- MetaConfig-Editor mit Formular für `baseConfig`, Validator-Config, Referenzdaten und ilivalidator-Abschnitt.
- Validierung eines Profils gegen Plausibilitätsregeln:
  - `--scope` ohne `--refmapping` ist zulässig, aber Hinweis anzeigen.
  - `--refmapping` ohne `--scope` ist zulässig, aber Hinweis anzeigen.
  - `--csvlog` und `--xtflog` dürfen parallel möglich sein.
  - `multiplicityOff` und `forceTypeValidation` semantisch erklären.
- Lokalisierung Deutsch/Englisch.
- Persistenz:
  - Fenstergrösse/-position.
  - letzte Dateien.
  - letzte Profile.
  - globale Einstellungen.
- Packaging:
  - `jpackage` für Windows/macOS/Linux.
  - App-Icon.
  - README mit Screenshots.

Akzeptanz:

- Benutzer kann einen wiederverwendbaren Validierungsworkflow als Profil speichern.
- Bestehende INI-Dateien werden beim Öffnen/Speichern nicht unnötig zerstört.
- App kann als installierbares Paket gebaut werden.

## 7. FlatLaf-Designrichtlinien

### 7.1 Look

- Default: FlatLaf Light.
- Optional: FlatLaf Dark und System Theme.
- Akzentfarbe: zurückhaltendes INTERLIS-Blau.
- Keine übertriebenen Schatten.
- Keine stark runden, verspielten Komponenten.
- Viel Weissraum.
- Klare, fachliche Sprache.

### 7.2 Komponenten

- `JPanel` mit MigLayout oder GridBagLayout. Für neue UI ist MigLayout empfohlen, falls zusätzliche Dependency akzeptiert wird; sonst GridBagLayout mit klaren Helpern.
- `JTable` für Meldungen.
- `JTextArea` oder `RSyntaxTextArea` nur optional für Roh-Log; Standard-Swing reicht.
- `JFileChooser` für Dateien, aber freie Textquellen für URLs und `ilidata:...` erlauben.
- Collapsible Panels für Expertenoptionen.
- `JTabbedPane` nur für Ergebnis und Werkzeuge; nicht für jeden kleinen Optionsbereich.

### 7.3 Beschriftungen

Deutsch als initiale UI-Sprache. Englische Übersetzung vorbereiten.

Beispiele:

| Technischer Name | UI-Label |
|---|---|
| Data file | Transferdatei(en) |
| Reference data file | Referenzdaten |
| Reference-Data mapping file | Referenzdaten-Mapping |
| Validation scope | Validierungsumfang / Scope |
| Model names | Modellnamen |
| Configuration file | Validierungs-Konfiguration |
| Meta-Configuration file | Meta-Konfiguration |
| xtflog file | Fehlerlog als XTF |
| csvlog file | Fehlerlog als CSV |
| Log file | Text-Logdatei |
| allObjectsAccessible | Alle referenzierten Objekte sind zugänglich |

## 8. Validierungsregeln im GUI

Die GUI soll vor dem Start eines Laufs einfache Plausibilitätschecks durchführen:

- Mindestens eine Transferdatei oder URL ist erforderlich.
- Lokale Dateien müssen existieren.
- Ausgabeordner für Logdateien müssen schreibbar sein.
- `modeldir` darf leer sein; dann Default verwenden.
- `runtimeParams` müssen `name=value` enthalten.
- Basket-Listen verwenden Semikolon oder Tabellenzeilen; intern immer Semikolon.
- `proxyPort` muss leer oder numerisch sein.
- Plugin-Ordner muss existieren, wenn gesetzt.

Warnungen statt harte Fehler:

- `trace` aktiviert: Hinweis auf sehr viele Meldungen.
- `disableConstraintValidation`: Hinweis, dass fachliche Constraints nicht geprüft werden.
- `disableAreaValidation`: Hinweis, dass Topologieprüfung ausgeschaltet ist.
- `singlePass`: Hinweis, dass Prüfungen entfallen können, die einen zweiten Pass benötigen.
- deprecated ilidata-Werkzeuge: Hinweis auf ilimanager.

## 9. Tests

### 9.1 Unit Tests

- `SettingsMapperTest`
  - jede Option wird korrekt gesetzt.
  - leere Werte werden nicht unnötig gesetzt.
  - Semikolon-Listen korrekt.
  - Runtime-Parameter korrekt.
- `ValidationProfileTest`
  - Speichern/Laden verlustfrei.
- `IniConfigModelTest`
  - unbekannte Keys bleiben erhalten.

### 9.2 Integration Tests

- Gültige Test-XTF validieren: Ergebnis OK.
- Ungültige Test-XTF validieren: Ergebnis nicht OK.
- Text-Log wird geschrieben.
- CSV-Log wird geschrieben.
- XTF-Log wird geschrieben.
- Referenzdatenlauf mit `--refdata`.
- Modellauflösung mit explizitem `--models` und `--modeldir`.

### 9.3 UI-Smoke-Tests

- App startet.
- Datei kann zur Liste hinzugefügt und entfernt werden.
- Optionen-Panel öffnet und schliesst.
- Einstellungen-Dialog öffnet und schliesst.
- Validieren-Button ist ohne Datei deaktiviert.

## 10. Nicht-Ziele

- Keine Neuimplementierung der INTERLIS-Validierung.
- Keine Webanwendung.
- Kein JavaFX.
- Keine erzwungene Wizard-Navigation.
- Kein separates Startfenster.
- Kein Entfernen bestehender CLI-Funktionalität.
- Keine Änderung am Verhalten von ilivalidator ohne explizite Tests.

## 11. LLM-Anweisung für die Umsetzung

Die folgende Anweisung kann direkt einem LLM-Coding-Agent gegeben werden.

---

Du implementierst eine moderne Desktop-GUI für ilivalidator in einem neuen Codeberg-Repository `ilivalidator-desktop`.

Arbeite strikt phasenweise. Jede Phase muss ein lauffähiges Produkt liefern. Implementiere nicht Phase 4, bevor Phase 1 stabil läuft. Mache kleine, nachvollziehbare Commits.

Technische Vorgaben:

- Java 25 verwenden.
- Swing verwenden.
- FlatLaf verwenden.
- Gradle verwenden.
- ilivalidator als Bibliothek integrieren oder, falls im ilivalidator-Repository gearbeitet wird, die bestehende Validierungslogik wiederverwenden.
- Keine Validierungslogik neu schreiben.
- Für Validierung primär `org.interlis2.validator.Validator.runValidation(String[] dataFiles, Settings settings)` verwenden.
- GUI-Code darf den Swing Event Dispatch Thread nicht blockieren.
- Validierungen laufen im Hintergrund.
- Logausgaben von `EhiLogger` erfassen und im GUI anzeigen.
- Log-Listener nach jedem Lauf sauber entfernen.

UX-Vorgaben:

- Es gibt ein Hauptfenster und modale Dialoge für Einstellungen, Repositories, Hilfe/About.
- Kein separater Startdialog.
- Kein Pflicht-Wizard.
- Das Hauptfenster zeigt standardmässig nur:
  1. Transferdatei(en)
  2. Profil / Konfiguration
  3. Validierung
  4. Ergebnis
- Expertenoptionen werden erst nach Klick auf „Optionen anzeigen“ sichtbar.
- Alle technischen Optionen müssen fachlich gruppiert werden.
- Deutsche UI-Labels verwenden; i18n vorbereiten.
- Ergebnis nicht mit `JOptionPane` melden, sondern im Hauptfenster als Statusbanner anzeigen.

Implementiere Phase 0:

1. Gradle-Projekt mit Java Toolchain 25 anlegen.
2. Dependency auf FlatLaf einrichten.
3. Dependency auf ilivalidator einrichten.
4. `App.java` mit FlatLaf-Initialisierung vor allen Swing-Komponenten.
5. `MainFrame` mit Header, leeren Inhaltsbereichen und About-Dialog.
6. README mit Build- und Run-Anleitung.
7. Smoke-Test, dass die App startet.

Implementiere Phase 1:

1. `TransferFilesPanel` mit Drag & Drop und JFileChooser.
2. Datei-Liste mit Entfernen-Aktion.
3. `ProfilePanel` mit Config und MetaConfig-Dateiauswahl.
4. Feld für explizite Modellnamen.
5. einfacher Repository-Dialog oder Textfeld für Modellrepositories.
6. `RunPanel` mit Button „Validieren“.
7. `IlivalidatorFacade`, `ValidationRunRequest`, `ValidationOptions`, `ValidationRunResult`.
8. `SettingsMapper` für `--models`, `--modeldir`, `--config`, `--metaConfig`.
9. Validierung via `SwingWorker`.
10. `ResultPanel` mit Statusbanner und Roh-Log.
11. Kein Erfolg/Fehler-Popup.

Implementiere Phase 2:

1. `LogCaptureListener` für Roh-Log und einfache strukturierte Meldungen.
2. Ergebnis-Tabs: Übersicht, Meldungen, Roh-Log.
3. Logoptionen `--log`, `--logtime`, `--xtflog`, `--csvlog`, `--verbose`, `--trace`.
4. Export Roh-Log und Meldungstabelle.
5. Tests für Settings-Mapping aller Logging-Optionen.

Implementiere Phase 3:

1. Vollständiger Repository-Dialog für `--modeldir`.
2. Proxy-Einstellungen `--proxy`, `--proxyPort` im Settings-Dialog.
3. Referenzdaten-Liste für `--refdata`.
4. RefMapping-Liste für `--refmapping`.
5. Scope-Feld für `--scope`.
6. Toggle `--allObjectsAccessible` mit Hilfetext.
7. Persistenz der globalen Repositories und Proxy-Werte.

Implementiere Phase 4:

1. Expertenoptionen vollständig:
   - `--forceTypeValidation`
   - `--disableAreaValidation`
   - `--disableConstraintValidation`
   - `--multiplicityOff`
   - `--singlePass`
   - `--skipPolygonBuilding`
   - `--allowItfAreaHoles`
   - `--simpleBoundary`
2. Basket-Optionen:
   - `--mandatoryBaskets`
   - `--optionalBaskets`
   - `--bannedBaskets`
3. Runtime-Parameter-Editor für `--runtimeParams`.
4. Plugin-Ordner für `--plugins`.
5. Profile speichern/laden.
6. Tests für vollständiges Settings-Mapping.

Implementiere Phase 5:

1. Werkzeuge-Bereich ergänzen.
2. Repository prüfen mit `--check-repo-data`.
3. ilidata.xml erzeugen mit `--createIliData`, `--ilidata`, `--repos`, optional `--srcfiles`.
4. ilidata.xml aktualisieren mit `--updateIliData`, `--ilidata`, `--repos`, `--datasetId`, Eingabedatei.
5. Deprecated-Hinweis für create/updateIliData anzeigen.
6. Tool-Läufe ebenfalls im Hintergrund und mit Loganzeige.

Implementiere Phase 6:

1. INI-Konfigurationseditor.
2. MetaConfig-Editor.
3. Deutsch/Englisch-Lokalisierung.
4. jpackage-Builds.
5. App-Icon.
6. README mit Screenshots und vollständiger Optionstabelle.

Qualitätsregeln:

- Keine grossen God-Classes.
- UI-Panels klein halten.
- `SettingsMapper` vollständig testen.
- EDT-Regeln einhalten.
- Bei jeder Option dokumentieren, welchem CLI-Argument bzw. welchem `Validator.SETTING_*` sie entspricht.
- Unknown/unsupported Config-Keys nicht löschen.
- Keine globalen Logger-Listener nach Validierung hängen lassen.
- Keine System.exit-Aufrufe aus der GUI.
- Bei prozessbasierten Tool-Läufen Exit-Code und Output sauber anzeigen.

---

## 12. Empfohlene erste Issues im Repo

1. `Phase 0: Projekt-Skelett mit Java 25, Swing und FlatLaf`
2. `Phase 1: Transferdateien wählen und einfache Validierung starten`
3. `Phase 1: LogCaptureListener und Roh-Log im Ergebnisbereich`
4. `Phase 2: Strukturierte Meldungstabelle`
5. `Phase 2: Text-/XTF-/CSV-Logoptionen`
6. `Phase 3: Repository-Dialog für Modellverzeichnisse`
7. `Phase 3: Referenzdaten, RefMapping und Scope`
8. `Phase 4: Expertenoptionen für Validierung vollständig abbilden`
9. `Phase 4: Runtime-Parameter und Basket-Umfang`
10. `Phase 5: Repository-Werkzeuge und ilidata.xml-Werkzeuge`
11. `Phase 6: INI- und MetaConfig-Editor`
12. `Packaging mit jpackage`

## 13. Offene technische Entscheidungen

- Soll das Projekt ein eigenständiges Repo sein oder direkt in `claeis/ilivalidator` integriert werden?
- Soll für Tool-Modi ein separater Java-Prozess verwendet werden?
- Soll MigLayout als zusätzliche Dependency erlaubt sein?
- Soll die App langfristig Profile als JSON, Properties oder INI speichern?
- Soll es ein offizielles ilivalidator-Icon geben oder nur ein neutrales INTERLIS-nahes Symbol?

Empfehlung:

- Eigenständiges Repo `ilivalidator-desktop`.
- Validierung direkt per API.
- Repository-/ilidata-Werkzeuge zunächst prozessbasiert kapseln.
- Profile als JSON speichern.
- FlatLaf Light als Default, Dark optional.
