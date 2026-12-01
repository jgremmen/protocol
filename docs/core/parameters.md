# Parameters

Messages often contain values that differ from one call to the next: an order number, a count, a file name. These
values could be concatenated into the message text, but then the text is different for every order. Such messages
cannot be translated, cannot be recognized by their id, and their values cannot be formatted for a locale. Parameters
keep the values apart from the text. The message text contains placeholders, the values are attached as named
parameters, and the factory's message formatter combines both when the protocol is formatted.

There are two kinds of parameters. Protocol parameters are set on a protocol or group and are visible to all its
messages. Message parameters belong to a single message.


## Message Parameters

`message(...)` returns a `MessageParameterBuilder`. Its `with(String, Object)` method attaches a parameter to the
message, and overloads for `boolean`, `int`, `long`, `float` and `double` accept primitive values. `with(Map)` attaches
all entries of a `Map<String,Object>`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.util.Map;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol
    .info()
    .message("Imported {0} orders from {1}")
    .with("0", 48)
    .with("1", "orders.csv");

Map<String,Object> values = Map.of("0", "1002", "1", "jdoe");
protocol
    .warn()
    .message("Order {0} was changed by {1}")
    .with(values);

String tree = protocol.toStringTree();
// ■──Imported 48 orders from orders.csv  {level=INFO,tags=[default]}
// │
// └──Order 1002 was changed by jdoe  {level=WARN,tags=[default]}
```

If the same parameter is set more than once, the last value replaces the earlier ones. A parameter name must not be
empty; an empty name is rejected with an `IllegalArgumentException`.


## Protocol Parameters

A protocol or group carries parameters of its own, set with `set(String, Object)` and its overloads for primitive
values. They describe the context of an operation: the import file, the user who started it, the tenant. Every
message of the protocol, and every message in its groups, sees these parameters as if they had been attached to the
message.

`set(...)` returns the protocol, so several calls can be chained. `get(String)` returns the value of a parameter or
`null`, and `get(String, Class)` returns it only if it is an instance of the given class. A primitive class such as
`int.class` stands for its wrapper class.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol
    .set("file", "orders.csv")
    .set("retries", 3);

Object file = protocol.get("file");
// file == "orders.csv"

Integer retries = protocol.get("retries", int.class);
// retries == 3

String wrongType = protocol.get("retries", String.class);
// wrongType == null: the value is not a String

// "{1}" is not attached to the message; it comes from the protocol
protocol
    .set("1", "orders.csv")
    .error()
    .message("Order {0} in file {1} is invalid")
    .with("0", "1002");

String tree = protocol.toStringTree();
// ■──Order 1002 in file orders.csv is invalid
//      {level=ERROR,tags=[default]}
```

The type argument `void.class` and `Void.class` are rejected with an `IllegalArgumentException`, because no value can
have such a type.


### Inheritance

A group sees the parameters of its parent, and the parent sees those of its own parent. Looking up a parameter checks
the message first, then the group the message was added to, and then each enclosing group up to the root protocol.
The first value found wins. A group can therefore override a parameter for its own messages without affecting the
rest of the protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol.set("0", "EUR");

ProtocolGroup<String> order = protocol.createGroup();
order.set("0", "USD");
order.setGroupMessage("Order 1002");
order.info().message("Prices are in {0}");

protocol.info().message("Prices are in {0}");

String inherited = order.get("0", String.class);
// inherited == "USD": the group's own value

String unchanged = protocol.get("0", String.class);
// unchanged == "EUR": setting it on the group did not change it

String tree = protocol.toStringTree();
// ■──Order 1002  {level=INFO}
// │  │
// │  └──Prices are in USD  {level=INFO,tags=[default]}
// │
// └──Prices are in EUR  {level=INFO,tags=[default]}
```

A message parameter overrides a protocol parameter with the same name in the same way.


### Values Are Resolved When Formatting

A message does not copy the protocol parameters when it is added. It keeps a reference to its protocol and looks the
values up when the protocol is formatted. A protocol parameter that is set or changed after a message was added is
therefore visible to that message. This allows a context value that is only known at the end of an operation, such as
the total number of orders, to be used in messages that were added earlier.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol.info().message("Import of {0} orders started");

// known only after all orders have been read
protocol.set("0", 50);

String tree = protocol.toStringTree();
// ■──Import of 50 orders started  {level=INFO,tags=[default]}
```


## Value Types

Parameters accept any object, including `null`. How a value is rendered depends on the message formatter of the
factory. `JavaMessageFormatFormatter` passes the values to `java.text.MessageFormat`, which formats numbers and dates
according to the locale and the format style of the placeholder. `JavaStringFormatFormatter` uses `String.format`,
where the conversion of the placeholder decides. The message-format library's `MessageFormatFormatter` has its own
type system with configurable formatters.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter
    .JavaMessageFormatFormatter;

import java.util.Locale;

// a formatter with a fixed locale makes the output predictable
Protocol<String> protocol = new StringProtocolFactory(
    new JavaMessageFormatFormatter(Locale.US))
    .createProtocol();

protocol
    .info()
    .message("Order total {0,number,#,##0.00} for {1} items")
    .with("0", 1234.5)
    .with("1", 3);

protocol
    .info()
    .message("Order number {0} and {1,number,#}")
    .with("0", 1002)
    .with("1", 1002);

String tree = protocol.toStringTree();
// ■──Order total 1,234.50 for 3 items  {level=INFO,tags=[default]}
// │
// └──Order number 1,002 and 1002  {level=INFO,tags=[default]}
```

The second message shows a common surprise: `MessageFormat` formats a plain number placeholder with grouping
separators, so the order number 1002 appears as "1,002". Identifiers that happen to be numbers are best passed as
strings, or formatted with a pattern such as `{1,number,#}`.


## Parameters of Indexed Formatters

`JavaMessageFormatFormatter` and `JavaStringFormatFormatter` refer to parameters by position, while the protocol stores
them by name. These formatters therefore use the names `"0"` to `"31"` as positions. Parameters with other names, and
numbers above 31, are ignored by these formatters. A position without a parameter is passed as `null`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol
    .set("user", "jdoe")
    .info()
    .message("{0} / {1} / {2}")
    .with("0", "A")
    .with("2", "C");

String tree = protocol.toStringTree();
// ■──A / null / C  {level=INFO,tags=[default]}
```

The message-format library's formatter uses the names directly. Its message templates refer to parameters by name,
so descriptive names such as `"order"` or `"count"` are the norm there.


## Parameter Names

A parameter name must not be empty. Beyond that, the library enforces no rule, but names that match the regular
expression `\p{Alnum}\p{Graph}*` are recommended: a letter or digit, followed by visible characters without spaces.
Message templates and matchers can refer to such names without quoting problems.

Matchers can select messages by parameter. `hasParam("order")` matches messages that see a parameter `order`, whether
attached to the message or inherited from the protocol. The
[Property Matchers](../matcher/programmatic-matchers/property-matchers.md#parameter-matchers) page describes these
matchers.


## ParameterMap

`de.sayayi.lib.protocol.util.ParameterMap` is the map type that stores parameters inside the library. It is part of the
public API because custom code can use it for the same purpose: a sorted, mutable map of named values with an optional
parent map whose entries are visible through the child. Formatters and message formatters do not need it; they
receive the merged parameters of a message as an unmodifiable `Map<String,Object>` from
`GenericMessage.getParameterValues()`.

```java
import de.sayayi.lib.protocol.util.ParameterMap;

ParameterMap protocolParams = new ParameterMap();
protocolParams.put("file", "orders.csv");
protocolParams.put("user", "jdoe");

ParameterMap messageParams = new ParameterMap(protocolParams);
messageParams.put("user", "admin");

Object user = messageParams.get("user");
// user == "admin": the child's own value

String merged = messageParams.toString();
// merged == "[file=orders.csv,user=admin]"
```

/// warning | Deprecated
`ParameterMap.unmodifyableMap()` is deprecated because of its misspelled name. It behaves like its
replacement `unmodifiableMap()`, which returns an unmodifiable live view of the merged parameters.
///

Iteration returns the entries of the map and its parents merged and sorted by name. A child entry hides a parent entry
with the same name. `put(...)` rejects an empty name with an `IllegalArgumentException`. Like a protocol, a
`ParameterMap` is not thread safe, and its iterators fail with a `ConcurrentModificationException` if the map or one
of its parents is changed during iteration.
