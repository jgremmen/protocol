# Quick Start

This page walks through the complete life cycle of a protocol: creating a factory, obtaining a protocol, recording
messages, organizing them in groups and rendering the result. The examples follow an order import service, the same
scenario that the other pages of this manual use.


## The Pipeline

Many business operations produce findings that are not exceptions. An order import accepts most orders, rejects some,
and notices a few things that a clerk or an operator should know about. Writing these findings to a log file loses
their relation to the operation, and returning them as a list of strings loses their severity and their audience.

A protocol collects such findings while the operation runs and keeps their structure. Working with the library always
follows the same four steps.

1. A **factory** is created once and shared by the application. It decides how message texts are stored and how they
   are turned into displayable text.
2. The factory creates a **protocol** for each operation, for example for each import run.
3. The operation adds **messages** to the protocol. Each message has a level, may have tags, parameters and an
   exception, and may be placed in a group.
4. The protocol is **formatted** into the output a consumer needs, such as a text tree for a log file or JSON for a
   user interface. A matcher selects the messages that are included.


## Minimal Example

The smallest useful program records a few messages and renders them as a text tree.

```java title="MinimalExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

public class MinimalExample
{
  public static void main(String[] args)
  {
    StringProtocolFactory factory =
        StringProtocolFactory.createPlainTextFactory();
    Protocol<String> protocol = factory.createProtocol();

    protocol.info().message("Import started");
    protocol.warn().message("Order 1002 has no delivery address");
    protocol.info().message("Import finished");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Import started  {level=INFO,tags=[default]}
    // │
    // ├──Order 1002 has no delivery address  {level=WARN,tags=[default]}
    // │
    // └──Import finished  {level=INFO,tags=[default]}
  }
}
```

`createPlainTextFactory()` returns a factory that stores each message text as it is and performs no parameter
substitution. The methods `info()` and `warn()` select the level of the next message and return a builder. The call to
`message(...)` completes the builder and adds the message to the protocol.

`toStringTree()` renders the protocol with the `TechnicalProtocolFormatter`. This formatter is meant for diagnostics:
it shows every message together with its level and its tags. Each message carries the tag `default` even though no tag
was assigned, because the library adds this tag to every message.


## Parameters

Most messages contain values that change from call to call. Concatenating these values into the message text works,
but it mixes the stable text with the variable parts. Parameters keep them apart: the message text contains
placeholders, and the values are attached to the message with `with(...)`.

The factory determines the placeholder syntax. `createJavaMessageFormatFactory()` formats messages with
`java.text.MessageFormat`, which refers to parameters by index. The parameter names are therefore the strings `"0"`,
`"1"` and so on.

```java title="ParameterExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

public class ParameterExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createJavaMessageFormatFactory()
        .createProtocol();

    protocol
        .info()
        .message("Imported {0} of {1} orders")
        .with("0", 48)
        .with("1", 50);

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Imported 48 of 50 orders  {level=INFO,tags=[default]}
  }
}
```

The values are stored with the message and substituted only when the protocol is formatted. The
[Parameters](../core/parameters.md) page explains parameters in detail, including parameters that are shared by all
messages of a protocol.


## Tags

Levels express how severe a message is. Tags express who a message is meant for. A message about a rejected order
concerns the clerk who submitted it, while a message about a slow database concerns the operations team. Tags are
free-form strings and need no registration.

```java title="TagExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

public class TagExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol
        .warn()
        .forTag("ui")
        .message("Order 1002 lacks an address");
    protocol
        .error()
        .forTags("ui", "ops")
        .message("Order 1003 was not saved");
    protocol
        .info()
        .forTag("audit")
        .message("Import started by user jdoe");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 lacks an address  {level=WARN,tags=[default,ui]}
    // │
    // ├──Order 1003 was not saved  {level=ERROR,tags=[default,ops,ui]}
    // │
    // └──Import started by user jdoe  {level=INFO,tags=[audit,default]}
  }
}
```

`forTag(...)` adds one tag and `forTags(...)` adds several. Tags become useful when a protocol is formatted or queried,
because a matcher can select the messages for one audience. The [Tags](../core/tags.md) page covers tags and the rules
that add tags automatically.


## Groups

An import processes many orders, and the findings of one order belong together. A group collects them under a header
message. Groups are created from a protocol or from another group, and messages are added to a group exactly as they
are added to a protocol.

```java title="GroupExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

public class GroupExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createJavaMessageFormatFactory()
        .createProtocol();

    protocol.info().message("Import started");

    ProtocolGroup<String> order = protocol
        .createGroup("order-1002")
        .setGroupMessage("Order {0}")
        .with("0", "1002");
    order.info().message("3 line items read");
    order.warn().message("Delivery address is missing");

    protocol.info().message("Import finished");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Import started  {level=INFO,tags=[default]}
    // │
    // ├──Order 1002  {level=WARN}
    // │  │
    // │  ├──3 line items read  {level=INFO,tags=[default]}
    // │  │
    // │  └──Delivery address is missing  {level=WARN,tags=[default]}
    // │
    // └──Import finished  {level=INFO,tags=[default]}
  }
}
```

The name passed to `createGroup(...)` identifies the group within the protocol, so it can be found again with
`getGroupByName("order-1002")`. `setGroupMessage(...)` defines the header of the group, and `with(...)` adds a
parameter to the header. The level shown for the header is derived from the messages in the group. The
[Groups](../core/groups.md) page explains headers, visibility and level limits.


## Formatting for an Audience

A protocol is usually formatted more than once. The operations team reads the complete protocol, while the user
interface shows only the messages meant for the user. `format(...)` takes a protocol formatter and a matcher that
selects the messages to include.

```java title="JsonExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

public class JsonExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol
        .info()
        .forTag("audit")
        .message("Import started by user jdoe");
    protocol
        .warn()
        .forTag("ui")
        .message("Order 1002 has no delivery address");

    String json = protocol.format(
        new JsonProtocolFormatter<>(), hasTag("ui"));

    System.out.println(json);
    // prints (creation time differs):
    // [
    //   {
    //     "creation-time": "2026-12-01T19:53:33.225Z",
    //     "group": false,
    //     "group-message": false,
    //     "level": "warn",
    //     "level-severity": 300,
    //     "message": "Order 1002 has no delivery address",
    //     "message-id": "Order 1002 has no delivery address",
    //     "throwable": false,
    //     "tags": [
    //       "ui"
    //     ]
    //   }
    // ]
  }
}
```

The matcher `hasTag("ui")` selects the warning and leaves out the audit message. The JSON formatter writes each
selected message as an object with its level, text, tags and some metadata. The
[Formatting](../formatting/protocol-formatter.md) section describes all formatters and how to write new ones.


## Querying

Before a protocol is formatted, the operation often needs to know what it contains. An import that recorded errors
might roll back its transaction, and a user interface might show a warning icon only if there are warnings for the
user. `matches(...)` tests whether any message satisfies a matcher, and `getVisibleEntryCount(...)` counts them.

```java title="QueryExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

public class QueryExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.warn().forTag("ui").message("Order 1002 is incomplete");
    protocol.info().forTag("ui").message("Order 1004 was imported");

    boolean failed = protocol.matches(isError());
    // false: no message has level ERROR or higher

    int userWarnings =
        protocol.getVisibleEntryCount(hasTag("ui").and(isWarn()));
    // 1: only the message about order 1002

    System.out.println(failed + " " + userWarnings);
    // prints: false 1
  }
}
```

Level matchers such as `isWarn()` match the given level and every level above it, so `isWarn()` also matches errors.
Matchers are combined with `and(...)` and `or(...)`. The [Querying](../core/querying.md) page and the
[Programmatic Matchers](../matcher/programmatic-matchers/index.md) section explain matchers in depth.


## Next Steps

The [Core Concepts](../core/protocols-and-messages.md) section explains protocols, messages, levels, tags, groups,
parameters and querying one at a time. The [Configuration](../configuration/index.md) section shows how messages can
be loaded from resource bundles or from the message-format library, and how they are formatted. Matchers can also be
written as text, which the [Expression Language](../matcher/expression-language/index.md) page describes.
