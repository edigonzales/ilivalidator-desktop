# Fehlermeldungen und Message-Platzhalter

Jede Regel verlangt eine `message`, die bei Verletzung ausgegeben wird.
Die Meldung kann statischen Text oder Platzhalter enthalten.

---

## Einfache Meldung

```groovy
mandatory('title-present') {
    on 'Example.Topic.Dataset'
    message 'Der Titel fehlt.'
    check { self -> self.text('title') != null }
}
```

Ausgabe in ilivalidator:
```
Error: Der Titel fehlt. (OID: oid-12345)
```

---

## Platzhalter

Platzhalter in geschweiften Klammern werden mit Attributwerten des aktuellen
Objekts interpoliert:

```groovy
mandatory('identifier-unique') {
    on 'Catalog.Topic.Dataset'
    message 'Der Identifier {identifier} ist nicht eindeutig.'
    check { self, ctx ->
        def id = self.text('identifier')
        id == null || ctx.unique(['Catalog.Topic.Dataset'], 'identifier', id)
    }
}
```

Ausgabe:
```
Error: Der Identifier ch.bazl.sia-385 ist nicht eindeutig. (OID: oid-12345)
```

---

## Mehrere Platzhalter

```groovy
mandatory('date-range') {
    on 'Example.Topic.Event'
    message 'Das Startdatum {startDate} liegt nach dem Enddatum {endDate}.'
    check { self ->
        def start = self.date('startDate')
        def end = self.date('endDate')
        start == null || end == null || !start.isAfter(end)
    }
}
```

---

## Verfugbare Platzhalter

Alle Attribute des aktuellen Objekts konnen als Platzhalter verwendet werden:

- `{attributName}` – Der Wert des Attributs (String-Darstellung)
- `{identifier}`, `{title}`, `{status}`, etc.

**Achtung:** Wenn ein Attribut nicht definiert ist, wird der Platzhalter durch
den leeren String ersetzt.

---

## Message-Metaattribute im generierten Modell

Die Meldung wird als INTERLIS-Metaattribut `ilivalid.msg` in den generierten
Constraint geschrieben:

```ili
!!@ ilivalid.msg = "Der Identifier {identifier} ist nicht eindeutig."
```

ilivalidator lost die Platzhalter zur Laufzeit auf.

---

## Best Practices

1. **Meldungen auf Deutsch** – Die GUI ist zunachst deutschsprachig
2. **Prazise Meldungen** – Die Meldung soll das Problem klar benennen
3. **Platzhalter nutzen** – Wo sinnvoll, Attributwerte in die Meldung einbetten
4. **Keine technischen Details** – Stacktraces und interne Namen vermeiden
5. **Konsistente Sprache** – Einheitliche Begriffe uber alle Regeln hinweg
