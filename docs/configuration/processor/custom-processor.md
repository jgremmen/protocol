# Custom Message Processors

The built-in processors read messages from code, maps, properties, resource bundles and the message-format library.
Applications that keep their messages elsewhere, for example in a database table or in a catalog with additional
metadata per message, implement `MessageProcessor<M>` themselves.

A processor implements `processMessage(String)`. It interprets the string, usually as a key, and returns a
`MessageWithId<M>` with the message id and the internal message. `GenericMessageWithId<M>` is a ready-made record for
the result. A processor that cannot resolve a string throws a `ProtocolException`, which keeps the protocol unchanged.

Like message formatters, processors are shared by all protocols of a factory and must be thread safe.


## A Catalog With Message Metadata

The following example keeps messages in a catalog whose entries carry a text and a reference to the user manual. The
internal message type is the record `CatalogEntry`, so the processor returns catalog entries, and a matching message
formatter turns them into text. Both are combined with `GenericProtocolFactory`.

```java title="CatalogExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.GenericMessageWithId;

import java.util.Map;

public class CatalogExample
{
  // an entry of the application's message catalog
  record CatalogEntry(String text, String manualSection) {}

  // resolves catalog codes to entries; immutable and thread safe
  static final class CatalogProcessor
      implements MessageProcessor<CatalogEntry>
  {
    private final Map<String,CatalogEntry> catalog;

    CatalogProcessor(Map<String,CatalogEntry> catalog) {
      this.catalog = Map.copyOf(catalog);
    }

    @Override
    public MessageWithId<CatalogEntry> processMessage(String code)
    {
      CatalogEntry entry = catalog.get(code);
      if (entry == null)
        throw new ProtocolException("unknown message code " + code);

      return new GenericMessageWithId<>(code, entry);
    }
  }

  public static void main(String[] args)
  {
    MessageProcessor<CatalogEntry> processor =
        new CatalogProcessor(Map.of(
            "ORD-17", new CatalogEntry(
                "Order has no delivery address", "4.2")));

    // the text, followed by the reference to the manual
    MessageFormatter<CatalogEntry> formatter = message ->
        message.getMessage().text() + " (see section "
        + message.getMessage().manualSection() + ")";

    ProtocolFactory<CatalogEntry> factory =
        new GenericProtocolFactory<>(processor, formatter);

    Protocol<CatalogEntry> protocol = factory.createProtocol();
    protocol.warn().message("ORD-17");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order has no delivery address (see section 4.2)
    //      {level=WARN,tags=[default]}
    // (a single line; wrapped here)
  }
}
```

The message id is the catalog code, so matchers can select messages by code with `hasMessage("ORD-17")`. Custom
protocol formatters have access to the whole `CatalogEntry` through `getMessage()`, for example to render the manual
reference as a link.


## Ids for Messages Added Directly

`withMessage(M)` adds a message object that the application already holds, bypassing `processMessage(...)`. Its id
comes from `getIdFromMessage(M)`, whose default implementation returns a random UUID. A processor whose messages know
their own identity overrides this method, so that such messages get meaningful ids as well. In the example above, the
catalog code could be stored in `CatalogEntry`, and `getIdFromMessage(...)` would return it.
