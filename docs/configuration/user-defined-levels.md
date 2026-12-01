# User-Defined Levels

The predefined levels `DEBUG`, `INFO`, `WARN` and `ERROR` match common log levels. Some domains distinguish more
grades. An order import may want a `NOTICE` level for facts that are worth showing to a clerk but are not warnings,
such as an order that uses an outdated tariff, and a `CRITICAL` level for failures that stop the whole import. Because
`Level` is an interface whose only abstract method is `severity()`, such levels can be added without changing the
library.


## Defining Levels

A lambda such as `() -> 250` is a valid level, but it has no name: formatters print the level's `toString()`, which
for a lambda is a generated class name. An enum that implements `Level` provides names, a fixed set of instances and
switch support, which makes it the recommended way to define levels.

```java title="OrderLevel.java"
import de.sayayi.lib.protocol.Level;

// additional levels of the order import
public enum OrderLevel implements Level
{
  NOTICE(250),
  CRITICAL(500);

  private final int severity;

  OrderLevel(int severity) {
    this.severity = severity;
  }

  @Override
  public int severity() {
    return severity;
  }
}
```

The severities are chosen relative to the predefined levels: `NOTICE` lies between `INFO` (200) and `WARN` (300), and
`CRITICAL` is above `ERROR` (400). An application that needs a level below `DEBUG` (100), such as `TRACE`, uses a
severity between 1 and 99. Values from the gaps keep the order with the predefined levels intact, and enough room
remains for later additions. The extreme values `Integer.MIN_VALUE` and `Integer.MAX_VALUE` belong to `LOWEST` and
`HIGHEST` and should not be reused.


## Using the Levels

User-defined levels are used with `add(Level)`. Everything else treats them like the predefined levels, because the
library compares levels only by severity. Matchers such as `isWarn()`, `is(Level)` and `between(Level, Level)`, level
limits of groups and the header level of groups all work with them.

```java title="OrderLevelExample.java"
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;

public class OrderLevelExample
{
  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol
        .add(OrderLevel.NOTICE)
        .message("Order 1002 uses an old tariff");
    protocol.add(OrderLevel.CRITICAL).message("Database is unavailable");

    // a check whose findings must not exceed NOTICE
    ProtocolGroup<String> check = protocol.createGroup();
    check
        .setGroupMessage("Plausibility check")
        .setLevelLimit(OrderLevel.NOTICE);
    check.error().message("Unit price differs from the catalog");

    System.out.println(protocol.matches(isError()));
    // prints: true, because CRITICAL is more severe than ERROR

    System.out.println(protocol.getVisibleEntryCount(
        between(OrderLevel.NOTICE, Level.Shared.WARN)));
    // prints: 3: the notice, the group header and the capped error

    System.out.println(protocol.getVisibleEntryCount(
        is(OrderLevel.CRITICAL)));
    // prints: 1

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Order 1002 uses an old tariff  {level=NOTICE,tags=[default]}
    // │
    // ├──Database is unavailable  {level=CRITICAL,tags=[default]}
    // │
    // └──Plausibility check  {level=NOTICE}
    //    │
    //    └──Unit price differs from the catalog
    //         {level=NOTICE,tags=[default]}
    // (the last line is wrapped here)
  }
}
```


## Levels in Output

The protocol formatters derive the displayed name of a level from its `toString()` method, which for an enum constant
is its name. The [Technical Formatter](../formatting/technical-formatter.md) prints the name unchanged, as shown above.
The [JSON Formatter](../formatting/json-formatter.md#levels) writes it in lowercase, for example `"notice"`, and adds
the severity in `level-severity`. The [HTML Formatter](../formatting/html/customization.md#level-classes) uses it for
the class `level-notice`. A level without its own `toString()`, such as a lambda, is represented by its severity in
JSON and HTML instead. The technical formatter, and therefore `toStringTree()`, has no such fallback and prints the
result of `Object.toString()`: the generated class name of the lambda followed by its identity hash code.

The Font Awesome variant of the HTML formatter chooses icons by severity. A `NOTICE` message receives the icon of the
most severe map entry not above 250, which is the `INFO` icon in the predefined maps.


## Levels in Expressions

The expression language knows the four level keywords and the names of `Level.Shared`. Names of user-defined levels in
`level(...)` and `between(...)` require a level resolver, a function from name to level. For an enum, the resolver can
be built from `valueOf`.

```java
import de.sayayi.lib.protocol.matcher.parser.MessageMatcherParser;

// accepts level(notice), level(NOTICE), between(notice, critical), ...
MessageMatcherParser parser = new MessageMatcherParser(
    null, name -> OrderLevel.valueOf(name.toUpperCase()));

String matcher = parser.parseMessageMatcher("level(notice)").toString();
// matcher == "level(NOTICE)"
```

`valueOf` throws an exception for unknown names, which the parser handles: it then tries the names of `Level.Shared`
and reports a syntax error with the resolver's exception as cause if they do not match either. The
[Level Resolver](../matcher/expression-language/level-resolver.md) page shows how to install the parser on a
factory.


## Comparing Levels

Two levels with the same severity are equivalent for the library, even if they are different objects or have
different names. Application code should therefore compare levels with `Level.compare(...)` and `Level.equals(...)`,
not with `==` or the `equals(Object)` method of the level objects. A message added with a level that is equivalent to
`WARN`, for example, is matched by `between(WARN, WARN)`.
