# Map Message Processor

`MapMessageProcessor<M>` looks up messages in a `Map<String,M>`. The string passed to `message(...)` is the key, and
the key becomes the message id. Because the map can hold any message type, the processor works with any message
formatter, for example with `String` messages for `MessageFormat` or with objects of an application's own message type.

The processor copies the map when it is created. Later changes to the original map have no effect, and the processor
is immutable and thread safe. A key that is missing, or that maps to `null`, causes a `ProtocolException`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.MapMessageProcessor;

import java.util.Locale;
import java.util.Map;

Map<String,String> messages = Map.of(
    "import.started", "Import of {0} started",
    "order.no.address", "Order {0} has no delivery address");

Protocol<String> protocol = new GenericProtocolFactory<>(
    new MapMessageProcessor<>(messages),
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

protocol.info().message("import.started").with("0", "orders.csv");
protocol.warn().message("order.no.address").with("0", "1002");

String tree = protocol.toStringTree();
// ■──Import of orders.csv started  {level=INFO,tags=[default]}
// │
// └──Order 1002 has no delivery address  {level=WARN,tags=[default]}
```

A map is useful when messages come from a source that is not a properties file, such as a database table read at
startup, or in tests that need a few messages without a resource file.
