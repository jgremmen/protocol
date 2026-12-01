# MessageFormatFormatter

`MessageFormatFormatter` formats messages with the [message-format](https://github.com/jgremmen/message-format)
library. That library manages messages as parsed templates, identified by a code, with named parameters, conditional
text and configurable formatting of values. The formatter is the counterpart of
[MessageAccessorMessageProcessor](../processor/message-accessor.md): the processor resolves a message code to a
`Message`, and the formatter formats it. The internal message type `M` of both is `de.sayayi.lib.message.Message`.

/// note | Module
`MessageFormatFormatter` belongs to the `protocol-message-format` module (module name
`de.sayayi.lib.protocol.message.format`), which depends on the message-format library. The
[Installation](../../getting-started/installation.md) page shows the dependency declarations.
///

The constructor takes the library's `MessageSupport`. For each message, the formatter passes the message and all its
parameters to `MessageSupport.message(Message)`, which formats them. Parameters are passed by name, so message
templates refer to them by name, such as `%{order}`. There is no restriction to numeric names.

```java title="MessageFormatExample.java"
import de.sayayi.lib.message.Message;
import de.sayayi.lib.message.MessageSupport.ConfigurableMessageSupport;
import de.sayayi.lib.message.MessageSupportFactory;
import de.sayayi.lib.message.formatter.DefaultFormatterService;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.format.MessageAccessorMessageProcessor;
import de.sayayi.lib.protocol.message.format.MessageFormatFormatter;

public class MessageFormatExample
{
  public static void main(String[] args)
  {
    ConfigurableMessageSupport messageSupport = MessageSupportFactory
        .create(DefaultFormatterService.getSharedInstance());
    messageSupport.addMessage("ORDER-NO-ADDRESS",
        "Order %{order} has no delivery address");
    messageSupport.addMessage("ORDER-CUSTOMER",
        "Order %{order} belongs to %{customer,null:'no customer'}");

    ProtocolFactory<Message> factory = new GenericProtocolFactory<>(
        new MessageAccessorMessageProcessor(
            messageSupport.getMessageAccessor()),
        new MessageFormatFormatter(messageSupport));

    Protocol<Message> protocol = factory.createProtocol();
    protocol
        .warn()
        .message("ORDER-NO-ADDRESS")
        .with("order", "1002");
    protocol
        .info()
        .message("ORDER-CUSTOMER")
        .with("order", "1002")
        .with("customer", "ACME Corp.");
    protocol
        .warn()
        .message("ORDER-CUSTOMER")
        .with("order", "1003")
        .with("customer", null);

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 has no delivery address  {level=WARN,tags=[default]}
    // │
    // ├──Order 1002 belongs to ACME Corp.  {level=INFO,tags=[default]}
    // │
    // └──Order 1003 belongs to no customer  {level=WARN,tags=[default]}
  }
}
```

The template `ORDER-CUSTOMER` maps a `null` customer to a text of its own. The message code is the message id, so
`hasMessage("ORDER-CUSTOMER")` finds both messages regardless of their parameters. The template syntax, the available
value formatters and the handling of locales are features of the message-format library and are described in its
documentation.

The formatter is thread safe if the `MessageSupport` is, which is the case for the implementations created by
`MessageSupportFactory`.
