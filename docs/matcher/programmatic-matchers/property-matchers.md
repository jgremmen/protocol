# Property Matchers

The matchers on this page test properties of a message: its level, its tags, its parameters, its exception and its
message id.


## Level Matchers

`isDebug()`, `isInfo()`, `isWarn()` and `isError()` match messages whose effective level is at least as severe as the
named level. `isWarn()` therefore matches warnings and errors, and `isDebug()` matches every message with a predefined
level. `is(Level)` does the same for any level, including custom ones.

`between(Level, Level)` matches effective levels within a closed range. It is the way to select a single level or a
band of levels. The lower bound must not be more severe than the upper bound; otherwise an `IllegalArgumentException`
is thrown.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.between;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

Level notice = () -> 250;

protocol.info().message("Order 1002 imported");
protocol.add(notice).message("Order 1002 uses an old tariff");
protocol.warn().message("Order 1003 has no delivery address");
protocol.error().message("Order 1004 could not be saved");

int warnOrAbove = protocol.getVisibleEntryCount(isWarn());
// warnOrAbove == 2: the warning and the error

int noticeOrAbove = protocol.getVisibleEntryCount(is(notice));
// noticeOrAbove == 3

int infoOnly = protocol.getVisibleEntryCount(between(INFO, INFO));
// infoOnly == 1
```


## Tag Matchers

`hasTag(String)` matches messages with the given tag. `hasAnyOf(...)` matches messages with at least one of the given
tags, `hasAllOf(...)` messages with all of them, and `hasNoneOf(...)` messages with none of them. The three set
matchers accept a varargs array or a `Collection<String>`.

```java
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAllOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAnyOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasNoneOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

Junction audit = hasTag("audit");
// messages tagged "audit"

Junction staff = hasAnyOf("ops", "support");
// messages tagged "ops", "support" or both

Junction incident = hasAllOf("ui", "ops");
// messages tagged both "ui" and "ops"

Junction external = hasNoneOf("internal", "debug-trace");
// messages with neither tag
```

Because every message carries the tag `default`, `hasTag("default")` and `hasAnyOf(...)` with `default` among the
tags return `any()`. An empty tag name or an empty set of tags cannot match: `hasTag("")`, `hasAnyOf()` and
`hasAllOf()` return `none()`, and `hasNoneOf()` returns `any()`.

Tag matchers, their combinations and their negations are tag selectors, which
[Tag Selector Conversion](tag-selector-conversion.md) explains.


## Parameter Matchers

`hasParam(String)` matches messages that see a parameter with the given name, whatever its value, `null` included.
`hasParamValue(String)` additionally requires a value other than `null`. `hasParamValue(String, Object)` requires a
value equal to the given one; with `null` as the expected value, it matches parameters that are present and set to
`null`. Parameters inherited from the protocol and its groups count as well. An empty parameter name returns `none()`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasParam;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasParamValue;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol
    .warn()
    .message("Order is incomplete")
    .with("order", "1002")
    .with("customer", null);

boolean withCustomer = protocol.matches(hasParam("customer"));
// withCustomer == true: the parameter exists

boolean customerKnown = protocol.matches(hasParamValue("customer"));
// customerKnown == false: its value is null

boolean order1002 = protocol.matches(hasParamValue("order", "1002"));
// order1002 == true
```

Comparing parameter values is only possible programmatically. The expression language supports `has-param(...)` and
`has-param-value(...)` without a value.


## Exception Matchers

`hasThrowable()` matches messages with an exception. `hasThrowable(Class)` matches messages whose exception is an
instance of the given class, so subclasses match as well. `hasThrowable(Throwable.class)` is the same as
`hasThrowable()`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.io.FileNotFoundException;
import java.io.IOException;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasThrowable;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol
    .error(new FileNotFoundException("orders.csv"))
    .message("Import file not found");

boolean io = protocol.matches(hasThrowable(IOException.class));
// io == true: FileNotFoundException is an IOException

boolean state =
    protocol.matches(hasThrowable(IllegalStateException.class));
// state == false
```


## Message Id Matcher

`hasMessage(String)` matches messages with the given message id. What the id is depends on the
[message processor](../../configuration/processor/index.md): the message text for `StringMessageProcessor`, the key for
resource bundle, map and properties processors, and the message code for the message-format integration. With keys
or codes, the matcher finds a known message regardless of the language it is displayed in. An empty id returns
`none()`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasMessage;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol
    .warn()
    .message("Order {0} has no delivery address")
    .with("0", "1002");

boolean found = protocol.matches(
    hasMessage("Order {0} has no delivery address"));
// found == true: the id is the text before formatting
```
