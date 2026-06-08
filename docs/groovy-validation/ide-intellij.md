# IDE-Unterstützung: IntelliJ IDEA

## Voraussetzungen

- IntelliJ IDEA 2023.2 oder neuer (Community Edition ausreichend)
- Java 17+ (Temurin empfohlen)
- Groovy wird automatisch via Gradle-Abhängigkeit bereitgestellt

## Projekt einrichten

### Variante 1: Projekt aus ilivalidator-desktop erstellen

1. In ilivalidator-desktop: `Zusätzliche Prüfregeln → Beispielprojekt erstellen …`
2. Verzeichnis und Projektnamen wählen
3. In IntelliJ: `File → Open` → Projektverzeichnis auswählen
4. IntelliJ erkennt das Gradle-Projekt automatisch und importiert Abhängigkeiten

### Variante 2: Manuell einrichten

1. Neues Gradle-Projekt erstellen
2. `build.gradle`:

```groovy
plugins {
    id 'groovy'
}

repositories {
    mavenLocal()  // nachdem ilivalidator-desktop lokal publiziert wurde
    mavenCentral()
    maven { url 'https://jars.interlis.ch' }
}

dependencies {
    implementation 'org.apache.groovy:groovy:4.0.22'
    implementation 'ch.so.agi:ilivalidator-desktop:0.1.0-SNAPSHOT'
}
```

3. `./gradlew publishToMavenLocal` im ilivalidator-desktop-Hauptprojekt ausführen
4. IntelliJ: Gradle Refresh

## Code Completion

### Ungetypte Schreibweise (immer verfügbar)

```groovy
check { self, ctx ->
    self.text('title') != null
}
```

IntelliJ bietet hier keine Completion für Attributnamen, da die DSL dynamisch ist.

### Typisierte Schreibweise (mit generierter API)

1. Generierte API erzeugen: `Zusätzliche Prüfregeln → Typisierte API generieren …`
2. INTERLIS-Modelldatei auswählen
3. Output-Verzeichnis wählen (z.B. `src/main/groovy/generated/`)
4. IntelliJ erkennt die neuen Klassen nach Gradle Refresh

```groovy
import generated.ExampleModel.Topic.DatasetObject

rules {
    mandatory('title-present') {
        on 'ExampleModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { DatasetObject self ->
            self.title != null  // ← Code Completion verfügbar
        }
    }
}
```

## Tipps

- Gradle-Projekt nach Änderungen an `build.gradle` mit dem Elefanten-Icon refreshen
- `@DelegatesTo`-Annotationen in der DSL liefern Completion innerhalb von `rules {}`, `mandatory() {}` etc.
- Für statische Typprüfung: `@CompileStatic` kann auf `ValidationRuleScript`-Subklassen angewendet werden (experimentell)

## Bekannte Einschränkungen

- Completion für Attributnamen (`'title'`, `'identifier'`) ist nur mit generierter API verfügbar
- Dynamische Groovy-Features (z.B. `propertyMissing`) bieten keine IDE-Unterstützung
- `@CompileStatic` kann bei komplexen DSL-Konstrukten zu Kompilierfehlern führen
