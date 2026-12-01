# Properties Message Processor

`PropertiesMessageProcessor` looks up messages in a `java.util.Properties` object. The string passed to `message(...)`
is the property key, the property value is the message, and the key becomes the message id. Default properties of the
`Properties` object are taken into account.

The processor does not copy the properties; each lookup reads the object passed to the constructor. A property that is
missing causes a `ProtocolException`. The processor is thread safe, because `Properties` is.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.PropertiesMessageProcessor;

import java.io.IOException;
import java.io.StringReader;
import java.util.Locale;
import java.util.Properties;

Properties messages = new Properties();
try {
  // stands in for a file loaded from the class path
  messages.load(new StringReader(
      "order.no.address=Order {0} has no delivery address\n"));
} catch(IOException ex) {
  throw new IllegalStateException(ex);
}

Protocol<String> protocol = new GenericProtocolFactory<>(
    new PropertiesMessageProcessor(messages),
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

protocol.warn().message("order.no.address").with("0", "1002");

String tree = protocol.toStringTree();
// ■──Order 1002 has no delivery address  {level=WARN,tags=[default]}
```

For translated messages, a [resource bundle](resource-bundle.md) is usually the better choice, because it selects the
properties file for a locale and falls back to more general files.
