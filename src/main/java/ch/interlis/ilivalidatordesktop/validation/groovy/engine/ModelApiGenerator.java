package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject;
import ch.interlis.ili2c.metamodel.AbstractClassDef;
import ch.interlis.ili2c.metamodel.AttributeDef;
import ch.interlis.ili2c.metamodel.Cardinality;
import ch.interlis.ili2c.metamodel.CompositionType;
import ch.interlis.ili2c.metamodel.Container;
import ch.interlis.ili2c.metamodel.Element;
import ch.interlis.ili2c.metamodel.EnumerationType;
import ch.interlis.ili2c.metamodel.Model;
import ch.interlis.ili2c.metamodel.NumericType;
import ch.interlis.ili2c.metamodel.ReferenceType;
import ch.interlis.ili2c.metamodel.RoleDef;
import ch.interlis.ili2c.metamodel.Table;
import ch.interlis.ili2c.metamodel.TextType;
import ch.interlis.ili2c.metamodel.Topic;
import ch.interlis.ili2c.metamodel.TransferDescription;
import ch.interlis.ili2c.metamodel.Type;
import ch.interlis.ili2c.metamodel.Viewable;
import ch.interlis.ili2c.metamodel.ViewableTransferElement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModelApiGenerator {

    private static final String GENERATED_PKG = "generated";

    private ModelApiGenerator() {
    }

    public record GeneratorResult(
        List<Path> generatedFiles,
        List<String> warnings
    ) {}

    public static GeneratorResult generate(TransferDescription td, Path outputDir)
        throws IOException {

        if (td == null) {
            throw new IllegalArgumentException("TransferDescription must not be null");
        }
        if (outputDir == null) {
            throw new IllegalArgumentException("outputDir must not be null");
        }

        List<Path> generatedFiles = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        Map<String, ModelClassInfo> allClasses = new LinkedHashMap<>();

        for (Iterator<Model> modelIter = td.iterator(); modelIter.hasNext();) {
            Model model = modelIter.next();
            if (model.isContracted()) {
                continue;
            }

            String modelName = model.getName();
            if (modelName == null || modelName.isBlank()) {
                continue;
            }

            List<ClassInfo> modelClassInfos = new ArrayList<>();

            for (Iterator<Element> it = model.iterator(); it.hasNext();) {
                Element elem = it.next();
                if (elem instanceof Topic topic) {
                    String topicName = topic.getName();
                    for (Viewable<?> viewable : topic.getViewables()) {
                        if (viewable instanceof Table table) {
                            if (table.isAbstract()) {
                                continue;
                            }
                            ClassInfo info = extractClassInfo(
                                table, modelName, topicName, td, warnings);
                            modelClassInfos.add(info);
                            String scopedName = modelName + "." + topicName + "." + table.getName();
                            allClasses.put(scopedName,
                                new ModelClassInfo(scopedName, modelName, topicName,
                                    table.getName(), info, table.getScopedName(null)));
                        }
                    }
                }
            }

            if (!modelClassInfos.isEmpty()) {
                Path constantsFile = writeModelConstants(
                    modelName, modelClassInfos, outputDir);
                generatedFiles.add(constantsFile);
            }

            for (ClassInfo info : modelClassInfos) {
                Path wrapperFile = writeWrapperClass(info, outputDir);
                generatedFiles.add(wrapperFile);
            }
        }

        return new GeneratorResult(generatedFiles, warnings);
    }

    private static ClassInfo extractClassInfo(
        Table table, String modelName, String topicName,
        TransferDescription td, List<String> warnings) {

        String className = table.getName();
        String packageName = GENERATED_PKG + "." + safeIdentifier(modelName) + "."
            + safeIdentifier(topicName);
        String wrapperName = className + "Object";

        List<AttributeInfo> attributes = new ArrayList<>();

        Iterator<ViewableTransferElement> attrsAndRoles =
            table.getAttributesAndRoles2();
        while (attrsAndRoles.hasNext()) {
            ViewableTransferElement vte = attrsAndRoles.next();
            Object obj = vte.obj;

            if (obj instanceof AttributeDef attr) {
                Cardinality card = attr.getCardinality();
                Type domain = attr.getDomainResolvingAliases();
                if (domain == null) {
                    domain = attr.getDomain();
                }
                boolean isList = card != null && card.getMaximum() == Cardinality.UNBOUND;
                boolean isOptional = card != null && card.getMinimum() == 0;

                GroovyType groovyType = mapToGroovyType(
                    domain, attr.getName(), modelName, topicName, td, warnings);

                String accessorKind = groovyType.typeCategory();

                attributes.add(new AttributeInfo(
                    attr.getName(),
                    groovyType.typeName(),
                    groovyType.importName(),
                    accessorKind,
                    isList,
                    isOptional
                ));

            } else if (obj instanceof RoleDef role) {
                String roleName = role.getName();
                AbstractClassDef dest = role.getDestination();
                if (dest != null) {
                    attributes.add(new AttributeInfo(
                        roleName,
                        "IliObject",
                        "ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject",
                        "REFERENCE",
                        false,
                        true
                    ));
                }
            }
        }

        return new ClassInfo(
            modelName, topicName, className,
            packageName, wrapperName, attributes
        );
    }

    static GroovyType mapToGroovyType(
        Type domain, String attrName,
        String modelName, String topicName,
        TransferDescription td, List<String> warnings) {

        Type resolved = domain;
        if (resolved == null) {
            return GroovyType.of("Object", "RAW", "java.lang.Object");
        }

        String typeName = resolved.getClass().getSimpleName();

        if (resolved instanceof TextType) {
            return GroovyType.of("String", "TEXT", null);
        } else if (resolved instanceof NumericType) {
            return GroovyType.of("BigDecimal", "NUMERIC", "java.math.BigDecimal");
        } else if (resolved instanceof EnumerationType) {
            return GroovyType.of("String", "ENUM", null);
        } else if (resolved instanceof CompositionType compType) {
            Table component = compType.getComponentType();
            if (component != null) {
                String compClassName = component.getName();
                String compPkg = GENERATED_PKG + "." + safeIdentifier(modelName)
                    + "." + safeIdentifier(topicName);
                String compFullName = compPkg + "." + compClassName + "Object";
                return GroovyType.of(
                    compClassName + "Object",
                    "STRUCT",
                    compFullName
                );
            }
            return GroovyType.of("IliObject", "RAW",
                "ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject");
        } else if (resolved instanceof ReferenceType) {
            return GroovyType.of("IliObject", "REFERENCE",
                "ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject");
        } else {
            String scopedName = resolved.getScopedName(null);
            if (scopedName != null && (scopedName.contains("DATE")
                || scopedName.contains("XMLDate") || scopedName.contains("INTERLIS.Date"))) {
                return GroovyType.of("LocalDate", "DATE", "java.time.LocalDate");
            }
            if (scopedName != null && (scopedName.contains("DATETIME")
                || scopedName.contains("INTERLIS.DateTime"))) {
                return GroovyType.of("LocalDateTime", "DATETIME", "java.time.LocalDateTime");
            }
            if (typeName.contains("Boolean")) {
                return GroovyType.of("Boolean", "BOOLEAN", null);
            }
            return GroovyType.of("String", "TEXT", null);
        }
    }

    private static Path writeModelConstants(
        String modelName, List<ClassInfo> classInfos, Path outputDir)
        throws IOException {

        String safeModel = safeIdentifier(modelName);
        Path pkgDir = outputDir.resolve(GENERATED_PKG);
        Files.createDirectories(pkgDir);

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(GENERATED_PKG).append("\n\n");
        sb.append("import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliClassRef\n");
        sb.append("import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject\n\n");

        sb.append("class ").append(safeModel).append("Model {\n\n");

        for (ClassInfo info : classInfos) {
            String constName = safeIdentifier(info.className()).toUpperCase();
            String scopedName = info.modelName() + "." + info.topicName()
                + "." + info.className();
            String wrapperFqcn = info.packageName() + "." + info.wrapperName();

            sb.append("    static final IliClassRef<").append(info.wrapperName())
                .append("> ").append(constName).append(" = new IliClassRef<")
                .append(info.wrapperName()).append(">() {\n");
            sb.append("        String scopedName() { '").append(scopedName).append("' }\n");
            sb.append("        Class<").append(info.wrapperName())
                .append("> wrapperType() { ").append(info.wrapperName()).append(".class }\n");
            sb.append("    }\n\n");
        }

        sb.append("}\n");

        Path file = pkgDir.resolve(safeModel + "Model.groovy");
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        return file;
    }

    private static Path writeWrapperClass(ClassInfo info, Path outputDir)
        throws IOException {

        String pkgPath = info.packageName().replace('.', '/');
        Path pkgDir = outputDir.resolve(pkgPath);
        Files.createDirectories(pkgDir);

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(info.packageName()).append("\n\n");

        List<String> imports = collectImports(info);
        for (String imp : imports) {
            sb.append("import ").append(imp).append("\n");
        }
        sb.append("\n");

        sb.append("class ").append(info.wrapperName())
            .append(" implements IliObject {\n\n");
        sb.append("    private final IliObject delegate\n\n");

        sb.append("    ").append(info.wrapperName())
            .append("(IliObject delegate) {\n");
        sb.append("        this.delegate = delegate\n");
        sb.append("    }\n\n");

        for (AttributeInfo attr : info.attributes()) {
            String attrName = attr.name();
            String groovyName = groovyPropertyName(attrName);
            String typeName = attr.groovyType();
            String accessor = groovyAccessor(attr, attrName);

            if (attr.isList()) {
                sb.append("    List<").append(typeName).append("> get")
                    .append(capitalize(groovyName)).append("() {\n");
                sb.append("        if (!delegate.isDefined('").append(attrName)
                    .append("')) return []\n");
                sb.append("        delegate.structures('").append(attrName)
                    .append("').collect { new ").append(typeName).append("(it) }\n");
                sb.append("    }\n\n");
            } else {
                sb.append("    ").append(typeName).append(" get")
                    .append(capitalize(groovyName)).append("() {\n");
                sb.append("        ").append(accessor).append("\n");
                sb.append("    }\n\n");
            }
        }

        writeDelegatedMethods(sb);

        sb.append("}\n");

        Path file = pkgDir.resolve(info.wrapperName() + ".groovy");
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        return file;
    }

    private static List<String> collectImports(ClassInfo info) {
        List<String> imports = new ArrayList<>();
        imports.add("ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject");
        imports.add("ch.interlis.ilivalidatordesktop.validation.groovy.api.IliReference");

        for (AttributeInfo attr : info.attributes()) {
            if (attr.importName() != null) {
                String imp = attr.importName();
                if (!imports.contains(imp)) {
                    imports.add(imp);
                }
            }
        }

        if (hasListAttribute(info)) {
            if (!imports.contains("java.util.List")) {
                imports.add("java.util.List");
            }
        }

        imports.sort(Comparator.naturalOrder());
        return imports;
    }

    private static boolean hasListAttribute(ClassInfo info) {
        for (AttributeInfo attr : info.attributes()) {
            if (attr.isList()) return true;
        }
        return false;
    }

    private static String groovyAccessor(AttributeInfo attr, String attrName) {
        String typeCategory = attr.typeCategory();
        if (typeCategory == null) {
            return "delegate.raw('" + attrName + "')";
        }
        return switch (typeCategory) {
            case "TEXT" -> "delegate.text('" + attrName + "')";
            case "NUMERIC" -> "delegate.number('" + attrName + "')";
            case "BOOLEAN" -> "delegate.bool('" + attrName + "')";
            case "ENUM" -> "delegate.enumValue('" + attrName + "')";
            case "DATE" -> "delegate.date('" + attrName + "')";
            case "DATETIME" -> "delegate.dateTime('" + attrName + "')";
            case "STRUCT" -> "new " + attr.groovyType() + "(delegate.struct('" + attrName + "'))";
            case "REFERENCE" -> "delegate.reference('" + attrName + "')";
            default -> "delegate.raw('" + attrName + "')";
        };
    }

    private static String groovyPropertyName(String attrName) {
        if (attrName == null || attrName.isEmpty()) return attrName;
        if (attrName.length() == 1) return attrName.toLowerCase();
        char first = Character.toLowerCase(attrName.charAt(0));
        return first + attrName.substring(1);
    }

    private static void writeDelegatedMethods(StringBuilder sb) {
        sb.append("    String tid() { delegate.tid() }\n\n");
        sb.append("    String objectTag() { delegate.objectTag() }\n\n");
        sb.append("    boolean isDefined(String attribute) { delegate.isDefined(attribute) }\n\n");
        sb.append("    int valueCount(String attribute) { delegate.valueCount(attribute) }\n\n");
        sb.append("    String text(String attribute) { delegate.text(attribute) }\n\n");
        sb.append("    java.util.Optional<String> optionalText(String attribute) { delegate.optionalText(attribute) }\n\n");
        sb.append("    BigDecimal number(String attribute) { delegate.number(attribute) }\n\n");
        sb.append("    java.util.Optional<BigDecimal> optionalNumber(String attribute) { delegate.optionalNumber(attribute) }\n\n");
        sb.append("    Boolean bool(String attribute) { delegate.bool(attribute) }\n\n");
        sb.append("    String enumValue(String attribute) { delegate.enumValue(attribute) }\n\n");
        sb.append("    LocalDate date(String attribute) { delegate.date(attribute) }\n\n");
        sb.append("    LocalDateTime dateTime(String attribute) { delegate.dateTime(attribute) }\n\n");
        sb.append("    IliObject struct(String attribute) { delegate.struct(attribute) }\n\n");
        sb.append("    List<IliObject> structures(String attribute) { delegate.structures(attribute) }\n\n");
        sb.append("    IliReference reference(String roleOrAttribute) { delegate.reference(roleOrAttribute) }\n\n");
        sb.append("    Object raw(String attribute) { delegate.raw(attribute) }\n\n");
        sb.append("    ch.interlis.iom.IomObject unwrap() { delegate.unwrap() }\n\n");
        sb.append("    @Override String toString() { delegate.toString() }\n");
    }

    static String safeIdentifier(String name) {
        if (name == null || name.isEmpty()) return "Unknown";
        return name.replaceAll("[^a-zA-Z0-9_]", "_");
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    record GroovyType(String typeName, String typeCategory, String importName) {
        static GroovyType of(String typeName, String typeCategory, String importName) {
            return new GroovyType(typeName, typeCategory, importName);
        }
    }

    record ClassInfo(
        String modelName,
        String topicName,
        String className,
        String packageName,
        String wrapperName,
        List<AttributeInfo> attributes
    ) {}

    record AttributeInfo(
        String name,
        String groovyType,
        String importName,
        String typeCategory,
        boolean isList,
        boolean isOptional
    ) {}

    record ModelClassInfo(
        String scopedName,
        String modelName,
        String topicName,
        String className,
        ClassInfo classInfo,
        String iliScopedName
    ) {}
}
