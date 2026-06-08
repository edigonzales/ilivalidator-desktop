# Groovy-Prüfregelwerkstatt

Die Regelwerkstatt ist ein integrierter Editor/Playground zum Entwickeln und Testen von Groovy-Prüfregeln direkt innerhalb von `ilivalidator-desktop`.

## Zugriff

Öffnen Sie die Werkstatt über das Menü:

> **Extras → Groovy-Prüfregelwerkstatt…**

Sie können mehrere Werkstatt-Fenster gleichzeitig öffnen.

## Editor

Der Editor bietet:

- **Syntaxhervorhebung** für Groovy (Schlüsselwörter, Strings, Kommentare)
- **Zeilennummern** am linken Rand
- **Ungesicherte Änderungen** werden im Fenstertitel angezeigt (*Geändert*)

## Workflow

Ein typischer Workflow in der Werkstatt:

1. **Regel schreiben** — Verwenden Sie die [DSL-Referenz](dsl-reference.md).
2. **Kompilieren** — Klicken Sie auf *Kompilieren* oder verwenden Sie die Toolbar.
3. **Generiertes Modell ansehen** — Klicken Sie auf *Generiertes Modell*, um das von der Engine erzeugte INTERLIS-Modell zu inspizieren.
4. **Gegen Transferdatei testen** — Wählen Sie eine `.xtf`-Datei aus, um die Regeln gegen reale Daten laufen zu lassen.
5. **Speichern** — Speichern Sie die Regeldatei als `.groovy`-Datei.

## Aktionen

| Aktion | Beschreibung |
|---|---|
| **Neu** | Neues leeres Regel-Dokument |
| **Öffnen…** | Bestehende `.groovy`-Regeldatei öffnen |
| **Speichern** | Regeldatei speichern |
| **Speichern unter…** | Regeldatei unter neuem Namen speichern |
| **Kompilieren** | Groovy-Regeldatei kompilieren und auf DSL-Fehler prüfen |
| **Gegen Transferdatei testen…** | Regeln gegen eine ausgewählte `.xtf`-Datei ausführen |
| **Generiertes Modell** | Das von der Engine generierte INTERLIS-Modell anzeigen |

## Tabs im unteren Bereich

- **Ausgabe** — Zeigt Statusmeldungen, Kompilierergebnisse und Testergebnisse
- **Diagnose** — Zeigt Kompilierfehler mit Datei- und Zeilenangaben
- **Generiertes Modell** — Zeigt das automatisch generierte INTERLIS-Modell

## Grenzen der Werkstatt

Die Werkstatt ist ein Entwicklungs- und Test-Werkzeug. Sie **ersetzt nicht** eine vollständige IDE:

- Kein Debugger
- Keine Code-Vervollständigung (Code Completion)
- Kein Refactoring
- Keine automatischen Imports

Für umfangreichere Regelprojekte nutzen Sie eine IDE (IntelliJ IDEA, Eclipse/STS, VS Code) mit dem **Regelprojekt-Assistenten** (`Beispielprojekt erstellen…` im Regelverwaltungsdialog).

## Produktivlauf

Die Werkstatt dient ausschließlich der Entwicklung. Für den Produktivlauf müssen Sie die Regeldatei speichern und über den normalen Weg einbinden:

> **Zusätzliche Prüfregeln → Verwalten → Hinzufügen…**

Der Produktivlauf verwendet immer den normalen `RuleCompiler` der Anwendung, nicht die Werkstatt.

## Sicherheit

Groovy-Prüfregeln sind **ausführbarer Programmcode**. Die Werkstatt führt Ihren Code in derselben JVM wie die Anwendung aus. Beachten Sie:

- Führen Sie nur selbst geschriebenen oder vertrauenswürdigen Code aus
- Die Werkstatt kompiliert und führt den Code bei jedem *Test* vollständig aus
- Bei *Kompilieren* wird nur der DSL-Teil (`rules { … }`) aufgebaut, die `check`-Closures werden nicht ausgeführt

## Tastaturkürzel

| Tastenkombination | Aktion |
|---|---|
| `Cmd+N` / `Ctrl+N` | Neues Dokument |
| `Cmd+O` / `Ctrl+O` | Datei öffnen |
| `Cmd+S` / `Ctrl+S` | Speichern |
| `Esc` | Werkstatt schließen |
