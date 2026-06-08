package ch.interlis.ilivalidatordesktop.ui.workshop;

import ch.interlis.iox.IoxEvent;
import ch.interlis.iox.IoxException;
import ch.interlis.iox.IoxReader;
import ch.interlis.iox.ObjectEvent;
import ch.interlis.iom.IomObject;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GeneratedModelResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTester;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTestResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.ValidationModelGenerator;
import ch.interlis.iox_j.logging.LogEventFactory;
import ch.interlis.iox_j.utility.ReaderFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RuleWorkshopController {

    public RuleWorkshopController() {
    }

    public RuleCompilationResult compile(String source, String fileName) {
        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        try {
            return compiler.compile(null, source, fileName);
        } finally {
            compiler.close();
        }
    }

    public GeneratedModelResult generateModel(RuleSet ruleSet) {
        ValidationModelGenerator generator = new ValidationModelGenerator();
        return generator.generate(ruleSet);
    }

    public List<RuleTestResult> testAgainstData(RuleSet ruleSet, Path transferFile) throws IOException {
        Map<String, List<IomObject>> objectsByClass = readTransferObjects(transferFile);

        RuleTester tester = new RuleTester(ruleSet);
        List<RuleTestResult> allResults = new ArrayList<>();

        for (Map.Entry<String, List<IomObject>> entry : objectsByClass.entrySet()) {
            String className = entry.getKey();
            List<IomObject> objects = entry.getValue();
            for (IomObject obj : objects) {
                allResults.addAll(tester.test(obj, className));
            }
        }

        return allResults;
    }

    @SuppressWarnings("deprecation")
    private Map<String, List<IomObject>> readTransferObjects(Path transferFile) throws IOException {
        Map<String, List<IomObject>> objectsByClass = new LinkedHashMap<>();
        File file = transferFile.toFile();

        if (!file.exists() || !file.isFile()) {
            throw new IOException("Transfer file not found: " + transferFile);
        }

        ReaderFactory factory = new ReaderFactory();
        IoxReader reader = null;
        try {
            reader = factory.createReader(file, new LogEventFactory());
            IoxEvent event;
            while ((event = reader.read()) != null) {
                if (event instanceof ObjectEvent objEvent) {
                    IomObject iomObj = objEvent.getIomObject();
                    if (iomObj != null) {
                        String className = iomObj.getobjecttag();
                        objectsByClass
                            .computeIfAbsent(className, k -> new ArrayList<>())
                            .add(iomObj);
                    }
                }
            }
        } catch (IoxException e) {
            throw new IOException("Failed to read transfer file: " + e.getMessage(), e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IoxException ignored) {
                }
            }
        }

        if (objectsByClass.isEmpty()) {
            throw new IOException("No objects found in transfer file");
        }

        return objectsByClass;
    }
}
