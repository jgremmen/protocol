# JavaStringFormatFormatter

`JavaStringFormatFormatter` formats messages with `String.format(Locale, String, Object...)`. The message text is the
format string, with conversions such as `%s`, `%d` and `%.2f`. It is the formatter of
`StringProtocolFactory.createJavaStringFormatFactory()`.

`String.format` takes its arguments as an array. The formatter builds the array from the parameters named `"0"` to
`"31"`: the parameter `"0"` is the first argument, `"1"` the second, and so on. Parameters with other names are
ignored. In the format string, `%s` refers to the next argument in order, and `%1$s` refers to the first argument,
which is the parameter `"0"`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaStringFormatFormatter;

import java.util.Locale;

Protocol<String> protocol = new StringProtocolFactory(
    new JavaStringFormatFormatter(Locale.US))
    .createProtocol();

protocol
    .info()
    .message("Imported %d orders in %.1f seconds")
    .with("0", 1500)
    .with("1", 3.14159);

// explicit positions: argument 2 is used before argument 1
protocol
    .warn()
    .message("%2$s rejected order %1$s")
    .with("0", "1002")
    .with("1", "Validation");

String tree = protocol.toStringTree();
// ■──Imported 1500 orders in 3.1 seconds  {level=INFO,tags=[default]}
// │
// └──Validation rejected order 1002  {level=WARN,tags=[default]}
```

`JavaStringFormatFormatter.INSTANCE` uses the default locale of the JVM when the class is loaded. The constructor
`JavaStringFormatFormatter(Locale)` creates a formatter for a fixed locale, which affects number formatting such as
the decimal separator. The formatter is thread safe.

A conversion that does not fit its argument fails when the protocol is formatted. For example, `%d` with a string
argument throws an `IllegalFormatConversionException` from `format(...)` or `toStringTree()`. The format string is
part of the application code, so such errors usually show up in tests.
