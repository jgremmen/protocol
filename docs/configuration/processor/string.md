# String Message Processor

`StringMessageProcessor` treats the string passed to `message(...)` as the message itself. It stores the string
unchanged and uses it as the message id as well. It is the processor of all factories created by
`StringProtocolFactory`, and the natural choice for applications whose messages are written in the code.

The processor is the enum constant `StringMessageProcessor.INSTANCE`. It never fails, because every string is a valid
message.

```java
import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor.MessageWithId;
import de.sayayi.lib.protocol.message.processor.StringMessageProcessor;

MessageWithId<String> processed =
    StringMessageProcessor.INSTANCE.processMessage("Order {0} imported");

String id = processed.id();
// id == "Order {0} imported"

String message = processed.message();
// message == "Order {0} imported"
```

Because the id is the unformatted text, all messages created from the same text share an id, whatever their
parameters. The id therefore identifies the kind of message, and `hasMessage("Order {0} imported")` finds every order
that was imported. Messages added with `withMessage(String)` get the same id, because `getIdFromMessage(String)`
returns the string as well.
