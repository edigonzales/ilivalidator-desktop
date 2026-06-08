package ch.interlis.ilivalidatordesktop.validation.groovy.api;

public interface IliClassRef<T extends IliObject> {

    String scopedName();

    Class<T> wrapperType();
}
