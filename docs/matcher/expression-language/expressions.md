# Matchers and Tag Selectors

A message matcher expression consists of atoms, such as `warn` or `tag(ui)`, combined with the operators `and`, `or` and
`not`. The atoms cover the criteria of the programmatic factory methods with two exceptions: the comparison of parameter
values with `hasParamValue(String, Object)`, and `inProtocol(Protocol)`, which refers to a protocol instance that a text
cannot name. The `toString()` method of a matcher describes it in the same notation, which shows how an expression was
understood. This description writes names without quotes and escapes, so it cannot always be parsed again.

The examples on this page use `factory` and `protocol`, created as follows. The comment after each statement shows
the `toString()` form of the parsed matcher.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

StringProtocolFactory factory =
    StringProtocolFactory.createPlainTextFactory();
// a factory that parses expressions with the protocol-message-matcher module

Protocol<String> protocol = factory.createProtocol();
protocol.warn().forTag("ui").message("Order 1002 is incomplete");
// a protocol with a single warning
```


## Boolean Atoms

`any` matches every message and `none` matches no message.

```java
boolean nonEmpty = protocol.matches("any");
// nonEmpty == true: the protocol contains a message

boolean nothing = protocol.matches("none");
// nothing == false
```


## Levels

The keywords `debug`, `info`, `warn` and `error` match messages whose effective level is at least as severe as the
named level, like `isDebug()`, `isInfo()`, `isWarn()` and `isError()`. `warn` matches warnings and errors.

`level(...)` does the same for a level given by name, as in `level(info)`. The name is an identifier or a quoted
string. Besides the four keywords, all names of `Level.Shared` are accepted, regardless of case: `level(highest)` and
`level('Lowest')` are valid. Other names require a [level resolver](level-resolver.md).

`between(...)` matches effective levels within a closed range, like `between(Level, Level)`. It takes two level
names as in `level(...)`, the lower bound first, as in `between(info, warn)`. The first level must not be more severe
than the second one; a reversed range is reported as a syntax error.

```java
MessageMatcher warnOrAbove = factory.parseMessageMatcher("warn");
// level(WARN)

MessageMatcher everything = factory.parseMessageMatcher("level(lowest)");
// any: every message is at least LOWEST

MessageMatcher infoOnly =
    factory.parseMessageMatcher("between(info, info)");
// between(INFO,INFO)
```


## Tags

A bare identifier is a tag name: `ops` and `tag(ops)` both match messages tagged `ops`. A quoted string is a tag name
as well, which is needed for names that are not identifiers, such as `'my.tag'` or `'2nd'`.

`any-of(...)`, `all-of(...)` and `none-of(...)` test several tags, like `hasAnyOf(...)`, `hasAllOf(...)` and
`hasNoneOf(...)`. They require at least two tag names, separated by commas. Each name is an identifier or a quoted
string.

```java
MessageMatcher ops = factory.parseMessageMatcher("ops");
// tag(ops)

MessageMatcher dotted = factory.parseMessageMatcher("tag('my.tag')");
// tag(my.tag); the unquoted name my.tag is a syntax error

MessageMatcher staff =
    factory.parseMessageMatcher("any-of(ops, support)");
// (tag(ops) or tag(support))

MessageMatcher external =
    factory.parseMessageMatcher("none-of(internal, 'debug trace')");
// not((tag(debug trace) or tag(internal)))
```


## Exceptions

`throwable` matches messages with an exception. `throwable(...)` matches messages whose exception is an instance of
the given class. The class must be given with its fully qualified name, unquoted, and must be a subclass of
`Throwable`. The parser loads the class without initializing it. Unknown classes and classes that are not throwables
are reported as syntax errors.

```java
MessageMatcher withException = factory.parseMessageMatcher("throwable");
// throwable

MessageMatcher io =
    factory.parseMessageMatcher("throwable(java.io.IOException)");
// throwable(java.io.IOException); subclasses match as well
```


## Parameters

`has-param('name')` matches messages with the given parameter, whatever its value. `has-param-value('name')` requires
a value other than `null`. The name must be a quoted string. Comparing a parameter with a value is not supported in
expressions; it requires `hasParamValue(String, Object)`.

```java
MessageMatcher withOrder =
    factory.parseMessageMatcher("has-param('order')");
// has-param(order)
```


## Message Id

`message('id')` matches messages with the given message id. The id must be a quoted string.

```java
MessageMatcher missingAddress = factory.parseMessageMatcher(
    "message('order.address.missing')");
// message(order.address.missing)
```


## Structure

`in-group` matches messages added to any group, and `in-group('name')` messages added to the group with the given
name. `in-group-regex('pattern')` matches messages added to a group whose whole name matches the regular expression.
`in-root` matches messages added directly to the root protocol. As in the programmatic API, these atoms look only at
the group a message was added to, not at enclosing groups. Names and patterns must be quoted strings. An invalid
regular expression is reported as a syntax error.

Inside a quoted string, a backslash starts an escape sequence, so a backslash of a regular expression must be doubled.
In Java source code, each of these backslashes must be doubled again.

```java
MessageMatcher orders =
    factory.parseMessageMatcher("in-group-regex('order-\\\\d+')");
// the expression text is in-group-regex('order-\\d+'),
// and the regular expression is order-\d+
```


## Operators

`and` and `or` combine two expressions. `and` binds more tightly than `or`, so `warn or ops and ui` means
`warn or (ops and ui)`. Parentheses group expressions to override this. `not(expression)` negates an expression; the
parentheses are required.

`and(...)` and `or(...)` can also be written as functions with two or more comma-separated arguments. The function
form is convenient for long lists.

```java
MessageMatcher precedence =
    factory.parseMessageMatcher("warn or ops and ui");
// (level(WARN) or (tag(ops) and tag(ui)))

MessageMatcher grouped =
    factory.parseMessageMatcher("(warn or ops) and ui");
// ((level(WARN) or tag(ops)) and tag(ui))

MessageMatcher negated =
    factory.parseMessageMatcher("not(in-group) and error");
// (not(in-group) and level(ERROR))

MessageMatcher all = factory.parseMessageMatcher(
    "and(error, throwable, in-root)");
// (level(ERROR) and throwable and in-root)
```


## Tag Selector Expressions

A tag selector expression is a message matcher expression restricted to tags. It allows `any`, `none`, tag names,
`tag(...)`, `any-of(...)`, `all-of(...)` and `none-of(...)`, combined with `and`, `or` and `not(...)`. Levels,
exceptions, parameters, message ids and structure atoms are syntax errors in a tag selector.

Tag selectors are mostly used as the source of [tag propagation](../../core/tags.md#tag-propagation) rules.

```java
protocol.propagate("validation").to("ui");
// messages tagged "validation" also receive "ui"

protocol.propagate("audit and not(internal)").to("compliance");
// audit messages that are not internal receive "compliance"

TagSelector staffSelector =
    factory.parseTagSelector("tag(ops) or support");
// (tag(ops) or tag(support))
```
