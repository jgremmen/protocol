# Structure Matchers

Structure matchers test where a message was added. `inGroup()` matches messages added to any group.
`inGroup(String)` matches messages added to the group with the given name, and `inGroupRegex(String)` messages added to
a group whose name matches a regular expression. `inRoot()` matches messages added directly to a root protocol, and
`inProtocol(Protocol)` messages added directly to the given protocol or group.

All structure matchers look at the protocol or group a message was added to, and only at that one. A message in a
subgroup of the group "order-1002" does not match `inGroup("order-1002")`, and the messages of a group do not match
`inProtocol(...)` of the enclosing protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inGroup;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inGroupRegex;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inProtocol;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.inRoot;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import started");

ProtocolGroup<String> order = protocol.createGroup("order-1002");
order.info().message("Order read");

ProtocolGroup<String> line = order.createGroup("line-1");
line.warn().message("Quantity exceeds the stock");

int inOrder = protocol.getVisibleEntryCount(inGroup("order-1002"));
// inOrder == 1: "Order read"; the line item is in a subgroup

int inAnyOrder = protocol.getVisibleEntryCount(inGroupRegex("order-\\d+"));
// inAnyOrder == 1: the same message

int inGroups = protocol.getVisibleEntryCount(inGroup());
// inGroups == 2: both messages added to a group

int root = protocol.getVisibleEntryCount(inRoot());
// root == 1: "Import started"

int direct = protocol.getVisibleEntryCount(inProtocol(protocol));
// direct == 1: also "Import started"
```

The groups in this example have no header, so they are flattened and the counts consist of messages only.
`inGroupRegex(...)` requires the regular expression to match the whole group name. An invalid expression is rejected
with a `PatternSyntaxException` when the matcher is created. `inGroup("")` is the same as `inGroup()`.
