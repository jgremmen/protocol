# Tags

A level states how severe a message is, but not who needs to read it. In an order import, the clerk who uploaded a
file needs to know which orders were rejected and why. The operations team needs to know that the database was slow,
and an audit trail needs to record who started the import. All three kinds of messages end up in the same protocol.
Tags assign messages to such audiences or purposes, so that each consumer can select its messages.

Tags are free-form, non-empty strings. They need no declaration, and the library attaches no meaning to them, with
the single exception of the tag `default`.


## Assigning Tags

The message builder provides `forTag(String)` for one tag and `forTags(String...)` for several. Both can be called
repeatedly, and every call adds to the tags collected so far. Duplicates are ignored, because the tags of a message
form a set.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol
    .warn()
    .forTag("ui")
    .message("Order 1002 has no delivery address");

protocol
    .error()
    .forTags("ui", "ops")
    .message("Order 1003 could not be saved");

protocol
    .info()
    .forTag("audit")
    .forTags("audit", "compliance")
    .message("Import started by user jdoe");

String tree = protocol.toStringTree();
// ■──Order 1002 has no delivery address  {level=WARN,tags=[default,ui]}
// │
// ├──Order 1003 could not be saved  {level=ERROR,tags=[default,ops,ui]}
// │
// └──Import started by user jdoe
//      {level=INFO,tags=[audit,compliance,default]}
```

The tree formatter prints all tags of each message, sorted by name. (The last line is wrapped here; the formatter
writes it on one line.)


## The Default Tag

Every message carries the tag `default`, whether or not other tags were assigned. The builder adds it when it is
created, and it cannot be removed. The constant `ProtocolFactory.DEFAULT_TAG_NAME` holds the name.

The default tag guarantees that every message has at least one tag. As a consequence, a matcher for `default` matches
every message: `hasTag("default")` returns the same matcher as `any()`. To select the messages for one audience, a
matcher must therefore name that audience's tag and not `default`.

Group headers are an exception. A group header message has no tags at all, not even `default`.


## Tag Propagation

Some audiences are supersets of others. Every message for the user interface may also belong in the support team's
view, and every message for the operations team may also have to go to a monitoring system. Listing all these tags at
every call site is repetitive and easy to forget. Tag propagation rules add the additional tags automatically.

A rule consists of a tag selector and one or more target tags. When a message is added, each rule's selector is
evaluated against the tags of the message. If the selector matches, the target tags are added to the message.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

// every message for the user interface is also shown to support
protocol
    .propagate(hasTag("ui").asTagSelector())
    .to("support");

protocol
    .warn()
    .forTag("ui")
    .message("Order 1002 has no delivery address");

String tree = protocol.toStringTree();
// ■──Order 1002 has no delivery address
//      {level=WARN,tags=[default,support,ui]}
```

`propagate(TagSelector)` starts a rule and returns a `TargetTagBuilder`. Its `to(String)` and `to(String...)` methods
complete the rule and return the protocol, so further calls can follow in the same chain. A target tag must not be
empty, and `to(String...)` requires at least one target; otherwise an `IllegalArgumentException` is thrown and no rule
is registered.

Rules affect only messages that are added after the rule. Messages already in the protocol keep their tags, and the
tags of a message never change once it has been added.


### Selectors for Rules

The source of a rule is a `TagSelector`, a predicate on the tag names of a message. The tag matchers of
`MessageMatchers` can be converted into tag selectors with `asTagSelector()`. This includes `hasTag(...)`,
`hasAnyOf(...)`, `hasAllOf(...)`, `hasNoneOf(...)` and their combinations with `and(...)`, `or(...)` and `not(...)`.

```java
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAllOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAnyOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

// one source tag, two targets
protocol
    .propagate(hasTag("audit").asTagSelector())
    .to("compliance", "archive");

// any of several source tags
protocol
    .propagate(hasAnyOf("ops", "support").asTagSelector())
    .to("escalation");

// all of several source tags
protocol
    .propagate(hasAllOf("ui", "ops").asTagSelector())
    .to("incident");
```

A rule's selector is always evaluated against the tags that were assigned at the call site, including `default`. Tags
added by other rules are not considered. A message tagged `ui` therefore does not receive `escalation` through a chain
of a rule `ui` to `support` and a rule `support` to `escalation`. Such a chain must be written as two rules with the
original tag as their source.


### Rules as Expressions

With the `protocol-message-matcher` module on the class path, `propagate(String)` accepts the selector as an
expression. The expression is parsed by the factory's message matcher, which is described on the
[Matchers and Tag Selectors](../matcher/expression-language/expressions.md#tag-selector-expressions) page.

```java
// equivalent to propagate(hasTag("ui").asTagSelector())
protocol.propagate("ui").to("support");

// equivalent to propagate(hasAnyOf("ops", "support")...)
protocol.propagate("any-of(ops, support)").to("escalation");

// tags combined with logical operators
protocol.propagate("audit and not(internal)").to("compliance");
```

Without the module, `propagate(String)` throws a `MessageMatcherException`.


### Rules in Groups

Groups have their own rules. A message added to a group is subject to the rules of the group, of all enclosing groups
and of the root protocol. A rule on the root protocol therefore applies everywhere, while a rule on a group applies
only to messages in that group and its subgroups.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

// applies to the whole protocol
protocol.propagate("audit").to("compliance");

ProtocolGroup<String> order = protocol.createGroup("order-1002");

// applies to this group only
order.propagate("validation").to("ui");

order
    .warn()
    .forTag("validation")
    .message("Delivery address is missing");
// tags: default, ui, validation

order
    .info()
    .forTag("audit")
    .message("Order 1002 approved by jdoe");
// tags: audit, compliance, default

protocol
    .warn()
    .forTag("validation")
    .message("Import file has no header line");
// tags: default, validation (the group rule does not apply)
```


## Tag Selectors

`TagSelector` has a single abstract method, `match(Iterable<String>)`, which receives the tag names of a message and
returns whether they satisfy the selector. Selectors are used as the source of propagation rules. A selector can be
turned back into a message matcher with `asMessageMatcher()`, or with the factory method
`MessageMatchers.is(TagSelector)`, to use it for querying and formatting.

```java
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import java.util.List;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

TagSelector selector = hasTag("ops").asTagSelector();

boolean matches = selector.match(List.of("default", "ops"));
// matches == true

MessageMatcher matcher = selector.asMessageMatcher();
// usable with protocol.matches(...) and protocol.format(...)
```

Only matchers that look at tags alone can be converted. A matcher that also checks levels, parameters, exceptions or
the group of a message throws a `MessageMatcherException` from `asTagSelector()`. `isTagSelector()` tells whether a
matcher can be converted. The
[Tag Selector Conversion](../matcher/programmatic-matchers/tag-selector-conversion.md) page describes the conversion in
detail.


## Selecting Messages by Tag

The tag matchers `hasTag(String)`, `hasAnyOf(String...)`, `hasAllOf(String...)` and `hasNoneOf(String...)` select
messages for querying and formatting. In the expression language, the same matchers are written as a bare tag name or
`tag(name)`, `any-of(...)`, `all-of(...)` and `none-of(...)`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.warn().forTag("ui").message("Order 1002 is incomplete");
protocol.error().forTag("ops").message("Database timeout");

// the messages for the user interface as JSON
String uiJson = protocol.format(
    new JsonProtocolFormatter<>(), hasTag("ui"));

// warnings and errors for the operations team
int opsProblems =
    protocol.getVisibleEntryCount(hasTag("ops").and(isWarn()));
// opsProblems == 1

// the same selection as an expression
int opsProblemsToo = protocol.getVisibleEntryCount(
    protocol.getFactory().parseMessageMatcher("ops and warn"));
// opsProblemsToo == 1
```


## Choosing Tag Names

A small, fixed set of tag names is easier to maintain than names invented at each call site. Constants avoid typing
errors and make it easy to find all messages for an audience.

```java title="Tags.java"
// tag names used throughout the order import
public final class Tags
{
  public static final String UI = "ui";
  public static final String OPS = "ops";
  public static final String AUDIT = "audit";
  public static final String VALIDATION = "validation";

  private Tags() {
  }
}
```

Tag names that should be usable in
[matcher expressions](../matcher/expression-language/lexical-rules.md#identifiers) without quotes must be valid
identifiers there: they start with a letter and contain letters, digits and hyphens. Names that collide with keywords
of the expression language, such as `error` or `message`, must be quoted in expressions. Such names are best avoided.
