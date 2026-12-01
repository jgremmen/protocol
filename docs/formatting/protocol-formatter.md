# Protocol Formatter

A protocol is formatted for a consumer: a text tree for a log file, JSON for a REST response, HTML for a web page. A
`ProtocolFormatter<M,R>` turns a protocol into a result of type `R`. It does not walk the protocol itself. The protocol
calls the formatter once for every visible entry, in the order of the protocol, and the formatter assembles its result
from these calls. Visibility rules, level limits and the matcher are applied before the formatter sees an entry, so a
formatter only deals with output.

The library ships three formatters. The [Technical Formatter](technical-formatter.md) writes a text tree with levels
and tags for diagnostics. The [JSON Formatter](json-formatter.md) writes a JSON array, and the
[HTML Formatter](html/index.md) writes nested HTML lists. The [Custom Formatters](custom-formatter.md) page shows
how to write further formatters.


## Formatting a Protocol

`Protocol.format(ProtocolFormatter, MessageMatcher)` formats a protocol with the given formatter. The matcher selects
the messages to include, exactly as in [queries](../core/querying.md). `format(ProtocolFormatter, String)` accepts the
matcher as an [expression](../matcher/expression-language/index.md), and the formatter's own
`format(Protocol, MessageMatcher)` method does the same from the formatter's side.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().forTag("audit").message("Import started by jdoe");
protocol.warn().forTag("ui").message("Order 1002 is incomplete");

JsonProtocolFormatter<String> json = new JsonProtocolFormatter<>(false);

String viaProtocol = protocol.format(json, hasTag("ui"));
String viaExpression = protocol.format(json, "ui");
String viaFormatter = json.format(protocol, hasTag("ui"));
// all three contain the warning only
```

A group can be formatted on its own. The result then contains the group with its header and its entries, but nothing
from the enclosing protocol.


## The Formatting Life Cycle

Every formatting run calls the formatter in a fixed order.

1. `init(ProtocolFactory, MessageMatcher, int)` prepares the formatter. It receives the factory of the protocol, the
   matcher in effect, and an estimate of the group nesting depth. The factory provides the `MessageFormatter` that
   turns messages into text.
2. `protocolStart()` signals the start of the protocol.
3. For each visible entry in the order of the protocol, one of three methods is called. `message(MessageEntry)`
   receives a message, and also the header of a group that is shown without its entries. `groupStart(GroupStartEntry)`
   receives the header of a group whose entries follow, and `groupEnd(GroupEndEntry)` marks the end of these entries.
4. `protocolEnd()` signals the end of the protocol.
5. `getResult()` returns the result, which `format(...)` passes back to the caller.

`init(...)`, `message(...)` and `getResult()` must be implemented. The other methods have empty default
implementations, so a formatter that produces a flat list needs only the three required methods.

The estimated group depth is the number of nested group levels in the protocol, counting the group being formatted as
a level of its own when a group is formatted directly. It is an upper bound: visibility and the matcher can remove
groups, so the actual depth may be smaller. Formatters use it to size arrays of indentation prefixes or similar
structures.

The [Iterating and Streaming](iterating.md) page describes the entry types, their depths and their first and last
flags in detail. These are the same entries that the formatter receives.


## Reusing Formatters

A formatter collects its result in fields, so an instance must not be used by several threads at the same time. It can
be reused for one formatting run after another, provided `init(...)` resets all state from the previous run. All
built-in formatters do so. A formatter that is used by several threads concurrently needs one instance per thread or
per formatting run; creating a formatter is cheap.


## ConfiguredProtocolFormatter

Some formatters always select the same messages. A formatter for an audit log always formats the messages tagged
`audit`, and a diagnostic dump always formats everything. `ConfiguredProtocolFormatter<M,R>` extends
`ProtocolFormatter` with the method `getMatcher(ProtocolFactory)`, which supplies the matcher. Such a formatter is
passed to `Protocol.format(ConfiguredProtocolFormatter)` without a matcher, or formatted with its own
`format(Protocol)` method.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.TechnicalProtocolFormatter;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.warn().forTag("ui").message("Order 1002 is incomplete");

// TechnicalProtocolFormatter selects every message
String tree = protocol.format(new TechnicalProtocolFormatter<>());
// ■──Order 1002 is incomplete  {level=WARN,tags=[default,ui]}
```

`getMatcher(...)` receives the factory, so a configured formatter can parse its matcher from an expression with
`factory.parseMessageMatcher(...)`. The [Custom Formatters](custom-formatter.md#configured-formatters) page contains an
example.


## Formatters and Message Formatters

Two kinds of formatters are involved when a protocol is formatted, and they are easily confused. A protocol formatter,
the subject of this section, decides the structure of the output: tree lines, JSON objects or HTML elements. A
[message formatter](../configuration/formatter/index.md) turns a single message and its parameters into text. It is
part of the factory's configuration, and protocol formatters obtain it from the factory in `init(...)`. A protocol
formatter therefore works with any message formatter, and the same message texts appear in a text tree and in JSON.
