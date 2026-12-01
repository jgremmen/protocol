# Custom Formatters

The built-in formatters cover diagnostics, JSON and HTML. Other consumers need other formats: a CSV export for a
spreadsheet, an XML document for an archive system, a plain-text summary for an e-mail, or a list of objects for a
user interface framework. A custom formatter implements `ProtocolFormatter<M,R>` and receives the visible entries of
the protocol one by one, as described in [the formatting life cycle](protocol-formatter.md#the-formatting-life-cycle).
This page shows how to implement formatters for flat and nested output.


## A Flat Formatter

A formatter that ignores the group structure only needs `init(...)`, `message(...)` and `getResult()`. Group headers
whose entries are shown arrive through `groupStart(...)`, which such a formatter leaves out, so only messages and
headers shown on their own appear in the result.

The factory passed to `init(...)` provides the `MessageFormatter`, which turns a message and its parameters into text.
A formatter should always use it instead of `getMessage()`, so that it works with every factory configuration.

```java title="CsvProtocolFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

// one line per message: level;message id;text
public class CsvProtocolFormatter<M>
    implements ProtocolFormatter<M,String>
{
  private MessageFormatter<M> messageFormatter;
  private StringBuilder csv;

  @Override
  public void init(ProtocolFactory<M> factory, MessageMatcher matcher,
                   int estimatedGroupDepth)
  {
    // reset all state, as the formatter may be reused
    messageFormatter = factory.getMessageFormatter();
    csv = new StringBuilder("level;id;text\n");
  }

  @Override
  public void message(MessageEntry<M> message)
  {
    csv.append(message.getLevel()).append(';')
       .append(quote(message.getMessageId())).append(';')
       .append(quote(messageFormatter.formatMessage(message)))
       .append('\n');
  }

  @Override
  public String getResult() {
    return csv.toString();
  }

  private static String quote(String value)
  {
    return value.contains(";") || value.contains("\"")
        ? '"' + value.replace("\"", "\"\"") + '"' : value;
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createJavaMessageFormatFactory()
        .createProtocol();

    protocol.info().message("Import started");
    protocol
        .warn()
        .message("Order {0}; \"zip\" is empty")
        .with("0", "1002");

    System.out.print(
        protocol.format(new CsvProtocolFormatter<>(), isWarn()));
    // prints:
    // level;id;text
    // WARN;"Order {0}; ""zip"" is empty";"Order 1002; ""zip"" is empty"
  }
}
```

The quoting in `quote(...)` is required here: the second message contains both the separator and a quote, and
without quoting the line would have four columns instead of three.

`init(...)` creates new state on every call. The same formatter instance can therefore format several protocols one
after another, as long as it is not used by several threads at the same time.


## Nested Output

A formatter that reproduces the group structure also implements `groupStart(...)` and `groupEnd(...)`. Between these
two calls, the formatter receives the entries of the group, including nested groups. The depth of an entry tells how
deeply it is nested: entries of the root protocol have depth 0, and the entries of a group have the depth of the
group start entry.

The group start entry belongs to the enclosing level, but its depth is the depth of its entries. A formatter that
indents the header like its siblings therefore uses `getDepth() - 1` for the header. The group end entry has the same
depth as the group start entry.

`init(...)` receives an estimate of the nesting depth, which allows the formatter to prepare its indentation strings
once. The estimate is an upper bound.

```java title="XmlProtocolFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

// renders a protocol as an XML document with nested groups
public class XmlProtocolFormatter<M>
    implements ProtocolFormatter<M,String>
{
  private MessageFormatter<M> messageFormatter;
  private StringBuilder xml;
  private String[] indents;

  @Override
  public void init(ProtocolFactory<M> factory, MessageMatcher matcher,
                   int estimatedGroupDepth)
  {
    messageFormatter = factory.getMessageFormatter();
    xml = new StringBuilder();

    // one indentation string per possible depth
    indents = new String[estimatedGroupDepth + 2];
    for(int depth = 0; depth < indents.length; depth++)
      indents[depth] = "  ".repeat(depth + 1);
  }

  @Override
  public void protocolStart() {
    xml.append("<protocol>\n");
  }

  @Override
  public void message(MessageEntry<M> message)
  {
    xml.append(indents[message.getDepth()])
       .append("<message level=\"").append(message.getLevel())
       .append("\">")
       .append(escape(messageFormatter.formatMessage(message)))
       .append("</message>\n");
  }

  @Override
  public void groupStart(GroupStartEntry<M> group)
  {
    var header = group.getGroupMessage();

    xml.append(indents[group.getDepth() - 1])
       .append("<group level=\"").append(header.getLevel())
       .append("\" title=\"")
       .append(escape(messageFormatter.formatMessage(header)))
       .append("\">\n");
  }

  @Override
  public void groupEnd(GroupEndEntry<M> groupEnd)
  {
    xml.append(indents[groupEnd.getDepth() - 1])
       .append("</group>\n");
  }

  @Override
  public void protocolEnd() {
    xml.append("</protocol>\n");
  }

  @Override
  public String getResult() {
    return xml.toString();
  }

  private static String escape(String text)
  {
    return text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.info().message("Import started");

    ProtocolGroup<String> order = protocol.createGroup();
    order.setGroupMessage("Order \"1002\"");
    order.warn().message("Quantity < 1");

    protocol.info().message("Import finished");

    System.out.print(
        protocol.format(new XmlProtocolFormatter<>(), any()));
    // prints:
    // <protocol>
    //   <message level="INFO">Import started</message>
    //   <group level="WARN" title="Order &quot;1002&quot;">
    //     <message level="WARN">Quantity &lt; 1</message>
    //   </group>
    //   <message level="INFO">Import finished</message>
    // </protocol>
  }
}
```

The formatter writes no XML declaration and no attributes other than the level and the title, but the structure
shows the principle. Escaping is the formatter's responsibility, because message texts may contain any character.


## Positions Within a Level

Messages and group start entries report whether they are the first or the last entry at their level, through
`isFirst()` and `isLast()`. These flags help with separators and closing characters, for example commas between JSON
values or a different line prefix for the last entry of a tree. The flags take visibility and the matcher into account,
so they refer to the entries the formatter actually receives.

```java title="SentenceFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

// joins the root messages into a single sentence
public class SentenceFormatter<M> implements ProtocolFormatter<M,String>
{
  private MessageFormatter<M> messageFormatter;
  private StringBuilder text;

  @Override
  public void init(ProtocolFactory<M> factory, MessageMatcher matcher,
                   int estimatedGroupDepth)
  {
    messageFormatter = factory.getMessageFormatter();
    text = new StringBuilder();
  }

  @Override
  public void message(MessageEntry<M> message)
  {
    if (!message.isFirst())
      text.append(message.isLast() ? " and " : ", ");

    text.append(messageFormatter.formatMessage(message));

    if (message.isLast())
      text.append('.');
  }

  @Override
  public String getResult() {
    return text.toString();
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.warn().message("address missing");
    protocol.info().message("order read");
    protocol.warn().message("date in the past");
    protocol.error().message("order rejected");

    System.out.println(
        protocol.format(new SentenceFormatter<>(), isWarn()));
    // prints:
    // address missing, date in the past and order rejected.
  }
}
```

The informational message is excluded by the matcher, and the flags of the remaining messages reflect that: the
first warning is the first entry, and the error is the last one.


## Configured Formatters

A formatter that always selects the same messages implements `ConfiguredProtocolFormatter<M,R>` and returns its matcher
from `getMatcher(ProtocolFactory)`. Callers then format without a matcher. The factory argument allows the matcher to be
parsed from an expression, which requires the `protocol-message-matcher` module.

```java title="AuditCsvFormatter.java"
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFormatter
    .ConfiguredProtocolFormatter;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

// the CSV formatter from above, restricted to audit messages
public class AuditCsvFormatter<M>
    extends CsvProtocolFormatter<M>
    implements ConfiguredProtocolFormatter<M,String>
{
  @Override
  public MessageMatcher getMatcher(ProtocolFactory<M> factory) {
    return hasTag("audit");
  }
}
```

With this formatter, `protocol.format(new AuditCsvFormatter<>())` exports the audit messages, and
`new AuditCsvFormatter<String>().format(protocol)` does the same from the formatter's side.


## Extending AbstractTreeProtocolFormatter

`AbstractTreeProtocolFormatter<M>` implements the text tree of the
[Technical Formatter](technical-formatter.md). It handles the connectors, the indentation and the separator lines, and
leaves the text of each line to the protected method `format(GenericMessageWithLevel)`. The default implementation
returns the formatted message text, so a subclass without overrides produces a tree of plain message texts.

```java title="LevelTreeFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.Protocol.GenericMessageWithLevel;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.AbstractTreeProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;

// a tree with the level in front of each message
public class LevelTreeFormatter<M> extends AbstractTreeProtocolFormatter<M>
{
  @Override
  protected String format(GenericMessageWithLevel<M> message) {
    return "[" + message.getLevel() + "] " + super.format(message);
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.debug().message("File opened");
    protocol.info().message("Import started");
    protocol.warn().message("Order 1002 is incomplete");

    System.out.print(
        protocol.format(new LevelTreeFormatter<>(), isInfo()));
    // prints:
    // ■──[INFO] Import started
    // │
    // └──[WARN] Order 1002 is incomplete
  }
}
```

A subclass that overrides `init(...)` must call `super.init(...)`, because the base class resets its state there.


## Performance

Formatting is linear in the number of visible entries, plus the work of the message formatter for each text. The
callbacks of a formatter run once per entry, so expensive operations such as I/O or database lookups do not belong
there. A formatter that writes to a stream should collect its output and write it in `protocolEnd()` or after
`getResult()`, or write to a buffered stream.

A `StringBuilder` result grows as needed. For large protocols, an initial capacity avoids repeated copying, but the
gain is small compared to the cost of formatting the message texts.
