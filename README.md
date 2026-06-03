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
│   ├── AboutDialog.java  # Über-Dialog
│   └── ... (Phase 1 ff.)
├── core/
│   └── ... (Phase 1 ff.)
├── config/
│   └── ... (Phase 4 ff.)
└── util/
    └── UiText.java       # i18n-Hilfsklasse
```

## Phasen

| Phase | Status | Beschreibung |
|-------|--------|--------------|
| 0 | ✅ | Projekt-Skelett, startbare App mit FlatLaf |
| 1 | 🚧 | MVP Validierung: Dateien, Config, Roh-Log |
| 2 | ⏳ | Ergebnis-Komfort: Tabs, Meldungen, Export |
| 3 | ⏳ | Repositories, Referenzdaten, Proxy |
| 4 | ⏳ | Expertenoptionen, Profile |
| 5 | ⏳ | Repository-/ilidata-Werkzeuge |
| 6 | ⏳ | INI-Editor, i18n DE/EN, Packaging |

## Lizenz

Siehe [LICENSE](LICENSE).
