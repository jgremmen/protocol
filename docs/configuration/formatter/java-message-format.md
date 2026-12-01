# JavaMessageFormatFormatter

`JavaMessageFormatFormatter` formats messages with `java.text.MessageFormat`. The message text is a `MessageFormat`
pattern with placeholders such as `{0}`, `{1,number,#.##}` or `{2,date,short}`. It is the formatter of
`StringProtocolFactory.createJavaMessageFormatFactory()`.

Placeholders refer to arguments by index. The formatter builds the arguments from the parameters named `"0"` to
`"31"`: the parameter `"0"` fills `{0}`, the parameter `"1"` fills `{1}`, and so on. Parameters with other names are
ignored, and a missing index is formatted as `null`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;

import java.util.Locale;

Protocol<String> protocol = new StringProtocolFactory(
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

protocol
    .info()
    .message("Order {0} has {1,number,integer} line items, "
        + "total {2,number,currency}")
    .with("0", "1002")
    .with("1", 3)
    .with("2", 149.5);

String tree = protocol.toStringTree();
// ■──Order 1002 has 3 line items, total $149.50
//      {level=INFO,tags=[default]}
// (a single line; wrapped here)
```

`JavaMessageFormatFormatter.INSTANCE` uses the default locale of the JVM when the class is loaded. The constructor
`JavaMessageFormatFormatter(Locale)` creates a formatter for a fixed locale, which affects numbers, currencies and
dates.


## Pitfalls

`MessageFormat` gives two characters a special meaning, and both cause surprises in messages written as plain text.

A single quote starts quoted text, in which placeholders are not replaced. An apostrophe in a word such as "can't"
therefore disappears, and the text up to the next quote loses its placeholders. A literal single quote is written as
two single quotes.

A number without a format style, such as `{0}` with an `Integer`, is formatted with grouping separators. An order
number 1002 becomes "1,002". Identifiers that are numbers are best passed as strings, or written as `{0,number,#}`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter
    .JavaMessageFormatFormatter;

import java.util.Locale;

Protocol<String> protocol = new StringProtocolFactory(
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

protocol.warn().message("Order {0} can't be shipped").with("0", "1002");
protocol.warn().message("Order {0} can''t be shipped").with("0", "1002");
protocol.warn().message("Order {0} is too large").with("0", 1002);

String tree = protocol.toStringTree();
// ■──Order 1002 cant be shipped  {level=WARN,tags=[default]}
// │
// ├──Order 1002 can't be shipped  {level=WARN,tags=[default]}
// │
// └──Order 1,002 is too large  {level=WARN,tags=[default]}
```

An invalid pattern, such as an unclosed brace, is not detected when the message is added. It throws an
`IllegalArgumentException` when the protocol is formatted.


## Pattern Cache

Parsing a pattern is more expensive than formatting it, so each formatter instance keeps up to 256 parsed patterns.
When the cache is full, the pattern that was added first is removed. Frequently used messages are therefore parsed
once, while protocols with many different texts cannot make the cache grow without limit.

/// tip | Constant patterns
Message texts built by concatenation, such as `"File " + name + " not found"`, produce a new pattern for every value.
They are parsed again for each message and displace the cached patterns of other messages. A constant pattern with a
parameter, such as `"File {0} not found"`, is parsed once.
///

/// danger | Untrusted input in patterns
The message text is used as a pattern, so text from external sources must never be concatenated into it. A value
containing braces or quotes changes the meaning of the pattern and can make formatting fail. Such values belong in
parameters, which `MessageFormat` inserts literally.
///

The formatter is thread safe and can be shared. Lookups in the cache do not lock, so many threads can format with the
same instance at the same time without waiting for each other.
