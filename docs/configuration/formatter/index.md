# Message Formatter

A message is stored in its internal representation together with its parameters. Only when the protocol is formatted
are the two combined into the text a reader sees. This step is the job of the factory's `MessageFormatter<M>`.
Deferring it has two advantages: messages that are never formatted cost no formatting effort, and protocol parameters
set late in an operation still reach messages added earlier.

`MessageFormatter<M>` has a single method, `formatMessage(GenericMessage<M>)`. The argument provides the internal
message through `getMessage()` and all parameters visible to the message through `getParameterValues()`, already
merged from the message, its groups and the protocol. It also provides the message id and the creation time.
Protocol formatters call the message formatter for every message and group header they write.

A message formatter decides the placeholder syntax of the messages. Changing the formatter of a factory therefore
requires changing the message texts as well.


## Built-in Formatters

The library provides formatters for the common cases.

| Formatter                                   | Placeholders                          | Parameter names         |
|---------------------------------------------|---------------------------------------|-------------------------|
| [ToStringMessageFormatter](plain-string.md) | none                                  | not used                |
| [JavaStringFormatFormatter](java-string-format.md) | `String.format`: `%s`, `%1$d`   | `"0"` to `"31"`         |
| [JavaMessageFormatFormatter](java-message-format.md) | `MessageFormat`: `{0}`, `{1,number}` | `"0"` to `"31"` |
| [MessageFormatFormatter](message-format.md) | message-format: `%{name}`             | any                     |

All built-in formatters are thread safe and can be shared by any number of factories and threads.

[Custom Message Formatters](custom-formatter.md) explains how to implement a formatter, for example to integrate a
template engine.


## Errors While Formatting

A formatter that cannot format a message throws an exception, which propagates out of the `format(...)` or
`toStringTree()` call that triggered it. With the indexed formatters, this happens for invalid patterns and for
parameters that do not fit the pattern. Because formatting is deferred, such an error surfaces when the protocol is
formatted, not when the message is added. The
[Error Handling](../../reference/error-handling.md#exceptions-while-formatting) page shows how to deal with it.
