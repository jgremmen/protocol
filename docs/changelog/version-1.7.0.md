---
title: 1.6.0 -> 1.7.0
toc_depth: 2
---

# Version [1.7.0](https://github.com/jgremmen/protocol/tree/1.7.0) (2026-12-05)

## Breaking Changes

### Java 21 Required

All modules are compiled for Java 21; version 1.6.0 targeted Java 11. Applications using the library must run on
Java 21 or later.

### Message-Format Integration Moved to Module `protocol-message-format`

The integration of the [message-format](https://github.com/jgremmen/message-format) library has been removed from
`protocol-core` and placed in the new artifact `de.sayayi.lib:protocol-message-format` (module
`de.sayayi.lib.protocol.message.format`). Its classes reside in package `de.sayayi.lib.protocol.message.format`.
In 1.6.0, `protocol-core` compiled against message-format without declaring it, so applications had to add the
library themselves. The new module declares message-format as a regular dependency.

`MessageFormatFormatter` moved from `de.sayayi.lib.protocol.message.formatter` to the new package without any other
change.

`MessageSupportMessageProcessor` has been renamed to `MessageAccessorMessageProcessor` and moved to the new package.
Its constructors, the strict and parser fallback modes and the protected method `isInvalidMessageCode(String)` are
unchanged. With parser fallback enabled, texts that are not known message codes are now parsed with the message
factory of the given `MessageAccessor`, instead of a separate non-caching factory.

```java
// 1.6.0
var processor = new MessageSupportMessageProcessor(
    messageSupport.getMessageAccessor(), true);

// 1.7.0
var processor = new MessageAccessorMessageProcessor(
    messageSupport.getMessageAccessor(), true);
```

`MessageFormatMessageProcessor` has been removed. It parsed every message as a message-format template. The same
result is achieved with `MessageAccessorMessageProcessor` and parser fallback enabled: a text that is not a registered
code is parsed as a template.

### Package `de.sayayi.lib.protocol.util` Removed

The class `ParameterMap` has been moved to an internal package and is no longer accessible. It was an implementation
detail of the parameter handling. Parameter values are available through `getParameterValues()` of messages and
through the new `Protocol#get(...)` methods described under [New Features](#new-features).

### `MessageWithId` Accessors Renamed

The methods of `ProtocolFactory.MessageProcessor.MessageWithId` have been renamed from `getId()` and `getMessage()`
to `id()` and `message()`. `GenericMessageWithId` is now a record, so two instances with equal id and message are
equal. Custom message processors that implement `MessageWithId` or call its methods must be adapted.

```java
// 1.6.0
String id = messageWithId.getId();
M message = messageWithId.getMessage();

// 1.7.0
String id = messageWithId.id();
M message = messageWithId.message();
```

### `Protocol.getId()` Returns `long`

Protocol ids were taken from a global `int` counter, which wraps around after 2^32 protocols. `getId()` now returns
`long`. Code that stores the id in an `int` variable must be changed.

### Sealed `ProtocolIterator` Entry Types

The entry interfaces of `ProtocolIterator` (`DepthEntry`, `BoundedDepthEntry`, `ProtocolStart`, `ProtocolEnd`,
`MessageEntry`, `GroupMessageEntry`, `GroupStartEntry` and `GroupEndEntry`) are sealed. They can no longer be
implemented outside the library. Code that consumes iterator entries is not affected and can use pattern matching on
the permitted subtypes.

### `TechnicalProtocolFormatter.getInstance()` Removed

`TechnicalProtocolFormatter` collects its output in fields, so the shared instance returned by `getInstance()` was
not safe for concurrent use. The method has been removed and the formatter now has a public constructor. A new
instance must be created for each formatting run, as `Protocol.toStringTree()` does.

```java
String tree = protocol.format(new TechnicalProtocolFormatter<>());
```

### HTML Output Structure

`HtmlProtocolFormatter` now nests the list of a group's entries inside the `<li>` element of the group header. In
1.6.0 the nested `<ul>` followed the header item as a sibling, which is not valid HTML. Stylesheets and scripts that
rely on the sibling structure must be adapted. The indentation of the generated markup has changed accordingly.

```html
<!-- 1.6.0 -->
<li class="level-warn"><span class="group">Order 1002</span></li>
<ul class="depth-1 group">
  <li class="level-warn"><span class="message">...</span></li>
</ul>

<!-- 1.7.0 -->
<li class="level-warn"><span class="group">Order 1002</span>
  <ul class="depth-1 group">
    <li class="level-warn"><span class="message">...</span></li>
  </ul>
</li>
```

### HTML Class Names

`classFromArray(String...)` of `HtmlProtocolFormatter` accepts only class names consisting of the characters
`A-Z`, `a-z`, `0-9`, `_` and `-`, and throws an `IllegalArgumentException` for any other name. In 1.6.0 it trimmed
the names and inserted them without validation. Overridden hooks such as `messageLiClass(...)` or
`groupStartUlClass(...)` must return a single valid class name, or `null`.

`levelToHtmlClass(Level)` now returns the complete class name including the `level-` prefix. Overrides that return
only the level name must add the prefix. The level name is converted to lower case independently of the default
locale. Levels without a `toString()` implementation of their own, and levels whose name is not a valid class name,
are represented by their severity, as in `level-250`.

`indent(int)` has been replaced by `indent()`, which indents according to the current nesting of the generated
elements.

### Font Awesome Icon Classes

`HtmlProtocolFormatter.WithFontAwesome` takes the icon classes of a level as a collection of individual class names
instead of a single space-separated string. The constants `FA4_LEVEL_ICON_CLASSES` and `FA5_LEVEL_ICON_CLASSES`
have the type `Map<Level,List<String>>`. Each icon class name is validated in the constructor, which throws an
`IllegalArgumentException` for an invalid name.

The protected method `getIconClassName(...)` returns an unmodifiable `Set<String>`, empty if no icon applies, instead
of a `String` or `null`. `htmlPart(...)` takes this set instead of a string.

```java
// 1.6.0
var formatter = new HtmlProtocolFormatter.WithFontAwesome<String>(
    Map.of(Level.Shared.ERROR, "fas fa-xmark"));

// 1.7.0
var formatter = new HtmlProtocolFormatter.WithFontAwesome<String>(
    Map.of(Level.Shared.ERROR, List.of("fas", "fa-xmark")));
```

### HTML Encoder Lookup

`HtmlEncoder.getInstance()` throws an `IllegalStateException` instead of an `UnsupportedOperationException` if no
encoder is available. The supported encoder libraries are now looked up with the class loader of the
`protocol-html` module instead of the thread context class loader, so the library must be visible to that class
loader. If a supported library is found but its encoder cannot be initialized, an `IllegalStateException` is thrown
instead of silently trying the next library.

### `MessageMatcherParser` No Longer Extends an ANTLR Base Class

`MessageMatcherParser` no longer extends `AbstractAntlr4Parser`, and the protected ANTLR related methods
`createException(...)`, `createTokenRecognitionMessage(...)` and `createInputMismatchMessage(...)` have been removed.
ANTLR types are no longer part of the parser's API. The public methods `parseMessageMatcher(String)` and
`parseTagSelector(String)`, the constructor and `INSTANCE` are unchanged.

### Tag Propagation Rules Are Not Chained

Each tag propagation rule is now evaluated against the tags a message was added with. Tags added by one rule no longer
trigger other rules. In 1.6.0 the rules were applied one after another to the growing set of tags, in an unspecified
order, so the result depended on the order of a hash map. A target tag that should be added for several source tags
must be declared for each of them.

```java
protocol.propagate("a").to("b");
protocol.propagate("b").to("c");
protocol.info().forTag("a").message("Order imported");
// tags: a, b (1.6.0 could also add c)
```

### Reversed Level Ranges Rejected

`MessageMatchers.between(Level, Level)` throws an `IllegalArgumentException` if the lower bound is more severe than
the upper bound. Such a matcher never matched any message. The expression `between(...)` reports a reversed range as
a syntax error.

### Stricter Argument Validation

Public entry points validate their arguments consistently. `null` arguments are rejected with a
`NullPointerException` that names the argument. In addition, the following calls that were accepted in 1.6.0 now
throw an exception.

`with(Map)` of the message parameter builders passes every entry to `with(String, Object)`, so a map with a `null`
or empty parameter name throws an exception instead of silently skipping the entry. `propagate(...).to(...)` rejects
empty target tag names with an `IllegalArgumentException`. `forEachGroupByRegex(...)` rejects an empty regular
expression on the root protocol as well.

### Indexed Message Parameters

`JavaMessageFormatFormatter` and `JavaStringFormatFormatter` accept only parameter names consisting of decimal digits
with a value from 0 to 31, as documented. In 1.6.0, names with a sign, such as `"+1"`, and indexes from 32 to 63 were
accepted as well. Such parameters are now ignored by these formatters.

### Dependency Changes

| Dependency                         | Module                     | Scope   | Version in 1.6.0 | Version in 1.7.0 |
|------------------------------------|----------------------------|---------|------------------|------------------|
| `de.sayayi.lib:message-format`     | `protocol-message-format`  | compile | not declared     | 0.25.0           |
| `de.sayayi.lib:antlr4-runtime-ext` | `protocol-message-matcher` | runtime | 0.6.0            | 0.7.0            |
| `org.jetbrains:annotations`        | all modules                | compile | 26.0.2           | not declared     |
| `org.apache.commons:commons-text`  | `protocol-html`            | compile | not declared     | 1.15.0           |
| `com.google.guava:guava`           | `protocol-html`            | compile | not declared     | 33.8.0-jre       |
| `org.owasp.encoder:encoder`        | `protocol-html`            | compile | not declared     | 1.4.1            |
| `org.springframework:spring-web`   | `protocol-html`            | compile | not declared     | 7.0.11           |
| `org.unbescape:unbescape`          | `protocol-html`            | compile | not declared     | 1.1.6.RELEASE    |

The HTML encoder libraries are declared as optional dependencies. They are visible at compile time but are not added
to the runtime class path, so an application must still provide one of them. The JetBrains annotations are no longer
published as a dependency; they are only used to compile the library.

## New Features

### Reading Protocol Parameters

`Protocol` has two new methods for reading parameter values set with `set(String, Object)`. The value is looked up in
the protocol and, for groups, in the enclosing protocols. `get(String, Class)` returns the value only if it is an
instance of the given type, and `null` otherwise. Primitive types are mapped to their wrapper types.

```java
protocol.set("order", "1002").set("attempts", 3);

Object order = protocol.get("order");              // "1002"
String text = protocol.get("order", String.class); // "1002"
int attempts = protocol.get("attempts", int.class); // 3
Long other = protocol.get("attempts", Long.class);  // null
```

### JSON Protocol Formatter

The new `JsonProtocolFormatter` in package `de.sayayi.lib.protocol.formatter` renders a protocol as a JSON array
without any JSON library. Each message becomes an object with the properties `level`, `message`, `group`,
`group-message`, `creation-time`, `message-id`, `level-severity`, `throwable` and `tags`. A group whose entries
follow becomes an object with its header properties, its `name` and a nested `messages` array. The no-argument
constructor produces indented output; `new JsonProtocolFormatter<>(false)` produces compact output.

```java
String json = protocol.format(
    new JsonProtocolFormatter<>(), MessageMatchers.any());
```

String values are escaped so that the output consists of ASCII characters only and can be embedded in an HTML
`<script>` element. The content of the objects can be customized by overriding `decorateMessageEntries(...)`,
`decorateGroupEntries(...)`, `extractTagNames(...)` and `levelToString(...)`.

```java
public class OrderJsonFormatter extends JsonProtocolFormatter<String>
{
  @Override
  protected void decorateMessageEntries(MessageEntry<String> message,
                                        Map<String,Object> entries)
  {
    super.decorateMessageEntries(message, entries);
    entries.put("order", message.getParameterValues().get("order"));
  }
}
```

### Parser as Factory Message Matcher

`MessageMatcherParser` implements `ProtocolMessageMatcher`. A parser configured with a level resolver or a class
loader can be installed directly in a factory, so that all expressions parsed through the factory and its protocols
use that configuration.

```java
var factory = StringProtocolFactory.createJavaMessageFormatFactory();
factory.setMessageMatcher(
    new MessageMatcherParser(classLoader, levelResolver));
```

### Value Equality of Matchers and Tag Selectors

Message matchers and tag selectors created by `MessageMatchers`, by `asTagSelector()`, by `asMessageMatcher()` or by
the expression parser implement `equals(...)` and `hashCode()` based on their criteria. Two matchers built from the
same criteria are equal, so they can be used as map keys or compared in tests. Tag propagation rules with equal
source selectors are merged into one rule.

```java
boolean equal = isWarn().and(hasTag("ui"))
    .equals(isWarn().and(hasTag("ui")));  // true
```

### HTML Formatter Extension Points

The fields `encoder`, `html` and `messageFormatter` of `HtmlProtocolFormatter` are accessible to subclasses. The new
protected method `messageToHtml(...)` converts a message or group header to HTML and can be overridden, for example
to add markup around the encoded text. `WithFontAwesome` has an additional constructor that takes an explicit
`HtmlEncoder`, and icons can consist of any number of class names, which supports the icon styles of Font Awesome 5
to 7.

```java
var formatter = new HtmlProtocolFormatter.WithFontAwesome<String>(
    new GuavaHtmlEncoder(),
    Map.of(Level.Shared.WARN,
        List.of("fa-solid", "fa-triangle-exclamation")));
```

### Transitive `protocol-core` Dependency

`protocol-html`, `protocol-message-matcher` and `protocol-message-format` declare `protocol-core` as a compile
dependency and require its module transitively (`requires transitive de.sayayi.lib.protocol`). An application that
depends on one of these modules no longer needs to declare `protocol-core` separately.

### Browser Support Files

The [support](https://github.com/jgremmen/protocol/tree/1.7.0/support) directory of the repository contains
stylesheets, ES modules and Vue 3 components that display protocols in a browser. Besides the output of the HTML
formatter, they render the output of the JSON formatter with the same markup, so the same stylesheets apply to both.
Groups can be collapsed, and the icons can be configured for Font Awesome 4 to 7.

## Bug Fixes

### `forEachGroupByRegex` Failed for Unnamed Groups

`forEachGroupByRegex(...)` threw a `NullPointerException` as soon as the protocol contained a group without a name,
because each group checked its own name instead of the regular expression. An empty regular expression was therefore
not rejected either. Unnamed groups are now skipped, and an empty regular expression is rejected.

### Concurrent `toStringTree()` Calls Produced Corrupted Output

`Protocol.toStringTree()` used a single shared `TechnicalProtocolFormatter`, which collects its output in fields.
Formatting different protocols from several threads at the same time could mix their output. Each call now uses a
new formatter instance.

### Message Matcher Parser Not Found on the Module Path

The module descriptor of `protocol-message-matcher` did not declare the parser as a service provider. On the module
path, factories could not find the parser, and all methods accepting expressions threw a `MessageMatcherException`.
The module now provides `ProtocolMessageMatcher`.

### Builder Reuse Altered Earlier Messages

When no tag propagation rule was defined, a message shared its tag set with the builder it was created with. Adding a
tag to the builder after creating a message, for example with `forTag(...)`, added the tag to that message as well.
Messages now keep a copy of their tags.

### Duplicate Group Names Left an Unnamed Group Behind

`createGroup(String)` added the new group to the protocol before checking the uniqueness of its name. If the name was
already in use, a `ProtocolException` was thrown, but an unnamed group remained in the protocol. The name is now
checked before the group is added. Names are registered atomically, so groups of one protocol can be named from
several threads without creating duplicates.

### Level Limits of Nested Groups

The protocol iterator used the header level of a group as level limit for its nested groups. Messages of nested
groups were capped to that level before matching, so matchers with an upper level bound, such as `between(...)` or
negated level matchers, accepted messages they should have rejected. Iteration and visible entry counts now apply
the level limits of the enclosing groups consistently.

### Inconsistent Counting for `FLATTEN_ON_SINGLE_ENTRY`

Whether a group with visibility `FLATTEN_ON_SINGLE_ENTRY` showed its header was decided differently by the iterator,
by `getVisibleEntryCount(...)` and by `isHeaderVisible(...)`. Groups with nested groups could therefore be flattened
during formatting while the counts included the header, or the other way round. All of them now count the entries
shown at the group's level, where a visible subgroup counts as one entry and a flattened subgroup contributes its own
entries.

### Parameter Maps Violated the `Map` Contract

The maps returned by `getParameterValues()` did not implement `equals(...)` and `hashCode()`, so two maps with the
same content were never equal. `containsKey(...)` and `get(...)` threw a `ClassCastException` for keys that are not
strings, and the entries had a hash code that ignored the value. The maps and their views now adhere to the contracts
of `Map`, `Set` and `Map.Entry`.

### Concurrent Parsing Reported Wrong Syntax Errors

All parser instances shared one ANTLR error strategy, which keeps state while recovering from a syntax error. Parsing
invalid expressions in several threads at the same time could produce wrong error messages. Each parse now uses its
own error strategy.

### Invalid Regular Expressions in `in-group-regex`

An invalid regular expression in `in-group-regex(...)` escaped the parser as a raw `PatternSyntaxException`. It is
now reported as a `MessageMatcherParserException` with the position of the faulty string, and the
`PatternSyntaxException` as its cause.

### Whitespace in Matcher Expressions

The expression lexer accepted only spaces between tokens, so expressions containing tabs or line breaks, for example
from configuration files, were rejected. Tabs, carriage returns and line feeds are now accepted as whitespace.

### Message Id of `StringMessageProcessor`

`StringMessageProcessor` assigned a random UUID as message id, so messages of factories created with
`StringProtocolFactory.createPlainTextFactory()` could not be found with `hasMessage(...)`. The message text is now
used as message id, for messages passed as text and for messages added with `withMessage(...)`.

### Locale-Dependent HTML Level Classes

`HtmlProtocolFormatter` converted level names to lower case with the default locale. With a Turkish default locale,
`INFO` became `level-ınfo` with a dotless i, which no stylesheet matched. Level names are now converted with
`Locale.ROOT`.

### Unescaped HTML Class Names

Class names, including names derived from level names, were inserted into the `class` attribute without escaping or
validation. A custom level whose name contained a quote produced broken markup. Class names are now validated, and
level names that are not valid class names are replaced by the level's severity.

### Spliterator Characteristics

`Protocol.spliterator(...)` reported the characteristic `IMMUTABLE`, although protocols can be modified, and
`groupSpliterator()` reported `SORTED`, although groups have no natural order. Both characteristics have been
removed, so stream operations no longer rely on these false assumptions.
