# ilivalidator-desktop

Moderne Desktop-GUI für [ilivalidator](https://www.interlis.ch/downloads/ilivalidator) –
entwickelt mit **Java 25**, **Swing** und **FlatLaf**.

> Spezifikation: [`ilivalidator_desktop_gui_spec.md`](ilivalidator_desktop_gui_spec.md)

---

## Voraussetzungen

- **Java 25** (Temurin empfohlen)
- **Gradle** 8.11+ (Wrapper ist im Repo enthalten)

## Bauen & Starten

```bash
# Projekt kompilieren
./gradlew build

# Anwendung starten
./gradlew run
```

## Projektstruktur

```
src/main/java/ch/interlis/ilivalidatordesktop/
├── App.java              # Entry point, FlatLaf-Initialisierung
├── ui/
│   ├── MainFrame.java    # Hauptfenster
│   ├── TransferFilesPanel.java
│   ├── ProfilePanel.java
│   ├── AdvancedOptionsPanel.java
│   ├── RunPanel.java
│   ├── ResultPanel.java
│   ├── MessagesTablePanel.java
│   ├── OverviewPanel.java
│   ├── RawLogPanel.java
│   ├── RepositoryDialog.java
│   ├── SettingsDialog.java
│   └── AboutDialog.java
├── core/
│   ├── IlivalidatorFacade.java
│   ├── ValidationRunRequest.java
│   ├── ValidationRunResult.java
│   ├── ValidationOptions.java
│   ├── ValidationMessage.java
│   ├── Severity.java
│   ├── SettingsMapper.java
│   └── LogCaptureListener.java
├── config/
│   ├── AppPreferences.java
│   ├── ValidationProfile.java
│   └── ProfileRepository.java
└── util/
    └── UiText.java
```

## Phasen

| Phase | Status | Beschreibung |
|-------|--------|--------------|
| 0 | ✅ | Projekt-Skelett, Java 25, FlatLaf, startbare App |
| 1 | ✅ | MVP Validierung: Dateien, Config, SwingWorker, Roh-Log |
| 2 | ✅ | Ergebnis-Tabs, Meldungstabelle, Logging-Optionen, Export |
| 3 | ✅ | Repository-Dialog, Settings-Dialog, Referenzdaten, Persistenz |
| 4 | ✅ | **Alle** Expertenoptionen, Runtime-Parameter, Basket-Umfang, Profile JSON |
| 5 | ✅ | Werkzeuge: Repository prüfen, ilidata.xml erzeugen/aktualisieren (prozessbasiert) |
| 6 | ⏳ | INI-Editor, i18n DE/EN, jpackage |

## Tests

```bash
# Alle Tests (Unit + Integration)
./gradlew test
```

Testdaten liegen unter `src/test/data/`.

## Lizenz

Siehe [LICENSE](LICENSE).
