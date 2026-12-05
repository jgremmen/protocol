# Expression Language

Matchers built in code are fixed when the application is compiled. Some selections should be configurable instead:
which messages a report includes, which audience a notification goes to, or which tags a propagation rule adds. The
expression language describes matchers and tag selectors as text, such as `"warn and tag(ops)"`. A parser turns the
text into the same `MessageMatcher` and `TagSelector` objects that the
[programmatic API](../programmatic-matchers/index.md) creates.

The parser is part of the `protocol-message-matcher` module. When the module is on the class path or module path,
factories find it through the `ServiceLoader` mechanism, and all methods that accept expressions work without further
configuration. Without the module, these methods throw a `MessageMatcherException`.

The [Matchers and Tag Selectors](expressions.md) page describes the atoms and operators of expressions. The
[Lexical Rules](lexical-rules.md) page covers identifiers, strings and whitespace, and the
[Level Resolver](level-resolver.md) page shows how expressions refer to user-defined levels. The complete grammar,
operator precedence and an overview of all atoms are listed in the
[Expression Grammar](../../reference/expression-grammar.md) reference.


## Parsing Entry Points

Every `ProtocolFactory` is a `ProtocolMessageMatcher` with two parsing methods. `parseMessageMatcher(String)` parses a
message matcher, and `parseTagSelector(String)` parses a tag selector. Several methods of `Protocol` accept an
expression and parse it with the factory of the protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

StringProtocolFactory factory =
    StringProtocolFactory.createPlainTextFactory();
Protocol<String> protocol = factory.createProtocol();

MessageMatcher matcher =
    factory.parseMessageMatcher("error and throwable");
// the same matcher as isError().and(hasThrowable())

TagSelector selector = factory.parseTagSelector("any-of(ui, ops)");
// the same selector as hasAnyOf("ui", "ops").asTagSelector()

// methods of Protocol that accept expressions
protocol.propagate("validation").to("ui");
protocol.warn().forTag("validation").message("Order 1002 is incomplete");

boolean userWarnings = protocol.matches("warn and tag(ui)");
// userWarnings == true

String json = protocol.format(new JsonProtocolFormatter<>(), "ui");
// the warning as JSON
```

An expression is parsed on every call. When the same expression is used repeatedly, parsing it once and keeping the
matcher saves the parsing effort. Parsed matchers are immutable and can be shared.

`MessageMatcherParser.INSTANCE` in package `de.sayayi.lib.protocol.matcher.parser` can also be used directly, without
a factory. A parser instance of its own is only necessary for a level resolver or for a class loader that resolves the
class names of `throwable(...)`. The [Level Resolver](level-resolver.md) page describes both.


## Errors

An invalid expression is rejected with a `MessageMatcherParserException`, a subclass of `MessageMatcherException`.
`getErrorMessage()` returns a short description of the problem. `getMessage()` adds the expression with a marker
below the faulty part, and `getSyntaxError()` returns only that marked expression.

```java
import de.sayayi.lib.protocol.matcher.parser.MessageMatcherParserException;

String error = "";
String marked = "";
try {
  factory.parseMessageMatcher("warn and tag(ops");
} catch(MessageMatcherParserException ex) {
  error = ex.getErrorMessage();
  marked = ex.getSyntaxError();
}
// error == "missing ')' at <EOF>"
// marked contains the expression and a marker line:
// > warn and tag(ops
// >                 ^
```

Besides syntax errors, the parser reports these problems in the same way: an unknown level name, a reversed range in
`between(...)`, a class in `throwable(...)` that cannot be found or is not a throwable, and an invalid regular
expression in `in-group-regex(...)`. For the regular expression, the cause of the exception is the
`PatternSyntaxException`.

If no parser is available because the `protocol-message-matcher` module is missing, the parsing methods throw a
`MessageMatcherException` instead. The [Error Handling](../../reference/error-handling.md) page lists all exceptions
of the library.
