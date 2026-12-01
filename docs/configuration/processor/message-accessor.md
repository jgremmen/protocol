# MessageAccessor Message Processor

`MessageAccessorMessageProcessor` resolves messages from the
[message-format](https://github.com/jgremmen/message-format) library. That library keeps its messages in a
`MessageAccessor`, a catalog of parsed message templates identified by codes. The string passed to `message(...)` is a
message code, the processor returns the library's `Message` object, and the code becomes the message id. The processor
is used together with the [MessageFormatFormatter](../formatter/message-format.md), which formats the messages.

/// note | Module
`MessageAccessorMessageProcessor` belongs to the `protocol-message-format` module (module name
`de.sayayi.lib.protocol.message.format`), which depends on the message-format library. The
[Installation](../../getting-started/installation.md) page shows the dependency declarations.
///


## Strict Mode

`new MessageAccessorMessageProcessor(accessor)` creates a processor that accepts only known codes. A code that the
accessor does not know causes a `ProtocolException`, just like an unknown key with the other lookup processors.

```java title="MessageAccessorExample.java"
import de.sayayi.lib.message.Message;
import de.sayayi.lib.message.MessageSupport.ConfigurableMessageSupport;
import de.sayayi.lib.message.MessageSupportFactory;
import de.sayayi.lib.message.formatter.DefaultFormatterService;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.format.MessageAccessorMessageProcessor;
import de.sayayi.lib.protocol.message.format.MessageFormatFormatter;

public class MessageAccessorExample
{
  public static void main(String[] args)
  {
    ConfigurableMessageSupport messageSupport = MessageSupportFactory
        .create(DefaultFormatterService.getSharedInstance());
    messageSupport.addMessage("ORDER-NO-ADDRESS",
        "Order %{order} has no delivery address");

    Protocol<Message> protocol = new GenericProtocolFactory<>(
        new MessageAccessorMessageProcessor(
            messageSupport.getMessageAccessor()),
        new MessageFormatFormatter(messageSupport))
        .createProtocol();

    protocol.warn().message("ORDER-NO-ADDRESS").with("order", "1002");

    try {
      protocol.warn().message("Order %{order} is invalid");
    } catch(ProtocolException ex) {
      System.out.println(ex.getMessage());
      // prints: missing message in bundle for code
      //         'Order %{order} is invalid'
    }

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 has no delivery address  {level=WARN,tags=[default]}
  }
}
```


## Parser Fallback

With `new MessageAccessorMessageProcessor(accessor, true)`, the processor falls back to parsing: if the string is not a
known code, it is parsed as a message template with the accessor's message factory. Registered messages and texts
written directly in the code can then be mixed. A text that is not a valid template causes a `ProtocolException` whose
cause is the library's `MessageParserException`.

A parsed text has no code, so the message id is a random UUID. Such messages cannot be found with `hasMessage(...)`.

```java title="ParserFallbackExample.java"
import de.sayayi.lib.message.Message;
import de.sayayi.lib.message.MessageSupport.ConfigurableMessageSupport;
import de.sayayi.lib.message.MessageSupportFactory;
import de.sayayi.lib.message.formatter.DefaultFormatterService;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.format
    .MessageAccessorMessageProcessor;
import de.sayayi.lib.protocol.message.format.MessageFormatFormatter;

public class ParserFallbackExample
{
  public static void main(String[] args)
  {
    ConfigurableMessageSupport messageSupport = MessageSupportFactory
        .create(DefaultFormatterService.getSharedInstance());
    messageSupport.addMessage("ORDER-NO-ADDRESS",
        "Order %{order} has no delivery address");

    Protocol<Message> protocol = new GenericProtocolFactory<>(
        new MessageAccessorMessageProcessor(
            messageSupport.getMessageAccessor(), true),
        new MessageFormatFormatter(messageSupport))
        .createProtocol();

    // a registered code
    protocol.warn().message("ORDER-NO-ADDRESS").with("order", "1002");

    // not a code: parsed as a template
    protocol
        .info()
        .message("Order %{order} imported")
        .with("order", "1003");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 has no delivery address  {level=WARN,tags=[default]}
    // │
    // └──Order 1003 imported  {level=INFO,tags=[default]}
  }
}
```

Every string that is not a known code is looked up first and then parsed. When codes follow a naming convention, a
subclass can skip the lookup for strings that cannot be codes by overriding the protected method
`isInvalidMessageCode(String)`. If it returns `true`, the string is not looked up as a code. With parser fallback, it is
parsed directly; without parser fallback, it causes a `ProtocolException`.

```java
import de.sayayi.lib.message.MessageSupport.MessageAccessor;
import de.sayayi.lib.protocol.message.format
    .MessageAccessorMessageProcessor;

// codes consist of upper case letters, digits and hyphens
public class ConventionMessageProcessor
    extends MessageAccessorMessageProcessor
{
  public ConventionMessageProcessor(MessageAccessor accessor) {
    super(accessor, true);
  }

  @Override
  protected boolean isInvalidMessageCode(String codeOrMessageFormat) {
    return !codeOrMessageFormat.matches("[A-Z0-9-]+");
  }
}
```

`getIdFromMessage(Message)`, used by `withMessage(Message)`, returns the code of a message that has one and a random
UUID otherwise. The processor is thread safe if the message accessor is.
