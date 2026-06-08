package ch.interlis.ilivalidatordesktop.validation.groovy.engine;

import ch.interlis.iom.IomObject;
import ch.interlis.iox.IoxLogging;
import ch.interlis.iox_j.logging.LogEventFactory;
import ch.interlis.iox_j.validator.ObjectPool;
import ch.ehi.iox.objpool.ObjectPoolManager;

import java.util.HashMap;

public final class ObjectPoolTestHelper {

    private ObjectPoolTestHelper() {
    }

    public static ObjectPool createEmptyPool() {
        IoxLogging logging = event -> {};

        LogEventFactory lef = new LogEventFactory();
        lef.setLogger(logging);

        return new ObjectPool(false, logging, lef, new HashMap<>(), new ObjectPoolManager());
    }

    public static ObjectPool createPopulatedPool(String basketId, IomObject... objects) {
        ObjectPool pool = createEmptyPool();
        pool.startNewTransfer();
        pool.startBasket(basketId, false);

        for (IomObject obj : objects) {
            pool.addObject(obj, basketId);
        }

        return pool;
    }
}
