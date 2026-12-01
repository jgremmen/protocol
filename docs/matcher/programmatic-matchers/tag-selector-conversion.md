# Tag Selector Conversion

[Tag propagation rules](../../core/tags.md#tag-propagation) need a `TagSelector`, a predicate on the tag names of a
message, while querying and formatting need a `MessageMatcher`. The two types overlap for matchers that look only at
tags.

`isTagSelector()` returns `true` for matchers that depend on tags alone. This applies to the tag matchers, to `any()`
and `none()`, and to combinations and negations of such matchers. `asTagSelector()` converts such a matcher into a
`TagSelector` and throws a `MessageMatcherException` for any other matcher. In the opposite direction,
`TagSelector.asMessageMatcher()` and `MessageMatchers.is(TagSelector)` turn a selector into a matcher.

```java
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.exception.MessageMatcherException;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasAnyOf;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Junction staff = hasAnyOf("ops", "support");

boolean convertible = staff.isTagSelector();
// convertible == true

TagSelector selector = staff.asTagSelector();
Junction matcherAgain = is(selector);
// usable for propagation rules and for queries respectively

Junction staffWarnings = staff.and(isWarn());
boolean stillConvertible = staffWarnings.isTagSelector();
// stillConvertible == false: the level is not a tag criterion

String error = "";
try {
  staffWarnings.asTagSelector();
} catch(MessageMatcherException ex) {
  error = ex.getMessage();
}
// error == "matcher is not a pure tag selector"
```
