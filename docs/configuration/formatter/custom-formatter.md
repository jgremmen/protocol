# Custom Message Formatters

The built-in message formatters cover `MessageFormat`, `String.format` and the message-format library. Applications
with a placeholder syntax of their own, or with an existing template engine, implement `MessageFormatter<M>`
themselves.

A message formatter formats a single message. It is not the same as a
[protocol formatter](../../formatting/protocol-formatter.md), which arranges all messages of a protocol into an output
format. Protocol formatters call the message formatter of the factory for each message and group header, so a custom
message formatter is used by every protocol formatter, the built-in ones included.


## Implementing MessageFormatter

`MessageFormatter<M>` has one method, `formatMessage(GenericMessage<M>)`. The argument provides the stored message
through `getMessage()` and the parameters through `getParameterValues()`. The parameter map contains the parameters of
the message and those inherited from its groups and its protocol, merged, with the message's own values taking
precedence. The map is unmodifiable.

A formatter instance is shared by all protocols of a factory and possibly by several threads. It must therefore be
thread safe, which is easiest to achieve without mutable fields.

The following formatter replaces placeholders of the form `${name}` with the parameter of that name. Unknown names are
left in the text, which makes missing parameters visible.

```java title="NamedPlaceholderFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.Protocol.GenericMessage;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// replaces ${name} with the value of parameter "name"
public final class NamedPlaceholderFormatter
    implements MessageFormatter<String>
{
  private static final Pattern PLACEHOLDER =
      Pattern.compile("\\$\\{([^}]+)}");

  @Override
  public String formatMessage(GenericMessage<String> message)
  {
    Map<String,Object> parameters = message.getParameterValues();

    return PLACEHOLDER.matcher(message.getMessage()).replaceAll(match -> {
      String name = match.group(1);
      return Matcher.quoteReplacement(parameters.containsKey(name)
          ? String.valueOf(parameters.get(name)) : match.group());
    });
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol =
        new StringProtocolFactory(new NamedPlaceholderFormatter())
            .createProtocol();

    protocol.set("file", "orders.csv");
    protocol
        .warn()
        .message("Order ${order} in ${file} costs ${price}")
        .with("order", "1002");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 in orders.csv costs ${price}
    //      {level=WARN,tags=[default]}
    // (a single line; wrapped here)
  }
}
```

`StringProtocolFactory(MessageFormatter<String>)` combines the formatter with `StringMessageProcessor`. For other
message types, `GenericProtocolFactory` combines it with a matching [message processor](../processor/index.md).


## Indexed Parameters

`AbstractIndexedMessageFormatter<M>` is the base class of the two built-in formatters for `MessageFormat` and
`String.format`. It collects the parameters named `"0"` to `"31"` into an array, ignoring all other names, and passes
it to the abstract method `formatMessage(GenericMessage<M>, Object[])`. Positions without a parameter contain `null`.
A subclass therefore only has to format a text with an argument array.

```java title="PositionalFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.Protocol.GenericMessage;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.AbstractIndexedMessageFormatter;

// replaces #1, #2, ... with the parameters "0", "1", ...
public final class PositionalFormatter
    extends AbstractIndexedMessageFormatter<String>
{
  @Override
  protected String formatMessage(GenericMessage<String> message,
                                 Object[] parameters)
  {
    String text = message.getMessage();

    // replace from the highest position, so #12 is not taken as #1
    for(int n = parameters.length; n > 0; n--)
      text = text.replace("#" + n, String.valueOf(parameters[n - 1]));

    return text;
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol =
        new StringProtocolFactory(new PositionalFormatter())
            .createProtocol();

    protocol
        .info()
        .message("Order #1 has #2 line items")
        .with("0", "1002")
        .with("1", 3);

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 has 3 line items  {level=INFO,tags=[default]}
  }
}
```

The array passed to the method is newly created for each message, so the method may modify it.
