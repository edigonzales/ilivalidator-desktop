# IDE-Unterstützung: Visual Studio Code

## Voraussetzungen

- VS Code mit folgenden Extensions:
  - **Groovy** (von Nieraj Singh) – Syntax-Highlighting und grundlegende Completion
  - **Gradle for Java** (von Microsoft) – Gradle-Projektunterstützung
  - **Extension Pack for Java** (von Microsoft) – Java-Sprachunterstützung

## Projekt einrichten

1. In ilivalidator-desktop: `Zusätzliche Prüfregeln → Beispielprojekt erstellen …`
2. In VS Code: `File → Open Folder` → Projektverzeichnis auswählen
3. VS Code erkennt das Gradle-Projekt und bietet an, es zu importieren
4. `Java: Import Gradle Projects` bestätigen

## Code Completion

VS Code hat **eingeschränkten Groovy-Support**. Code Completion funktioniert nur für:

- Java-Klassen und deren statische Methoden
- Explizit typisierte Variablen

### Empfohlene Schreibweise

Da VS Code keine zuverlässige Groovy-Completion für Closures bietet, wird eine explizite, defensive Schreibweise empfohlen:

```groovy
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext

rules {
    mandatory('title-present') {
        on 'ExampleModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { IliObject self, ValidationContext ctx ->
            // Explizite Typen helfen VS Code bei der Analyse
            String title = self.text('title')
            return title != null
        }
    }
}
```

### Mit generierter API

```groovy
import generated.ExampleModel.Topic.DatasetObject

check { DatasetObject self ->
    // Completion funktioniert für Properties der generierten Klasse
    String title = self.title
    return title != null
}
```

Die generierte API bietet die beste Completion in VS Code, da die generierten Groovy-Klassen statische Properties haben.

## Tipps für VS Code

- Explizite Typen immer angeben: `IliObject self` statt nur `self`
- `return`-Statements helfen VS Code bei der Code-Analyse
- Für umfangreichere Regelprojekte wird IntelliJ IDEA Community Edition empfohlen
- Die generierte typisierte API (`ModelApiGenerator`) kompensiert viele VS-Code-Limitationen

## Bekannte Einschränkungen

- **Kein Groovy Language Server**: VS Code hat keinen vollständigen Groovy Language Server
- Completion innerhalb von Closures ist unzuverlässig
- `@DelegatesTo`-Annotationen werden von VS Code nicht ausgewertet
- Dynamische Methoden (`methodMissing`, `propertyMissing`) bieten keinerlei Completion
- Refactoring (Umbenennen, etc.) funktioniert nicht für Groovy
- Fehler im Groovy-Code werden oft erst zur Build-Zeit erkannt

## Empfehlung

Für ernsthafte Regelentwicklung mit mehr als 2-3 Regeln wird **IntelliJ IDEA Community Edition** empfohlen. VS Code eignet sich gut für schnelle Änderungen an bestehenden Regeln.
