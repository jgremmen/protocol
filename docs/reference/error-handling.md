# Error Handling

The library reports errors with unchecked exceptions. Most of them signal programming errors, such as an empty tag
name or a matcher expression with a syntax error, and are best fixed rather than caught. A few depend on data or on
the runtime environment, such as a message key that is missing from a resource bundle. This page lists the exceptions,
the conditions under which they occur, and how to react to them.


## Exception Types

The library's own exceptions form a small hierarchy.

`ProtocolException` in package `de.sayayi.lib.protocol.exception` extends `RuntimeException`. It reports errors of the
library, such as an unknown message key or a duplicate group name.

`MessageMatcherException` extends `ProtocolException`. It reports errors related to matchers and tag selectors, for
example an expression that cannot be parsed because no parser is available.

`MessageMatcherParserException` in package `de.sayayi.lib.protocol.matcher.parser` extends `MessageMatcherException`.
The `protocol-message-matcher` module throws it for invalid expressions. Besides the message, it provides
`getErrorMessage()` with a short description and `getSyntaxError()` with the expression and a marker below the faulty
part.

Invalid arguments are reported with the standard exceptions. `NullPointerException` signals a `null` argument where
none is allowed, and `IllegalArgumentException` signals other invalid values.


## Exceptions by Operation

The following tables list the exceptions that each kind of operation can throw.


### Recording Messages

| Operation                              | Exception                  | Condition                                  |
|----------------------------------------|----------------------------|--------------------------------------------|
| `forTag(...)`, `forTags(...)`          | `IllegalArgumentException` | empty tag name                             |
| `with(...)`, `set(...)`                | `IllegalArgumentException` | empty parameter name                       |
| `message(...)`, `setGroupMessage(...)` | `ProtocolException`        | unknown key of a lookup processor          |
| `message(...)` with parser fallback    | `ProtocolException`        | neither a code nor a valid template        |
| `propagate(...).to(...)`               | `IllegalArgumentException` | empty or no target tag                     |
| `propagate(String)`                    | `MessageMatcherException`  | invalid expression, or no parser available |
| `get(String, Class)`                   | `IllegalArgumentException` | `void.class` or `Void.class` as type       |

An exception from `message(...)` leaves the protocol unchanged: no message is added. An exception from
`setGroupMessage(...)` leaves the previous header in place.


### Groups

| Operation                             | Exception                | Condition                  |
|---------------------------------------|--------------------------|----------------------------|
| `createGroup(String)`, `setName(...)` | `ProtocolException`      | name used by another group |
| `forEachGroupByRegex(...)`            | `ProtocolException`      | empty regular expression   |
| `forEachGroupByRegex(...)`            | `PatternSyntaxException` | invalid regular expression |

A rejected name leaves everything unchanged. `createGroup(String)` creates no group, and `setName(...)` keeps the old
name.


### Matchers

| Operation                     | Exception                       | Condition                     |
|-------------------------------|---------------------------------|-------------------------------|
| `between(Level, Level)`       | `IllegalArgumentException`      | lower bound above upper bound |
| `inGroupRegex(String)`        | `PatternSyntaxException`        | invalid regular expression    |
| `asTagSelector()`             | `MessageMatcherException`       | matcher is not tag based      |
| parsing an expression         | `MessageMatcherParserException` | invalid expression            |
| methods accepting expressions | `MessageMatcherException`       | no parser available           |


### Formatting

| Operation                        | Exception                          | Condition                          |
|----------------------------------|------------------------------------|------------------------------------|
| `format(...)`, `toStringTree()`  | exception of the message formatter | text and parameters do not fit     |
| `HtmlEncoder.getInstance()` [^1] | `IllegalStateException`            | no usable HTML encoder             |
| HTML formatting                  | `IllegalArgumentException`         | invalid CSS class name from a hook |
| `WithFontAwesome` constructors   | `IllegalArgumentException`         | invalid CSS icon class name        |
| any operation on a protocol      | `ConcurrentModificationException`  | unsupported concurrent use [^2]    |

[^1]: Also the no-argument constructors of `HtmlProtocolFormatter` and `HtmlProtocolFormatter.WithFontAwesome`.

[^2]: The library does not detect concurrent use reliably. The exception may occur, but data can also be corrupted
silently. The [Thread Safety](thread-safety.md) page describes what is allowed.


## Exceptions While Formatting

Messages are formatted only when the protocol is formatted. An error in a message text therefore surfaces late, often
far from the code that added the message. `MessageFormat` throws an `IllegalArgumentException` for an invalid pattern,
and `String.format` throws an `IllegalFormatException` for a conversion that does not fit its argument. The exception
propagates out of `format(...)` and aborts the whole output, not just the faulty message.

Message texts are part of the application, so such errors are best found by tests that format every message once. For
protocols that must be formatted in any case, for example an error report, a message formatter that falls back to the
unformatted text keeps a single faulty message from breaking the output.

```java title="SafeFormatting.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter
    .JavaMessageFormatFormatter;

public class SafeFormatting
{
  // formats with the delegate, or returns the raw text on failure
  static <M> MessageFormatter<M> fallingBack(
      MessageFormatter<M> delegate)
  {
    return message -> {
      try {
        return delegate.formatMessage(message);
      } catch(RuntimeException ex) {
        return message.getMessage() + " [not formatted: "
            + ex.getMessage() + "]";
      }
    };
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = new StringProtocolFactory(
        fallingBack(JavaMessageFormatFormatter.INSTANCE))
        .createProtocol();

    protocol.info().message("Order {0} imported").with("0", "1002");
    protocol.warn().message("Order {0 is invalid").with("0", "1003");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 imported  {level=INFO,tags=[default]}
    // │
    // └──Order {0 is invalid [not formatted: Unmatched braces in the
    //      pattern.]  {level=WARN,tags=[default]}
    // (the last line is wrapped here)
  }
}
```


## Unknown Message Keys

Lookup processors throw a `ProtocolException` for keys they do not know. Usually, the keys are constants in the code,
and a missing key is a programming error that a test should detect. When keys are computed from data, for example from
an error code returned by another system, the calling code can catch the exception and record a generic message
instead.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter
    .JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.MapMessageProcessor;

import java.util.Locale;
import java.util.Map;

Protocol<String> protocol = new GenericProtocolFactory<>(
    new MapMessageProcessor<>(Map.of(
        "carrier.E17", "Carrier rejected the address",
        "carrier.unknown", "Carrier reported error {0}")),
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

String errorCode = "E99";  // returned by the carrier's system

try {
  protocol.warn().message("carrier." + errorCode);
} catch(ProtocolException ex) {
  protocol.warn().message("carrier.unknown").with("0", errorCode);
}

String tree = protocol.toStringTree();
// ■──Carrier reported error E99  {level=WARN,tags=[default]}
```


## Missing Optional Modules

Two errors are caused by the runtime environment rather than by the code. Methods that accept matcher expressions
throw a `MessageMatcherException` with the message "parseMessageMatcher not supported" or "parseTagSelector not
supported" if the `protocol-message-matcher` module is not available. `HtmlEncoder.getInstance()` and the no-argument
constructors of the HTML formatters throw an `IllegalStateException` if no HTML escaping library is found.
[The Message Matcher](../configuration/protocol-factory.md#the-message-matcher) describes how a factory finds the
parser, and [Transitive Dependencies](../getting-started/installation.md#transitive-dependencies) lists the supported
HTML escaping libraries.
