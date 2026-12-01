# Expression Grammar

The [Expression Language](../matcher/expression-language/index.md) pages introduce message matcher and tag selector
expressions by example. This page is the formal counterpart. It defines the exact set of accepted expressions, the
tokens they are made of, the precedence of the operators and the checks the parser performs beyond the syntax. A table
of all atoms gives an overview of what the language offers.

The examples on this page use `factory`, created as follows. The functions `matcherError` and `selectorError` parse an
invalid expression and return the error message provided by `getErrorMessage()` of the `MessageMatcherParserException`.
The comment after each statement shows the `toString()` form of the parsed matcher or the returned error message.

```java
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.parser.MessageMatcherParserException;

import java.util.function.Function;

StringProtocolFactory factory =
    StringProtocolFactory.createPlainTextFactory();
// a factory that parses expressions with the protocol-message-matcher module

Function<String,String> matcherError = expression -> {
  try {
    factory.parseMessageMatcher(expression);
    return "";
  } catch(MessageMatcherParserException ex) {
    return ex.getErrorMessage();
  }
};
// returns the error message for an invalid matcher expression

Function<String,String> selectorError = expression -> {
  try {
    factory.parseTagSelector(expression);
    return "";
  } catch(MessageMatcherParserException ex) {
    return ex.getErrorMessage();
  }
};
// returns the error message for an invalid tag selector expression
```


## Notation

The grammar is written in the notation of ANTLR 4, the parser generator the `protocol-message-matcher` module is built
with. A rule consists of a name, a colon, one or more alternatives separated by `|`, and a closing semicolon. Text in
single quotes is a literal that must appear exactly as written. Parentheses group elements. A `?` after an element makes
it optional, `*` allows any number of repetitions and `+` at least one.

Rules with lowercase names belong to the syntactic grammar and combine tokens. Rules with uppercase names are tokens,
produced by the lexical grammar from the characters of the expression. Rules marked `fragment` are building blocks of
tokens and never appear as tokens of their own. Inside token rules, `[...]` is a set of characters, where `a-z` is a
range and a backslash escapes the next character, and `~` matches any single character that is not in the following
set. `EOF` stands for the end of the expression.

The grammar below is equivalent to the one the parser is generated from, but rewritten for reading. The original
grammar expresses operator precedence through the order of its alternatives, which is an ANTLR convention. This page
uses one rule per precedence level instead, so the precedence can be read from the rules directly.


## Message Matcher Expressions

A message matcher expression is parsed with `parseMessageMatcher(String)` of a `ProtocolFactory` or of
`MessageMatcherParser`, and with all methods of `Protocol` that accept a matcher expression. The start rule is
`messageMatcher`. It requires the whole input to form one expression, so trailing text after a complete expression is a
syntax error, and so is an empty expression.

```antlr title="Message matcher grammar"
// start rule for parseMessageMatcher(String)
messageMatcher
    : orMatcher EOF
    ;

orMatcher
    : andMatcher ( 'or' andMatcher )*
    ;

andMatcher
    : primaryMatcher ( 'and' primaryMatcher )*
    ;

primaryMatcher
    : 'and' '(' orMatcher ( ',' orMatcher )+ ')'
    | 'or' '(' orMatcher ( ',' orMatcher )+ ')'
    | 'not'? '(' orMatcher ')'
    | matcherAtom
    ;

matcherAtom
    : 'any'
    | 'none'
    | 'throwable' ( '(' QUALIFIED_CLASS_NAME ')' )?
    | tagAtom
    | 'has-param' '(' STRING ')'
    | 'has-param-value' '(' STRING ')'
    | levelKeyword
    | 'level' '(' level ')'
    | 'between' '(' level ',' level ')'
    | 'message' '(' STRING ')'
    | 'in-group' ( '(' STRING ')' )?
    | 'in-group-regex' '(' STRING ')'
    | 'in-root'
    ;

level
    : levelKeyword
    | STRING
    | IDENTIFIER
    ;

levelKeyword
    : 'debug'
    | 'info'
    | 'warn'
    | 'error'
    ;
```

The rules `tagAtom` and `tagName` are shared with tag selector expressions and are listed in the next section.


## Tag Selector Expressions

A tag selector expression is parsed with `parseTagSelector(String)` and with the methods that accept a tag selector
expression, such as `propagate(String)` of `Protocol`. Its grammar has the same structure as the message matcher
grammar. The only difference is the set of atoms: `any`, `none` and the tag atoms.

```antlr title="Tag selector grammar"
// start rule for parseTagSelector(String)
tagSelector
    : orSelector EOF
    ;

orSelector
    : andSelector ( 'or' andSelector )*
    ;

andSelector
    : primarySelector ( 'and' primarySelector )*
    ;

primarySelector
    : 'and' '(' orSelector ( ',' orSelector )+ ')'
    | 'or' '(' orSelector ( ',' orSelector )+ ')'
    | 'not'? '(' orSelector ')'
    | 'any'
    | 'none'
    | tagAtom
    ;

// shared with message matcher expressions
tagAtom
    : 'tag' '(' tagName ')'
    | tagName
    | 'any-of' '(' tagName ( ',' tagName )+ ')'
    | 'all-of' '(' tagName ( ',' tagName )+ ')'
    | 'none-of' '(' tagName ( ',' tagName )+ ')'
    ;

tagName
    : STRING
    | IDENTIFIER
    ;
```

Every tag selector expression is also a valid message matcher expression with the same meaning. The reverse does not
hold, because the level keywords and all other atoms are keywords that `tagName` does not accept.

```java
TagSelector selector = factory.parseTagSelector("ops and not(ui)");
// (tag(ops) and not(tag(ui)))

String keyword = selectorError.apply("debug");
// keyword == "mismatched input 'debug' expecting {'any', 'none', 'not',
// 'tag', 'any-of', 'all-of', 'none-of', 'and', 'or', '(', string,
// identifier}"

TagSelector debugTag = factory.parseTagSelector("'debug'");
// tag(debug): the quoted string is a tag name
```


## Lexical Grammar

The lexer splits an expression into tokens before the parser applies the rules above. Every keyword and punctuation
character in single quotes in the syntactic grammar is a token of its own. The remaining tokens are defined by the
following rules.

```antlr title="Token rules"
// tokens that are not literal keywords or punctuation
STRING
    : '\'' ( ~['\\] | EscapeSequence )* '\''
    | '"' ( ~["\\] | EscapeSequence )* '"'
    ;

QUALIFIED_CLASS_NAME
    : PackageOrClassName ( '.' PackageOrClassName )+
    ;

IDENTIFIER
    : Letter ( '-' | LetterOrDigit )*
    ;

WS
    : [ \t\r\n]+      // skipped, never passed to the parser
    ;

fragment PackageOrClassName
    : Letter LetterOrDigit*
    ;

fragment LetterOrDigit
    : Letter
    | [0-9]
    ;

fragment Letter
    : [a-zA-Z$_]
    | ~[\u0000-\u007F\uD800-\uDBFF]
    ;

fragment EscapeSequence
    : '\\' ["'\\]
    | '\\x' Hex Hex
    | '\\u' Hex Hex Hex Hex
    ;

fragment Hex
    : [0-9a-fA-F]
    ;
```

A letter is an ASCII letter, `$`, `_`, or any code point above U+007F outside the range U+D800 to U+DBFF. This covers
accented letters, letters of other scripts and also symbols such as emoji. A string accepts every character except an
unescaped backslash and its own quote character, including line breaks. The meaning of the escape sequences is
described in [Strings](../matcher/expression-language/lexical-rules.md#strings).

The keywords are `any`, `none`, `not`, `and`, `or`, `debug`, `info`, `warn`, `error`, `level`, `between`,
`throwable`, `tag`, `any-of`, `all-of`, `none-of`, `has-param`, `has-param-value`, `message`, `in-group`,
`in-group-regex` and `in-root`. The punctuation tokens are `(`, `)` and `,`.


### Token Recognition

At each position, the lexer picks the token that matches the longest sequence of characters. If a keyword and an
identifier match the same characters, the keyword wins. Three consequences follow from these two rules.

A keyword is recognized only if it is not followed by further identifier characters. `in-groups`, `any-of-them` and
`warn-level` are therefore identifiers, and thus tag names. For the same reason, `in-group-regex` is a single keyword
and is never read as `in-group` followed by more characters.

A keyword is never an identifier. Wherever the grammar expects `IDENTIFIER`, a keyword is a syntax error, and a tag or
level with the name of a keyword must be written as a string. Keywords are case-sensitive, so `Warn` is an identifier.

A name containing a dot is always a `QUALIFIED_CLASS_NAME` token, even where the parser expects a tag name. Such names
must be quoted when used as a tag. Conversely, `throwable(...)` requires a name with at least one dot, so a class in
the unnamed package cannot be referenced.

```java
MessageMatcher plural = factory.parseMessageMatcher("in-groups");
// tag(in-groups): longer than the keyword in-group

String dotted = matcherError.apply("tag(my.tag)");
// dotted == "expecting tag name": my.tag is a qualified class name

String unnamed = matcherError.apply("throwable(Exception)");
// unnamed == "mismatched input 'Exception' expecting qualified class
// name"
```

Whitespace consists of exactly four characters: space, tab, carriage return and line feed. It separates tokens and is
otherwise ignored, so it is never required between a keyword and a parenthesis. Other space characters, such as the
no-break space U+00A0, are letters according to the `Letter` rule.

/// note | Space Characters From Copied Text
Text copied from word processors or web pages may contain no-break spaces. Inside an expression, such a space joins
the surrounding words into a single identifier instead of separating them.

```java
String joined = matcherError.apply("ops\u00a0and ui");
// joined == "extraneous input 'ui' expecting <EOF>":
// "ops and" with a no-break space is one identifier
```
///


## Operator Precedence

The rules `orMatcher`, `andMatcher` and `primaryMatcher` define three precedence levels, from the most tightly binding
to the least tightly binding:

| Precedence | Constructs                                                  | Associativity |
|------------|-------------------------------------------------------------|---------------|
| 1          | atoms, `( … )`, `not( … )`, `and( … , … )`, `or( … , … )`   | n/a           |
| 2          | `x and y`                                                   | left          |
| 3          | `x or y`                                                    | left          |

Since `and` and `or` are associative, their associativity has no effect on which messages match. Plain parentheses
only group and add no meaning of their own, so `((warn))` is the same matcher as `warn`. `not` is a prefix of a
parenthesized expression rather than an operator, so `not warn` is a syntax error.

The function forms `and(...)` and `or(...)` are primary expressions and can appear anywhere an atom can. They require
at least two arguments, each of which is a complete expression with its own precedence levels.

```java
MessageMatcher precedence = factory.parseMessageMatcher(
    "error or ops and throwable");
// (level(ERROR) or (tag(ops) and throwable))

MessageMatcher nested = factory.parseMessageMatcher(
    "or(error, and(ops, throwable))");
// (level(ERROR) or (tag(ops) and throwable))

MessageMatcher mixed = factory.parseMessageMatcher(
    "and(warn, ops) or in-root");
// ((level(WARN) and tag(ops)) or in-root)

String notError = matcherError.apply("not warn");
// notError == "missing '(' at 'warn'"

String andError = matcherError.apply("and(warn)");
// andError == "mismatched input ')' expecting ','"
```

A function form directly after a binary operator needs care, because whitespace is insignificant. In
`ops and(ui, support)`, the parser reads the binary `and` followed by `(ui, support)`, which is not a valid
parenthesized expression. The intended expression is written as `ops and or(ui, support)` or as
`ops and (ui or support)`.

```java
String binary = matcherError.apply("ops and(ui, support)");
// binary == "mismatched input ',' expecting {'and', 'or', ')'}"

MessageMatcher intended = factory.parseMessageMatcher(
    "ops and or(ui, support)");
// (tag(ops) and (tag(ui) or tag(support)))
```


## Atoms

The following table lists all atoms with the arguments they accept and their programmatic equivalent in
`MessageMatchers`. The column "Tag selector" states whether the atom is also allowed in tag selector expressions. The
semantics of each atom are described in [Matchers and Tag Selectors](../matcher/expression-language/expressions.md).

| Atom                     | Arguments                           | Equivalent                | Tag selector |
|--------------------------|-------------------------------------|---------------------------|--------------|
| `any`                    | none                                | `any()`                   | yes          |
| `none`                   | none                                | `none()`                  | yes          |
| `debug`                  | none                                | `isDebug()`               | no           |
| `info`                   | none                                | `isInfo()`                | no           |
| `warn`                   | none                                | `isWarn()`                | no           |
| `error`                  | none                                | `isError()`               | no           |
| `level(l)`               | one level                           | `is(Level)`               | no           |
| `between(l1, l2)`        | two levels                          | `between(Level, Level)`   | no           |
| `name`                   | identifier or string                | `hasTag(String)`          | yes          |
| `tag(name)`              | identifier or string                | `hasTag(String)`          | yes          |
| `any-of(n1, n2, …)`      | two or more identifiers or strings  | `hasAnyOf(String...)`     | yes          |
| `all-of(n1, n2, …)`      | two or more identifiers or strings  | `hasAllOf(String...)`     | yes          |
| `none-of(n1, n2, …)`     | two or more identifiers or strings  | `hasNoneOf(String...)`    | yes          |
| `throwable`              | none                                | `hasThrowable()`          | no           |
| `throwable(class)`       | qualified class name                | `hasThrowable(Class)`     | no           |
| `has-param('p')`         | string                              | `hasParam(String)`        | no           |
| `has-param-value('p')`   | string                              | `hasParamValue(String)`   | no           |
| `message('id')`          | string                              | `hasMessage(String)`      | no           |
| `in-group`               | none                                | `inGroup()`               | no           |
| `in-group('g')`          | string                              | `inGroup(String)`         | no           |
| `in-group-regex('re')`   | string                              | `inGroupRegex(String)`    | no           |
| `in-root`                | none                                | `inRoot()`                | no           |

A level argument is one of the four level keywords, an identifier or a string. All other names, such as parameter
names, message ids, group names and regular expressions, must be strings, because they may contain characters that
identifiers do not allow. The class of `throwable(...)` is never quoted.

Three factory methods have no expression form: `hasParamValue(String, Object)`, which compares a parameter value,
`inProtocol(Protocol)`, which refers to a protocol instance, and `is(TagSelector)`. A tag selector expression is
already a matcher expression, so the last one is not needed.


## Checks Beyond the Syntax

Some expressions match the grammar but are still rejected. The parser reports these cases with a
`MessageMatcherParserException`, exactly like syntax errors, and marks the offending part of the expression.

A level argument that is one of the keywords `debug`, `info`, `warn` and `error` denotes the corresponding level of
`Level.Shared` directly. An identifier or a string is resolved by name. A
[level resolver](../matcher/expression-language/level-resolver.md), if configured, is asked first. If it does not know
the name, the names of `Level.Shared` are compared, ignoring case. An unknown name is reported as `unknown level`. As a
result, `level(warn)` always means `WARN`, while `level(Warn)` and `level('warn')` are passed to the resolver first.

The first level of `between(...)` must not be more severe than the second one. The class named in `throwable(...)` is
loaded without being initialized and must exist and extend `Throwable`. Nested classes are referenced by their binary
name, with `$` separating the nested class from its enclosing class. The string of `in-group-regex(...)` must be a
valid regular expression in the syntax of `java.util.regex.Pattern`.

```java
String level = matcherError.apply("level('notice')");
// level == "unknown level 'notice'": not a name of Level.Shared

String range = matcherError.apply("between(error, info)");
// range == "lowest level must not be more severe than highest level"

String type = matcherError.apply("throwable(java.lang.String)");
// type == "class not found or not of type Throwable"

String regex = matcherError.apply("in-group-regex('order-[0-9')");
// regex == "invalid regular expression: Unclosed character class"
```

The [Errors](../matcher/expression-language/index.md#errors) section describes how to read the error messages and the
marked expression. All exceptions of the library are listed on the [Error Handling](error-handling.md) page.
