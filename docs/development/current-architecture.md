# Aktuelle Architektur – ilivalidator-desktop

> **Phase 0 – Bestandsaufnahme gemäss Spezifikation «Dynamische Groovy-Prüfregeln»**  
> Stand: 7. Juni 2026 | Build: `0.1.0-SNAPSHOT`

---

## 1. Executive Summary

`ilivalidator-desktop` ist eine Swing-Desktop-Anwendung zur Validierung von INTERLIS-Transferdateien (XTF/ITF). Sie dient als GUI-Wrapper für die [ilivalidator](https://github.com/claeis/ilivalidator)-Bibliothek und macht sämtliche CLI-Optionen über eine grafische Oberfläche zugänglich.

Technologisch handelt es sich um eine **Single-Module-Gradle-Anwendung** mit Java 17, Swing und FlatLaf Look & Feel.

---

## 2. Plattform und Toolchain

| Eigenschaft | Wert |
|---|---|
| **Java-Version (toolchain)** | **Java 17** (Temurin) |
| **Gradle-Daemon JVM** | Java 21 |
| **Gradle Wrapper** | 8.14-bin |
| **Build-System** | Gradle (Groovy DSL) |
| **Build-Plugins** | `application`, `java`, `maven-publish` |
| **Group** | `ch.so.agi` |
| **Version** | `0.1.0-SNAPSHOT` |
| **Lizenz** | MIT |
| **CI/CD** | Forgejo Actions, JDK 17 |
| **Distribution** | `distZip` → ZIP-Bundle mit Start-Skripten |
| **jpackage** | nicht implementiert |

---

## 3. Abhängigkeiten

### Runtime (`build.gradle`)

| Gruppe:Artifact | Version | Rolle |
|---|---|---|
| `ch.interlis:ilivalidator` | **1.15.0** | Kern-Validator |
| `ch.interlis:iox-api` | **1.0.4** | IOX API |
| `ch.interlis:iox-ili` | **1.24.4** | IOX ILI-Implementierung |
| `ch.interlis:ili2c-tool` | **5.6.8** | ili2c-Compiler (Tool) |
| `ch.interlis:ili2c-core` | **5.6.8** | ili2c-Compiler (Core) |
| `ch.ehi:ehibasics` | **1.4.1** | Settings, Logging (`EhiLogger`) |
| `com.formdev:flatlaf` | **3.5.4** | Look & Feel |
| `com.miglayout:miglayout-swing` | **11.4.2** | Layout-Manager |
| `com.google.code.gson:gson` | **2.11.0** | JSON (Profile-Persistenz) |

### Test

| Gruppe:Artifact | Version |
|---|---|
| `org.junit.jupiter:junit-jupiter` | 5.11.0 |
| `org.junit.platform:junit-platform-launcher` | (BOM) |

### Kein Groovy

Die Anwendung hat **keine Groovy-Runtime-Abhängigkeit**. Groovy wird ausschliesslich für die Gradle-Build-Skripte verwendet.

### Repositories

```
mavenCentral()
https://jars.interlis.ch
```

---

## 4. Modul- und Paketstruktur

```
ch.interlis.ilivalidatordesktop/          ← Root-Package
├── App.java                              ← Entry Point, FlatLaf-Init
├── core/                                 ← Validierungslogik
│   ├── IlivalidatorFacade.java           ← SwingWorker-basierte Validierungsausführung
│   ├── ValidationRunRequest.java         ← Request-Record (dataFiles + options)
│   ├── ValidationRunResult.java          ← Result-Record (ok, messages, rawLog, metadata)
│   ├── ValidationOptions.java            ← Alle CLI-Optionen als POJO
│   ├── ValidationMessage.java            ← Strukturierte Meldung (Record)
│   ├── Severity.java                     ← Enum: INFO, WARNING, ERROR, TRACE
│   ├── SettingsMapper.java               ← ValidationOptions → ch.ehi.basics.settings.Settings
│   └── LogCaptureListener.java           ← EhiLogger-Listener
├── config/                               ← Persistenz
│   ├── AppPreferences.java               ← java.util.prefs (globale Einstellungen)
│   ├── ValidationProfile.java            ← Profil-POJO (JSON)
│   └── ProfileRepository.java            ← JSON-Dateispeicher
├── ui/                                   ← Swing-GUI
│   ├── MainFrame.java                    ← Hauptfenster (JFrame), Orchestrator
│   ├── TransferFilesPanel.java           ← Drag & Drop + Dateiauswahl
│   ├── ProfilePanel.java                 ← Konfigurations-/Profil-Felder
│   ├── ValidationPanel.java              ← "Validieren"-Button + Optionen
│   ├── ResultPanel.java                  ← Banner + Tabs (Übersicht, Meldungen, Roh-Log)
│   ├── MessagesTablePanel.java           ← JTable der Meldungen
│   ├── OverviewPanel.java                ← Zusammenfassung
│   ├── RawLogPanel.java                  ← Monospaced-Textarea
│   ├── ValidationOptionsDialog.java      ← Modal-Dialog (6 Tabs)
│   ├── AdvancedOptionsPanel.java         ← Einklappbare Expertenoptionen
│   ├── RepositoryDialog.java             ← Modell-Repositories
│   ├── SettingsDialog.java               ← Globale Einstellungen
│   └── AboutDialog.java                  ← Version-Info
└── util/
    └── UiText.java                       ← i18n-Wrapper (ResourceBundle)
```

---

## 5. Datenfluss des Validierungslaufs

```
User                    MainFrame           IlivalidatorFacade   Validator (ilivalidator)
 │                         │                       │                    │
 │  "Validieren" klicken   │                       │                    │
 ├────────────────────────►│                       │                    │
 │                         │ startValidation()     │                    │
 │                         │   → TransferPanel     │                    │
 │                         │     .getFiles()       │                    │
 │                         │   → currentAdvanced   │                    │
 │                         │     Options kopieren  │                    │
 │                         │   → Profil/Globals    │                    │
 │                         │     overlay           │                    │
 │                         │                       │                    │
 │                         │ runValidation()       │                    │
 │                         ├──────────────────────►│                    │
 │                         │                       │ SwingWorker start  │
 │                         │     onStarted()       │                    │
 │                         │◄──────────────────────┤                    │
 │                         │                       │                    │
 │                         │                       │ SettingsMapper     │
 │                         │                       │ .toSettings(opt)   │
 │                         │                       │                    │
 │                         │                       │  Validator         │
 │                         │                       │  .runValidation()  │
 │                         │                       ├───────────────────►│
 │                         │                       │◄───────────────────┤
 │                         │                       │  boolean ok        │
 │                         │                       │                    │
 │                         │   onCompleted(result) │                    │
 │                         │◄──────────────────────┤                    │
 │                         │                       │                    │
 │  ResultPanel updated    │                       │                    │
```

### Zentrale API-Aufrufe

```java
// IlivalidatorFacade.java:55
boolean ok = Validator.runValidation(filesArray, settings);
```

```java
// SettingsMapper.toSettings() übersetzt ValidationOptions → Settings
Settings s = SettingsMapper.toSettings(options);
s.setValue("org.interlis2.validator.models", "ModelA;ModelB");
s.setValue("org.interlis2.validator.ilidirs", "%ITF_DIR;http://models.interlis.ch/");
s.setValue("org.interlis2.validator.pluginDir", "/path/to/plugins");
```

### Threading

- Validierung im `SwingWorker`-Thread-Pool (nicht EDT)
- Nur ein gleichzeitiger Lauf (`IllegalStateException` bei zweitem)
- UI-Updates via `SwingUtilities.invokeLater()` und `SwingWorker.done()`
- **Kein Abbruchmechanismus** (`SwingWorker.cancel()` nie aufgerufen)

---

## 6. Konfigurations- und Persistenzmodell

### 1. `AppPreferences` (global, `java.util.prefs`)

| Key | Default |
|---|---|
| `window.x/y/width/height` | berechnet |
| `lookAndFeel` | 0 (FlatLaf Light) |
| `rememberWindow` | true |
| `loadLastProfile` | false |
| `lastProfile` | "" |
| `repositories` | `%ITF_DIR;http://models.interlis.ch/;%JAR_DIR/ilimodels` |
| `proxy.host` / `proxy.port` | "" |
| `plugin.folder` | "" |
| `last.directory` | "" |

### 2. `ValidationProfile` (pro Konfiguration, JSON)

`~/.ilivalidator-desktop/profiles/<name>.json` via Gson. Enthält alle `ValidationOptions`-Felder plus Metadaten.

### 3. `ValidationOptions` (transient, pro Lauf)

POJO mit CLI-äquivalenten Feldern. Wird vor jedem Lauf frisch aus UI-State + Dialog-State + globalen Prefs zusammengebaut.

---

## 7. Erweiterungspunkte für Groovy-Integration

| Punkt | Datei | Beschreibung |
|---|---|---|
| E1 | `ValidationOptions` | Neues Feld `additionalRuleSets: List<RuleSetReference>` |
| E2 | `SettingsMapper.toSettings()` | `additionalModels` + Custom Function `GroovyCheckIoxPlugin` in `Settings` injizieren |
| E3 | `IlivalidatorFacade.runValidation()` | Pre-Processing: Regeln kompilieren, Zusatzmodell generieren; Post-Processing: Ressourcen schliessen |
| E4 | `MainFrame.startValidation()` | Provider konsultieren, bei Fehlern abbrechen |
| E5 | GUI | Kompaktfeld "Zusätzliche Prüfregeln" + Dialog |
| E6 | `ResultPanel` | Zusätzliche Diagnose-Tabs für Regel-Meldungen |
| E7 | `AppPreferences` / `ValidationProfile` | Persistenz für Regeldatei-Auswahl |

---

## 8. Empfohlene neue Paketstruktur

```
ch.interlis.ilivalidatordesktop.validation.groovy.api
├── IliObject.java                        ← Objekt-Wrapper
├── ValidationContext.java                ← Kontext-API
└── RulePredicate.java                    ← @FunctionalInterface

ch.interlis.ilivalidatordesktop.validation.groovy.dsl
├── ValidationRuleScript.java             ← Script-Base-Class
├── RulesDsl.java                         ← rules { … } DSL
└── MandatoryRuleDsl.java                 ← mandatory(…) DSL

ch.interlis.ilivalidatordesktop.validation.groovy.engine
├── GroovyRuleCompiler.java               ← Compiler
├── RuleSet.java                          ← Kompiliertes Regelset
├── RuleDefinition.java                   ← Einzelne Regel
├── RuleId.java                           ← Regel-ID
└── RuleSource.java                       ← Herkunft (Datei, Zeile)

ch.interlis.ilivalidatordesktop.validation.groovy.ilivalidator
├── GroovyCheckIoxPlugin.java             ← InterlisFunction-Implementierung
└── RuleRegistry.java                     ← Laufzeit-Register

ch.interlis.ilivalidatordesktop.validation.groovy.model
├── RuleSeverity.java                     ← ERROR, WARNING
└── TargetClass.java                      ← INTERLIS-Klassenname

ch.interlis.ilivalidatordesktop.ui.rules
├── RuleSetManagementDialog.java          ← Dialog "Zusätzliche Prüfregeln"
└── RuleSetReference.java                 ← Record für Dateireferenz
```

---

## 9. Migrationsplan

1. **Jetzt (Phase 0–1):** `build.gradle` um Groovy-Abhängigkeit ergänzen, neue Pakete anlegen, `RuleId`/`RuleSet`/Compiler implementieren
2. **Phase 2:** `IliObject`-Wrapper und Test-Harness
3. **Phase 3:** INTERLIS-Modellgenerator
4. **Phase 4:** End-to-End mit ilivalidator
5. **Phase 5:** Minimale GUI-Integration
6. **Phase 6:** Vollständiger Regel-Dialog und Persistenz

---

## 10. Risiken und Abweichungen

| Risiko | Details |
|---|---|
| `additionalModels`-Setting | ilivalidator 1.15.0 API muss geprüft werden, ob und wie zusätzliche Modelle injiziert werden |
| Custom Functions | API in ilivalidator 1.15.0 für `InterlisFunction`-Registrierung muss geprüft werden |
| Single-Module | Zunächst Paket-Trennung, später ggf. Gradle-Subprojekte |
| Keine Cancellation | Endlosschleifen in Groovy können Prozess blockieren – Worker-Prozess erst in Phase 10 |
| i18n | Aktuell nur Deutsch – englische Texte bei Bedarf ergänzen |

---

_Dokument erstellt am 7. Juni 2026._
