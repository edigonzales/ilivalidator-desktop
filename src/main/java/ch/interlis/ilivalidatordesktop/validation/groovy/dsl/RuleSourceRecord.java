package ch.interlis.ilivalidatordesktop.validation.groovy.dsl;

import ch.interlis.ilivalidatordesktop.validation.groovy.model.RuleSource;

import java.nio.file.Path;

final class RuleSourceRecord {

    private RuleSourceRecord() {}

    static RuleSource fromFile(Path file) {
        return new RuleSource(file, 0, 0);
    }
}
