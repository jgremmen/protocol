---
icon: material/home-outline
---

# Protocol User Manual

Business operations produce more than a result. An order import accepts most orders, rejects a few, and notices
details that a clerk, an operator or an auditor should know about. Such findings are not exceptions, and a log file
separates them from the operation they belong to. The Protocol library collects them while the operation runs, keeps
their structure, and turns them into the output each audience needs.

A protocol records messages with a level, which states how severe a message is, and tags, which state who it is meant
for. Messages carry parameters for their variable parts and can be organized in groups, for example one group per
order. When the operation has finished, the application queries the protocol, for example to decide whether to roll
back, and formats it: as a text tree for the log, as JSON for a REST response, or as HTML for a web page. A matcher
selects the messages for each audience.

```java title="OrderImport.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;

public class OrderImport
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createJavaMessageFormatFactory()
        .createProtocol();

    protocol.info().forTag("audit").message("Import started by jdoe");

    ProtocolGroup<String> order = protocol.createGroup("order-1002");
    order.setGroupMessage("Order {0}").with("0", "1002");
    order.warn().forTag("ui").message("Delivery address is missing");

    boolean rollback = protocol.matches(isError());
    // false: nothing failed

    String forUser = protocol.format(
        new JsonProtocolFormatter<>(false), hasTag("ui"));
    // a JSON array with the order group and its warning

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Import started by jdoe  {level=INFO,tags=[audit,default]}
    // │
    // └──Order 1002  {level=WARN}
    //    │
    //    └──Delivery address is missing  {level=WARN,tags=[default,ui]}
  }
}
```


## Features

The library has no runtime dependencies in its core and requires Java 21. It supports the Java module system.

Messages can be plain texts, `MessageFormat` or `String.format` patterns, keys into resource bundles, or message codes
of the message-format library. Levels can be extended with application-specific levels. Groups provide headers, nesting,
level limits and several ways to show or hide their content. Tag propagation rules assign additional audiences
automatically.

Matchers select messages by level, tag, parameter, exception, message id and position in the structure. They can be
combined in code or written as text in a small expression language, which allows selections to be configured. The
built-in formatters produce text trees, JSON and HTML, and custom formatters can produce any other format.


## Reading This Manual

[Getting Started](getting-started/installation.md) lists the dependencies and walks through a first protocol.
[Core Concepts](core/protocols-and-messages.md) explains protocols, messages, levels, tags, groups, parameters and
queries. [Configuration](configuration/index.md) describes factories, message processors, message formatters and
user-defined levels. [Matchers](matcher/programmatic-matchers/index.md) covers the programmatic matchers and the
expression language, and [Formatting](formatting/protocol-formatter.md) the built-in formatters and how to write new
ones. The [Reference](reference/error-handling.md) section collects error handling, thread safety and the expression
grammar.

The examples throughout the manual follow an order import service, so that examples on different pages build on the
same ideas.
