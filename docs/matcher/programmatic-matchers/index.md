# Programmatic Matchers

Formatting, querying and iterating all need to know which messages to include. The user interface wants the warnings
tagged `ui`, the operations team wants every error with an exception, and a support view wants all messages of one
order. A `MessageMatcher` expresses such a selection as a predicate on messages. The class `MessageMatchers` creates
matchers for all common criteria, and matchers combine with `and(...)`, `or(...)` and `not(...)`.

All factory methods are static methods of `de.sayayi.lib.protocol.matcher.MessageMatchers`. The examples in this
section import them statically.

The [Property Matchers](property-matchers.md) page describes the matchers for levels, tags, parameters, exceptions
and message ids, and the [Structure Matchers](structure-matchers.md) page the matchers for the group a message was
added to. [Custom Matchers](custom-matchers.md) shows how to implement a matcher, and
[Tag Selector Conversion](tag-selector-conversion.md) how matchers and tag selectors are converted into each other.


## The MessageMatcher Interface

`MessageMatcher` declares one abstract method.

```java title="MessageMatcher.java (excerpt)"
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolEntry;

// the method every matcher implements
public interface MessageMatcher
{
  <M> boolean matches(Level levelLimit,
                      ProtocolEntry.Message<M> message);
}
```

The `message` argument provides everything a matcher can test: the level, the tags, the parameters, the exception,
the message id and the protocol or group the message was added to. The `levelLimit` argument is the level limit in
effect for the message, which comes from the [level limits](../../core/groups.md#level-limits) of the enclosing groups.
The effective level of the message is the less severe of `message.getLevel()` and `levelLimit`. The level matchers
compare the effective level, not the stored one.


## Combining Matchers

All factory methods return a `MessageMatcher.Junction`, a matcher with the methods `and(MessageMatcher)` and
`or(MessageMatcher)`. Both return a new junction, so combinations can be chained. `MessageMatchers.not(...)` negates a
matcher. Matchers are immutable, so a combination never changes the matchers it was built from.

```java
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasThrowable;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.not;

// warnings and errors for the user interface
Junction userProblems = hasTag("ui").and(isWarn());

// errors with an exception, or anything for the operations team
Junction opsView = isError().and(hasThrowable()).or(hasTag("ops"));

// everything except internal messages
Junction published = not(hasTag("internal"));

String text = opsView.toString();
// text == "((level(ERROR) and throwable) or tag(ops))"
```

Calls are evaluated from left to right: `a.and(b).or(c)` means "(a and b) or c", and `a.or(b).and(c)` means
"(a or b) and c". There is no precedence between `and` and `or` in method chains. For anything more complex,
intermediate variables make the structure explicit.

`toString()` describes a matcher in the notation of the [expression language](../expression-language/index.md), which
helps when logging the matcher in effect. The text is meant for reading, not for parsing it again. Names are written
without quotes and escapes, so a tag such as `my.tag` or a name that is a keyword appears in a form that the parser
rejects.


## Boolean Matchers

`any()` matches every message and `none()` matches no message. Both are useful as starting values when a matcher is
assembled from optional criteria: `any()` is neutral for `and(...)`, and `none()` is neutral for `or(...)`. The
junctions recognize these values and simplify the result, so `any().and(m)` returns `m` itself.

```java
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import java.util.List;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;

// a filter built from a user's selection of tags
List<String> selectedTags = List.of("ui", "ops");

Junction filter = any();
for(String tag: selectedTags)
  filter = filter.and(hasTag(tag));

String text = filter.toString();
// text == "(tag(ui) and tag(ops))": any() has disappeared
```
