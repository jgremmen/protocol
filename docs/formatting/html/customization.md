# Customization

The default output of `HtmlProtocolFormatter` uses a fixed set of CSS classes. Applications often need to fit the
output into an existing design: their CSS framework has its own classes for severities, a widget needs a class on the
outer element, or each message should show its creation time. The formatter supports this through protected methods
that subclasses override, without changing the list structure.


## Level Classes

`levelToHtmlClass(Level)` determines the level class of an `<li>`. The default is `level-` followed by the level's
name in lowercase, such as `level-warn`, converted independently of the default locale. The name is the result of
`toString()`. For levels whose class does not override `toString()`, such as lambdas, and for names that are not
valid class names, the severity is used instead, such as `level-250`.

Overriding the method maps levels to other class names. The returned value is used as the complete class name, and
`null` omits the class.

```java title="BootstrapHtmlFormatter.java"
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.formatter.html.HtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter;

// maps levels to the alert classes of a CSS framework
public class BootstrapHtmlFormatter<M> extends HtmlProtocolFormatter<M>
{
  public BootstrapHtmlFormatter(HtmlEncoder encoder) {
    super(encoder);
  }

  @Override
  protected String levelToHtmlClass(Level level)
  {
    if (Level.compare(level, Level.Shared.ERROR) >= 0)
      return "text-danger";
    if (Level.compare(level, Level.Shared.WARN) >= 0)
      return "text-warning";

    return "text-body";
  }
}
```


## Customization Hooks

Subclasses can add CSS classes and HTML fragments at defined places without changing the list structure. All hooks
are protected methods with defaults that add nothing.

The class hooks return one additional class name, or `null` for none. `protocolStartDivClass()` and
`protocolStartUlClass()` add a class to the outer `<div>` and the top-level `<ul>`. `messageLiClass(MessageEntry)` and
`messageSpanClass(MessageEntry)` add a class to a message's `<li>` and `<span>`.
`groupHeaderLiClass(GenericMessageWithLevel)` and `groupHeaderLiSpanClass(GenericMessageWithLevel)` do the same for a
group header, and `groupStartUlClass(GroupStartEntry)` adds a class to the nested `<ul>` of a group.

Class names are written into the `class` attribute without escaping. They are therefore restricted to ASCII letters,
digits, `_` and `-`. A name with any other character is rejected with an `IllegalArgumentException` while formatting,
so a class name cannot break out of the attribute.

The HTML hooks return a fragment that is inserted before or after the text span. `messagePrefixHtml(MessageEntry)` and
`messageSuffixHtml(MessageEntry)` apply to messages, `groupHeaderPrefixHtml(GenericMessageWithLevel)` and
`groupHeaderSuffixHtml(GenericMessageWithLevel)` to group headers. Their default is the empty string.

/// danger | HTML fragments are not escaped
The prefix and suffix hooks insert their return value unchanged. Values derived from message parameters, tags or
other data that may come from users must be escaped, for example with the formatter's `encoder` field. Without
escaping, such values allow cross-site scripting.
///

```java title="TimedHtmlFormatter.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.html.GuavaHtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter;

import java.time.Instant;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

// marks the last message and shows the creation time and the
// (escaped) order number of each message
public class TimedHtmlFormatter extends HtmlProtocolFormatter<String>
{
  public TimedHtmlFormatter() {
    super(new GuavaHtmlEncoder());
  }

  @Override
  protected String messageLiClass(MessageEntry<String> message) {
    return message.isLast() ? "last" : null;
  }

  @Override
  protected String messagePrefixHtml(MessageEntry<String> message)
  {
    return "<time>" + Instant.ofEpochMilli(message.getTimeMillis())
        + "</time> ";
  }

  @Override
  protected String messageSuffixHtml(MessageEntry<String> message)
  {
    Object order = message.getParameterValues().get("order");
    return order == null ? ""
        : " <small>" + encoder.encodeHtml(order.toString())
          + "</small>";
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.warn().message("Address missing").with("order", "<1002>");

    System.out.print(protocol.format(new TimedHtmlFormatter(), any()));
    // prints:
    // <div class="protocol">
    //   <ul class="depth-0">
    //     <li class="level-warn last">
    //       <time>2026-12-01T20:05:48.919Z</time>
    //       <span class="message">Address missing</span>
    //       <small>&lt;1002&gt;</small></li>
    //   </ul>
    // </div>
    // (the list item is a single line; it is wrapped here)
  }
}
```

The protected method `messageToHtml(GenericMessageWithLevel)` produces the escaped text of messages and group headers.
Overriding it changes the text itself, for example to render Markdown; the override is then responsible for escaping.

A subclass that needs state of its own for each formatting run initializes it in an override of `init(...)`. Such an
override must call `super.init(...)`, which clears the output of the previous run and obtains the message formatter of
the factory.
