---
icon: material/message-cog-outline
---

# Protocol Configuration

The behavior of protocols is configured in a few places. The [factory](protocol-factory.md) combines a message
processor, a message formatter and a message matcher, and every protocol it creates shares them. The
[message processor](processor/index.md) decides what the text passed to `message(...)` means: a literal text, a key
into a resource bundle, or a message code of the message-format library. The [message formatter](formatter/index.md)
turns a stored message and its parameters into text. The message matcher parses
[matcher expressions](../matcher/expression-language/index.md).

Protocols, groups and protocol formatters have settings of their own, which are configured where they are used.
[User-defined levels](user-defined-levels.md) extend the predefined levels.


## Choosing a Setup

Most applications start with one of the factories of `StringProtocolFactory`. They store message texts as they are and
differ only in how parameters are substituted.

| Setup                                                    | Message text            | Parameters                     |
|----------------------------------------------------------|-------------------------|--------------------------------|
| `StringProtocolFactory.createPlainTextFactory()`         | literal text            | not substituted                |
| `StringProtocolFactory.createJavaMessageFormatFactory()` | `MessageFormat` pattern | by index, `{0}`, `{1}`, ...    |
| `StringProtocolFactory.createJavaStringFormatFactory()`  | `String.format` pattern | by position, `%s`, `%1$s`, ... |
| `GenericProtocolFactory` with a lookup processor         | key or message code     | depends on the formatter       |

Applications with translated messages look up their texts by key, either in a `ResourceBundle` or in the message
catalog of the message-format library. The [Factories](protocol-factory.md) page shows how to assemble such a factory.


## Options and Defaults

The following tables list every configurable setting of the library with its default. The library reads no system
properties, environment variables or configuration files of its own. Apart from service provider registrations, all
configuration happens in code.


### Factories

| Setting                       | Configured with                         | Default                            |
|-------------------------------|-----------------------------------------|------------------------------------|
| message processor             | `GenericProtocolFactory` constructor    | required                           |
| message formatter             | `GenericProtocolFactory` constructor    | required                           |
| message matcher               | constructor or `setMessageMatcher(...)` | first service provider found [^1]  |
| class loader for the services | `GenericProtocolFactory` constructor    | context class loader of the thread |
| message processor             | fixed for `StringProtocolFactory`       | `StringMessageProcessor.INSTANCE`  |

[^1]: Without the `protocol-message-matcher` module, a matcher that rejects every expression with a
`MessageMatcherException`.


### Groups

| Setting        | Configured with                       | Default                    |
|----------------|---------------------------------------|----------------------------|
| header message | `setGroupMessage(...)`                | none                       |
| name           | `createGroup(String)`, `setName(...)` | `null`                     |
| visibility     | `setVisibility(...)`                  | `SHOW_HEADER_IF_NOT_EMPTY` |
| level limit    | `setLevelLimit(...)`                  | `Level.Shared.HIGHEST`     |


### Message Processors and Formatters

| Setting                                              | Configured with    | Default                   |
|------------------------------------------------------|--------------------|---------------------------|
| locale of `JavaMessageFormatFormatter`               | constructor        | default locale [^2]       |
| pattern cache of `JavaMessageFormatFormatter`        | fixed              | 256 patterns per instance |
| locale of `JavaStringFormatFormatter`                | constructor        | default locale [^2]       |
| parser fallback of `MessageAccessorMessageProcessor` | constructor        | `false`                   |
| id of messages added with `withMessage(...)`         | the processor [^3] | random UUID               |

[^2]: The `INSTANCE` constants use the default locale at the time the class is loaded. Instances created with the
constructor use the given locale.

[^3]: The processor's `getIdFromMessage(...)` method. `StringMessageProcessor` returns the message text, and the
message-format processor the message code if the message has one.


### Matcher Parser

| Setting                           | Configured with                    | Default                            |
|-----------------------------------|------------------------------------|------------------------------------|
| class loader for `throwable(...)` | `MessageMatcherParser` constructor | class loader of the parser         |
| level resolver                    | `MessageMatcherParser` constructor | none, only names of `Level.Shared` |


### Protocol Formatters

| Setting                                                | Configured with  | Default                       |
|--------------------------------------------------------|------------------|-------------------------------|
| pretty printing of `JsonProtocolFormatter`             | constructor      | `true`                        |
| encoder of `HtmlProtocolFormatter`                     | constructor      | `HtmlEncoder.getInstance()`   |
| encoder returned by `HtmlEncoder.getInstance()`        | service provider | first supported library found |
| level icons of `HtmlProtocolFormatter.WithFontAwesome` | constructor      | required [^4]                 |

[^4]: `FA4_LEVEL_ICON_CLASSES` and `FA5_LEVEL_ICON_CLASSES` are predefined maps for Font Awesome 4 and 5, described on
the [Font Awesome Icons](../formatting/html/font-awesome.md) page.
