
package com.concurrencylab.concurrent.readerwriter;

import java.util.function.Supplier;

public interface EnrollmentReadWriteStrategy {

    <T> T read(Supplier<T> operation);

    <T> T write(Supplier<T> operation);
}
