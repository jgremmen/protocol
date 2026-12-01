# Message Processor

Application code always passes a string to `message(...)` and `setGroupMessage(...)`. What this string means depends
on the factory's `MessageProcessor<M>`. It may be the message text itself, or a key that the processor looks up in a
resource bundle, a map or the message catalog of the message-format library. The processor turns the string into the
internal message representation `M` and assigns a message id.


## The MessageProcessor Interface

`processMessage(String)` returns a `MessageWithId<M>`, a pair of the message id and the message. The record
`GenericMessageWithId<M>` in package `de.sayayi.lib.protocol.message` is a ready-made implementation. Its constructor
with a single argument assigns a random UUID as id.

`getIdFromMessage(M)` derives the id of a message that is added with `withMessage(M)` and therefore does not pass
through `processMessage(...)`. The default implementation returns a random UUID. These UUIDs are unique, but they are
not generated with a cryptographically strong random number generator and must not be used as secrets.


## Built-in Processors

| Processor                                              | String passed to `message(...)` | Message id    |
|--------------------------------------------------------|---------------------------------|---------------|
| [StringMessageProcessor](string.md)                    | the message text                | the text      |
| [MapMessageProcessor](map.md)                          | a key into a map                | the key       |
| [PropertiesMessageProcessor](properties.md)            | a property key                  | the key       |
| [ResourceBundleMessageProcessor](resource-bundle.md)   | a resource bundle key           | the key       |
| [MessageAccessorMessageProcessor](message-accessor.md) | a message code                  | the code      |

With lookup processors, the message id is a stable key that does not depend on the language or on the parameters.
Matchers such as `hasMessage("order.no.address")` can therefore recognize a message reliably.

All built-in processors are thread safe and can be shared. [Custom Message Processors](custom-processor.md) explains
how to implement a processor for another message source.


## Unknown Keys

The lookup processors throw a `ProtocolException` if the key passed to `message(...)` or `setGroupMessage(...)` does
not exist. The exception propagates to the caller, and the protocol remains unchanged: no message is added, and a
group keeps its previous header.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.MapMessageProcessor;

import java.util.Locale;
import java.util.Map;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = new GenericProtocolFactory<>(
    new MapMessageProcessor<>(Map.of(
        "order.no.address", "Order {0} has no delivery address")),
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

String error = "";
try {
  protocol.warn().message("order.no.adress").with("0", "1002");
} catch(ProtocolException ex) {
  error = ex.getMessage();
}
// error == "missing mapped message for key 'order.no.adress'"

int entries = protocol.getVisibleEntryCount(any());
// entries == 0: the failed message was not added
```

A misspelled key is a programming error, and failing loudly keeps it from going unnoticed. Code that records messages
with keys that may be missing, for example keys computed from data, should check them in advance or use a processor
that accepts any text. The [Error Handling](../../reference/error-handling.md) page discusses strategies.
