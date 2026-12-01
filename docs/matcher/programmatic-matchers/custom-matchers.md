# Custom Matchers

When no factory method fits, a matcher can be implemented directly. Because `matches(...)` is a generic method, the
implementation must be a class or an anonymous class; a lambda expression cannot implement it. `asJunction()` wraps any
matcher into a junction, so a custom matcher can be combined like the built-in ones.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import java.time.Instant;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

long cutoff = Instant.now().toEpochMilli();

// matches messages added at or after the cutoff time
MessageMatcher recent = new MessageMatcher() {
  @Override
  public <M> boolean matches(Level levelLimit,
                             ProtocolEntry.Message<M> message) {
    return message.getTimeMillis() >= cutoff;
  }
};

protocol.warn().message("Order 1002 has no delivery address");

Junction recentProblems = recent.asJunction().and(isWarn());
boolean found = protocol.matches(recentProblems);
// found == true
```

A custom matcher that tests the level of a message should use the effective level,
`Level.min(message.getLevel(), levelLimit)`, so that it respects level limits like the built-in matchers.
