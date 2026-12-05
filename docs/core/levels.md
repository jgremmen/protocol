# Levels

Every message carries a level that states how severe it is. A failed order is more severe than a missing optional
field, and a missing optional field is more severe than the note that an order was read. Levels are the most common
criterion for selecting messages: a user interface may show warnings and errors only, while a diagnostic dump shows
everything.


## The Level Interface

`Level` is an interface with a single method, `severity()`, which returns an `int`. A higher number means a more severe
level. The library compares levels only by their severity, so any implementation of `Level` can be used wherever the
API expects one. Because `Level` has a single abstract method, a lambda expression is a valid level as well.

```java
import de.sayayi.lib.protocol.Level;

// a level between INFO (200) and WARN (300)
Level notice = () -> 250;

int severity = notice.severity();
// severity == 250
```


## Predefined Levels

The enum `Level.Shared` defines six levels.

| Constant  | Severity            |
|-----------|---------------------|
| `LOWEST`  | `Integer.MIN_VALUE` |
| `DEBUG`   | 100                 |
| `INFO`    | 200                 |
| `WARN`    | 300                 |
| `ERROR`   | 400                 |
| `HIGHEST` | `Integer.MAX_VALUE` |

`DEBUG`, `INFO`, `WARN` and `ERROR` follow the usual log levels and are the levels for messages. `LOWEST` and `HIGHEST`
mark the ends of the severity range. They are meant as boundaries rather than as levels of messages: `HIGHEST` is the
default level limit of a group, which means that no limit applies, and `LOWEST` is the level of a group header without
visible messages.

The gaps between the predefined severities leave room for custom levels. A level with severity 250 is more severe
than `INFO` and less severe than `WARN`.


## Levels on Protocol

`Protocol` has a builder method for each of the four message levels. `add(Level)` accepts any level, including the
predefined ones.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

// both calls add a message with level DEBUG
protocol.debug().message("Order 1002 read from file");
protocol.add(Level.Shared.DEBUG).message("Order 1002 read from file");

// a custom level
Level notice = () -> 250;
protocol.add(notice).message("Order 1002 uses an old tariff");

String tree = protocol.toStringTree();
// ■──Order 1002 read from file  {level=DEBUG,tags=[default]}
// │
// ├──Order 1002 read from file  {level=DEBUG,tags=[default]}
// │
// └──Order 1002 uses an old tariff  {level=…$$Lambda…,tags=[default]}
```

The last line shows that a lambda has no readable name: formatters that print the level call its `toString()` method.
Custom levels that appear in output should therefore be implemented as an enum or a class with a meaningful
`toString()`. The [User-Defined Levels](../configuration/user-defined-levels.md) page shows how to define such levels
and how to use them in matcher expressions.


## Comparing Levels

`Level` provides static methods that compare two levels by severity. The class of the levels is irrelevant, so a
predefined level and a lambda with the same severity are equal.

`compare(l1, l2)` returns a negative number, zero or a positive number if `l1` is less severe than, as severe as or more
severe than `l2`. `equals(l1, l2)` returns `true` if both levels have the same severity. `max(l1, l2)` and
`min(l1, l2)` return the more severe or the less severe level; if both have the same severity, they return `l1`.

```java
import de.sayayi.lib.protocol.Level;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;

Level notice = () -> 250;

int order = Level.compare(INFO, notice);
// order < 0: INFO is less severe than notice

boolean sameSeverity = Level.equals(INFO, () -> 200);
// sameSeverity == true

Level higher = Level.max(notice, WARN);
// higher == WARN

Level lower = Level.min(notice, WARN);
// lower == notice
```

`Level.equals(Level, Level)` is a static method and must be called with the class name. A plain `equals(...)` call
inside a class refers to `Object.equals(Object)` instead.


## Sorting Levels

The comparators `Level.SORT_ASCENDING` and `Level.SORT_DESCENDING` order levels by severity. They are useful for
sorted collections, for example a `TreeMap` that maps levels to display properties.

```java
import de.sayayi.lib.protocol.Level;

import java.util.ArrayList;
import java.util.List;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.WARN;

List<Level> levels = new ArrayList<>(List.of(ERROR, DEBUG, WARN));

levels.sort(Level.SORT_ASCENDING);
// levels == [DEBUG, WARN, ERROR]

levels.sort(Level.SORT_DESCENDING);
// levels == [ERROR, WARN, DEBUG]
```


## Selecting Messages by Level

Matchers select messages for querying and formatting. The level matchers of `MessageMatchers` use "at least"
semantics: `isWarn()` matches every message whose level is `WARN` or more severe, including errors and custom levels
above 300. `is(Level)` does the same for any level. `between(Level, Level)` matches a closed range of severities and is
the way to select a single level or a band of levels.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

Level notice = () -> 250;

protocol.debug().message("Order 1002 read from file");
protocol.info().message("Order 1002 imported");
protocol.add(notice).message("Order 1002 uses an old tariff");
protocol.warn().message("Order 1003 has no delivery address");
protocol.error().message("Order 1004 could not be saved");

int warnOrAbove = protocol.getVisibleEntryCount(isWarn());
// warnOrAbove == 2: the warning and the error

int noticeOrAbove = protocol.getVisibleEntryCount(is(notice));
// noticeOrAbove == 3: notice, warning and error

int infoToWarn = protocol.getVisibleEntryCount(between(INFO, WARN));
// infoToWarn == 3: info, notice and warning
```

The lower bound of `between(...)` must not be more severe than the upper bound. A reversed range is rejected with an
`IllegalArgumentException`.

Matchers compare the effective level of a message. For a message inside a group with a level limit, the effective
level is the less severe of the message level and the limit. The [Groups](groups.md#level-limits) page explains level
limits, and the [Property Matchers](../matcher/programmatic-matchers/property-matchers.md#level-matchers) page
describes the level matchers in detail.
