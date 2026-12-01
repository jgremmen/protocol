# Protocols and Messages

A `Protocol` collects the messages that accumulate while a business operation runs, such as an import job, a
validation pass or a multi-step workflow. Instead of spreading this information over log files, exceptions and return
values, the operation records it in one place. The messages keep their level, their tags, their parameters and their
position in the structure of the operation. Afterwards they can be queried, filtered and formatted for different
audiences.


## The Protocol Interface

`Protocol<M>` is generic. The type parameter `M` is the internal representation of a message, which is chosen by the
factory that created the protocol. With the factories of `StringProtocolFactory`, `M` is `String` and the text passed
to `message(...)` is stored as it is. Other factories store a message object resolved from a resource bundle or a
parsed template of the message-format library. Code that only records messages hardly ever deals with `M` directly,
because it always passes strings to the builder. The [Factories](../configuration/protocol-factory.md) page explains
how a factory determines `M`.


## Creating a Protocol

A protocol is always created by a `ProtocolFactory`. The factory holds the configuration that all its protocols share,
so it is usually created once and kept, for example in a static field or as a bean of a dependency injection container.
Each operation then creates its own protocol.

```java title="OrderImport.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

public class OrderImport
{
  // shared by all import runs
  private static final StringProtocolFactory FACTORY =
      StringProtocolFactory.createJavaMessageFormatFactory();

  public Protocol<String> run()
  {
    // a new, empty protocol for this run
    Protocol<String> protocol = FACTORY.createProtocol();

    protocol.info().message("Import started");
    return protocol;
  }
}
```

Every protocol and every group receives an id of type `long` when it is created. The ids are taken from a single
counter for the whole JVM, so they are unique across all factories. `getId()` returns the id, which can be used to
correlate a protocol with log entries.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

StringProtocolFactory factory =
    StringProtocolFactory.createJavaMessageFormatFactory();

Protocol<String> first = factory.createProtocol();
Protocol<String> second = factory.createProtocol();

boolean distinct = first.getId() != second.getId();
// distinct == true
```


## Adding Messages

A message is added with a chain of builder calls. The chain starts by selecting the level, optionally adds tags and an
exception, and ends with the message text. Parameters can be attached after the text.

`Protocol` offers `debug()`, `info()`, `warn()` and `error()` for the predefined levels, `error(Throwable)` for an
error with an exception, and `add(Level)` for any other level. Each of them returns a `ProtocolMessageBuilder`. The
builder collects the tags and the exception, and its `message(String)` method adds the message to the protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.io.IOException;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

// a warning meant for the user interface
protocol
    .warn()
    .forTag("ui")
    .message("Order 1002 has no delivery address");

// an error together with the exception that caused it
protocol
    .error(new IOException("disk full"))
    .forTag("ops")
    .message("Order 1003 could not be saved");

String tree = protocol.toStringTree();
// ■──Order 1002 has no delivery address  {level=WARN,tags=[default,ui]}
// │
// └──Order 1003 could not be saved  {level=ERROR,tags=[default,ops]}
```

A builder adds nothing to the protocol until `message(...)` is called. A builder that is abandoned before that simply
has no effect.


### The Builder Methods

The methods of `ProtocolMessageBuilder` can be called in any order before `message(...)`.

`forTag(String)` adds one tag, and `forTags(String...)` adds several. Both can be called more than once, and each
call adds to the tags collected so far. A tag name must not be empty; an empty name is rejected with an
`IllegalArgumentException`. The [Tags](tags.md) page explains tags in detail.

`withThrowable(Throwable)` attaches an exception to the message. The shorthand `error(Throwable)` is equivalent to
`add(Level.Shared.ERROR).withThrowable(throwable)`. An exception can be attached to a message of any level.

```java
import de.sayayi.lib.protocol.Level;

// equivalent to protocol.error(ex).message(...)
protocol
    .add(Level.Shared.ERROR)
    .withThrowable(new IllegalStateException("closed"))
    .message("Order 1004 was skipped");

// an exception on a warning
protocol
    .warn()
    .withThrowable(new NumberFormatException("12,5"))
    .message("Quantity of order 1005 was rounded");
```

`message(String)` hands the text to the factory's `MessageProcessor`, which turns it into the internal representation
`M` and assigns a message id. With the factories of `StringProtocolFactory`, the text is stored unchanged. Other
processors treat the text as a key and look up the actual message; such processors throw a `ProtocolException` if the
key is unknown, and no message is added in that case. The
[Message Processor](../configuration/processor/index.md) pages describe the available processors.

`withMessage(M)` adds a message that is already in the internal representation and skips the message processor. It is
useful with factories whose `M` is not `String`, when the application has already obtained the message object. The
message id is derived from the object by the processor's `getIdFromMessage(M)` method.


### Message Parameters

`message(...)` returns a `MessageParameterBuilder`. Its `with(String, Object)` method attaches a named parameter to the
message, and overloads for `boolean`, `int`, `long`, `float` and `double` avoid explicit boxing. `with(Map)` attaches
all entries of a `Map<String,Object>`. A parameter name must not be empty.

```java
// MessageFormat placeholders refer to the parameters "0" and "1"
protocol
    .info()
    .message("Imported {0} of {1} orders")
    .with("0", 48)
    .with("1", 50);
// formatted text: "Imported 48 of 50 orders"
```

`MessageParameterBuilder` extends `Protocol`. The next message can therefore be added directly in the same chain, and
the builder behaves exactly like the protocol the message was added to.

```java
// two messages in one statement
protocol
    .info()
    .message("Order {0} read")
    .with("0", "1006")
    .warn()
    .forTag("ui")
    .message("Order {0} has no customer number")
    .with("0", "1006");
```

Parameters can also be set on the protocol itself, in which case every message of the protocol sees them. The
[Parameters](parameters.md) page describes both kinds of parameters and how they interact.


## Message Identity

Each message has an id and a creation time. The id is assigned by the message processor and identifies what the
message says, not which entry in the protocol it is. `StringMessageProcessor`, which all factories of
`StringProtocolFactory` use, takes the message text itself as id. Two messages with the same text therefore have the
same id. The processors for resource bundles, maps and properties use the lookup key as id.

The creation time is the wall-clock time in milliseconds since the epoch at which the message was added. Both values
are available from the `MessageParameterBuilder` returned by `message(...)`, because it also implements
`Protocol.GenericMessage`.

```java
import de.sayayi.lib.protocol.Protocol.MessageParameterBuilder;

MessageParameterBuilder<String> imported = protocol
    .info()
    .message("Order {0} imported")
    .with("0", "1007");

String messageId = imported.getMessageId();
// messageId == "Order {0} imported"

long createdAt = imported.getTimeMillis();
// milliseconds since 1970-01-01T00:00:00Z
```

The message id is the criterion of the matcher `hasMessage(String)`, which finds all messages with a given id. With
resource bundles, the id is the bundle key, which makes such a matcher independent of the language of the message.


## Protocol Hierarchy

A protocol can contain groups, and groups can contain further groups. `createGroup()` creates a `ProtocolGroup` as a
child of the protocol it is called on. Because `ProtocolGroup` extends `Protocol`, a group supports the same builder,
query and format methods as a protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

ProtocolGroup<String> order = protocol.createGroup("order-1002");
ProtocolGroup<String> lineItem = order.createGroup("line-1");

boolean parentIsOrder = lineItem.getParent() == order;
// parentIsOrder == true

boolean rootIsProtocol = lineItem.getRootProtocol() == protocol;
// rootIsProtocol == true

boolean rootHasParent = protocol.getParent() != null;
// rootHasParent == false
```

`getParent()` returns the protocol or group a group was created on, and `null` for a protocol created by a factory.
`getRootProtocol()` exists only on `ProtocolGroup` and returns the protocol at the top of the hierarchy.
`isProtocolGroup()` tells the two kinds apart. Groups inherit the parameters and the tag propagation rules of their
ancestors. The [Groups](groups.md) page covers headers, visibility, level limits and nesting.


## Thread Safety

A protocol is not thread safe. Adding messages, querying and formatting must not happen concurrently on the same
protocol. Several threads can still contribute to one protocol by working in separate groups, under conditions that
the [Thread Safety](../reference/thread-safety.md) page describes.
