package ch.interlis.ilivalidatordesktop.validation.groovy.api;

import ch.interlis.iom.IomObject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IliObject {

    String tid();

    String objectTag();

    boolean isDefined(String attribute);

    int valueCount(String attribute);

    String text(String attribute);

    Optional<String> optionalText(String attribute);

    BigDecimal number(String attribute);

    Optional<BigDecimal> optionalNumber(String attribute);

    Boolean bool(String attribute);

    String enumValue(String attribute);

    LocalDate date(String attribute);

    LocalDateTime dateTime(String attribute);

    IliObject struct(String attribute);

    List<IliObject> structures(String attribute);

    IliReference reference(String roleOrAttribute);

    Object raw(String attribute);

    IomObject unwrap();
}
