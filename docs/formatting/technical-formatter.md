# Technical Formatter

During development and in support cases, the question is often simply what a protocol contains: which messages, at
which level, with which tags, in which groups. The `TechnicalProtocolFormatter` answers it with a text tree that shows
every message together with this metadata. Its output is meant for developers, log files and test assertions, not for
end users.


## Using the Formatter

`TechnicalProtocolFormatter` is a [configured formatter](protocol-formatter.md#configuredprotocolformatter) that
selects every message. It is passed to `format(...)` without a matcher. `Protocol.toStringTree()` is a shorthand that
formats the protocol with a new instance of the formatter.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.TechnicalProtocolFormatter;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import started");

String explicit = protocol.format(new TechnicalProtocolFormatter<>());
String shorthand = protocol.toStringTree();
// both contain: ■──Import started  {level=INFO,tags=[default]}
```


## Output Format

Each entry occupies one line, and entries are separated by a line that continues the tree. The first entry of the
protocol starts with `■──`, further entries with `├──`, and the last entry at each depth with `└──`. Entries inside a
group are indented below the group header.

After the formatted message text, the formatter appends the metadata in braces. Messages show their level and their
tags, sorted by name. A group header whose entries follow shows only its level, which is derived from the visible
messages of the group. A group shown with its header only appears like a message with an empty tag list.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().forTag("audit").message("Import started by jdoe");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1002");
order.debug().forTag("check").message("Address checked");
order.warn().forTag("ui").message("Delivery date is in the past");

ProtocolGroup<String> lines = order.createGroup();
lines
    .setGroupMessage("3 line items")
    .setVisibility(Visibility.SHOW_HEADER_ONLY);
lines.info().message("Line 1 is valid");

protocol.error().forTag("ops").message("Import aborted");

String tree = protocol.toStringTree();
// ■──Import started by jdoe  {level=INFO,tags=[audit,default]}
// │
// ├──Order 1002  {level=WARN}
// │  │
// │  ├──Address checked  {level=DEBUG,tags=[check,default]}
// │  │
// │  ├──Delivery date is in the past  {level=WARN,tags=[default,ui]}
// │  │
// │  └──3 line items  {level=INFO,tags=[]}
// │
// └──Import aborted  {level=ERROR,tags=[default,ops]}
```

The level is written with its `toString()` representation. For the predefined levels this is the constant name, such
as `WARN`. Levels implemented as lambdas show an unreadable class name, which is one reason to implement
[user-defined levels](../configuration/user-defined-levels.md) as an enum.

The message text is produced by the factory's message formatter, so placeholders are substituted as in any other
output. The formatter does not escape the text, and it does not show parameters, exceptions or creation times.


## Thread Safety

A `TechnicalProtocolFormatter` instance keeps its output in a field and must not be used by several threads at the
same time. `toStringTree()` creates a new instance on every call and is therefore safe to use from any thread, as long
as the protocol itself is not modified concurrently.


## Customizing the Tree

`TechnicalProtocolFormatter` is final. Its tree layout comes from `AbstractTreeProtocolFormatter`, which a formatter
with a different line content can extend. The
[Custom Formatters](custom-formatter.md#extending-abstracttreeprotocolformatter) page shows how.
