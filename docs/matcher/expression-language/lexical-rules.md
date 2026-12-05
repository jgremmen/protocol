# Lexical Rules

The rules on this page apply to message matcher expressions and tag selector expressions alike. The examples use
`factory`, created as follows. The comment after each statement shows the `toString()` form of the parsed matcher.

```java
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

StringProtocolFactory factory =
    StringProtocolFactory.createPlainTextFactory();
// a factory that parses expressions with the protocol-message-matcher module
```


## Identifiers

An identifier starts with a letter and continues with letters, digits and hyphens. Letters are the ASCII letters,
`$`, `_` and every code point above U+007F except the range U+D800 to U+DBFF, so `système` is a valid identifier. This
includes symbols such as emoji and space characters other than the four whitespace characters, such as the no-break
space U+00A0. Hyphens may appear anywhere after the first character, also at the end or repeated. The
[Expression Grammar](../../reference/expression-grammar.md#lexical-grammar) reference lists the exact token rules.

Identifiers serve as tag names and as level names. Names that start with a digit or a hyphen, or that contain dots or
spaces, must be written as quoted strings.

The keywords of the language are reserved: `any`, `none`, `not`, `and`, `or`, `debug`, `info`, `warn`, `error`,
`level`, `between`, `throwable`, `tag`, `any-of`, `all-of`, `none-of`, `has-param`, `has-param-value`, `message`,
`in-group`, `in-group-regex` and `in-root`. A keyword is never a tag name, not even inside `tag(...)`. A tag that is
named like a keyword must be written as a quoted string. Keywords are case-sensitive, so `Warn` is an identifier and
therefore a tag name.

```java
MessageMatcher level = factory.parseMessageMatcher("error");
// level(ERROR): the keyword

MessageMatcher tag = factory.parseMessageMatcher("tag('error')");
// tag(error): the quoted tag name

MessageMatcher capitalized = factory.parseMessageMatcher("Warn");
// tag(Warn): not a keyword, because keywords are lowercase
```


## Strings

Strings are enclosed in single or double quotes. A backslash starts an escape sequence, and no other characters are
special. A string may contain whitespace, which is part of the string.

| Sequence | Meaning                                      |
|----------|----------------------------------------------|
| `\\`     | a backslash                                  |
| `\'`     | a single quote                               |
| `\"`     | a double quote                               |
| `\xHH`   | the character with the hexadecimal code `HH` |
| `\uHHHH` | the UTF-16 code unit `HHHH`                  |

A backslash followed by any other character is a syntax error. In Java source code, every backslash of the
expression must be doubled once more.

```java
MessageMatcher apostrophe = factory.parseMessageMatcher("tag('it\\'s')");
// tag(it's)

MessageMatcher hex = factory.parseMessageMatcher("tag('a\\x2eb')");
// tag(a.b)

MessageMatcher unicode =
    factory.parseMessageMatcher("tag('syst\\u00e8me')");
// tag(système)
```


## Whitespace

Spaces, tabs, line feeds and carriage returns may appear between tokens, so long expressions can span several lines,
for example in a configuration file or a Java text block.

```java
MessageMatcher multiline = factory.parseMessageMatcher("""
    warn
      and any-of(ui, support)
      and not(in-group('internal'))
    """);
// warnings for ui or support that are not in the group "internal"
```
