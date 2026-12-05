# Groups

An import of fifty orders produces a few messages per order. In a flat list, the reader has to work out which message
belongs to which order. A `ProtocolGroup` collects the messages of one order under a header such as "Order 1002", and
formatters render the group as a nested structure: an indented subtree, a nested JSON array or a nested HTML list.

`ProtocolGroup` extends `Protocol`. Everything that works on a protocol also works on a group: adding messages,
setting parameters, defining tag propagation rules, creating subgroups, querying and formatting. On top of that, a
group has a header message, a name, a visibility and a level limit.


## Creating Groups

`createGroup()` creates a new, empty group as the last entry of the protocol or group it is called on. Messages are
added to the group with the same builder methods as on a protocol.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

protocol.info().message("Import started");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order {0}").with("0", "1002");
order.info().message("3 line items read");
order.warn().message("Delivery address is missing");

protocol.info().message("Import finished");

String tree = protocol.toStringTree();
// ■──Import started  {level=INFO,tags=[default]}
// │
// ├──Order 1002  {level=WARN}
// │  │
// │  ├──3 line items read  {level=INFO,tags=[default]}
// │  │
// │  └──Delivery address is missing  {level=WARN,tags=[default]}
// │
// └──Import finished  {level=INFO,tags=[default]}
```

Entries keep the order in which they were added. The group was created after the first message and before the last
one, so it appears between them.


## Group Names

A group can have a name that identifies it within the protocol. `createGroup(String)` creates a group and sets its
name, `setName(String)` sets or replaces the name later, and `getName()` returns it. A group created without a name
returns `null`.

Names are unique within the whole hierarchy of a root protocol, across all groups at all depths. A name that is
already used by another group is rejected with a `ProtocolException`, even if that group is in a different branch.
`createGroup(String)` checks the name before it creates the group, so a rejected name leaves the protocol unchanged.
Names derived from data are most prone to such collisions: the first line item of every order would be named `line-1`.
Prefixing the name with the kind of group and including the identifier of the enclosing group, as in `order-1002` and
`line-1002-1`, keeps the names apart.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> order = protocol.createGroup("order-1002");
ProtocolGroup<String> line = order.createGroup("line-1");

try {
  protocol.createGroup("line-1");
} catch(ProtocolException ex) {
  // the name is already used by a group further down
}

String message = "";
try {
  line.setName("order-1002");
} catch(ProtocolException ex) {
  message = ex.getMessage();
}
// message == "group name 'order-1002' must be unique"
// line keeps its name "line-1"
```

Setting the name to `null` or to an empty string removes the name. The name becomes available again for another
group.

```java
line.setName(null);
// line.getName() == null

ProtocolGroup<String> other = protocol.createGroup("line-1");
// succeeds, because "line-1" is no longer in use
```


## Finding Groups

`getGroupByName(String)` searches the groups below a protocol or group, at any depth, and returns an `Optional`. When
it is called on a group, the group itself is included in the search.

`forEachGroupByRegex(String, Consumer)` passes every group whose name matches a regular expression to an action. The
expression must match the whole name. Like `getGroupByName(...)`, the method includes the group it is called on. It
visits the groups depth first and passes a group to the action after its subgroups. An empty expression is rejected
with a `ProtocolException`, and an invalid one with a `PatternSyntaxException`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> order = protocol.createGroup("order-1002");
order.createGroup("line-1");
order.createGroup("line-2");
protocol.createGroup("order-1003");

Optional<ProtocolGroup<String>> line =
    protocol.getGroupByName("line-2");
// line.isPresent() == true

Optional<ProtocolGroup<String>> missing =
    protocol.getGroupByName("order-1004");
// missing.isPresent() == false

List<String> orders = new ArrayList<>();
protocol.forEachGroupByRegex(
    "order-\\d+", group -> orders.add(group.getName()));
// orders == [order-1002, order-1003]
```

`groupIterator()` and `groupSpliterator()` return only the direct child groups of a protocol or group, in the order
they were created. The spliterator reports the characteristics `ORDERED`, `DISTINCT` and `NONNULL`.

```java
import de.sayayi.lib.protocol.ProtocolGroup;

import java.util.List;
import java.util.stream.StreamSupport;

List<String> children = StreamSupport
    .stream(order.groupSpliterator(), false)
    .map(ProtocolGroup::getName)
    .toList();
// children == [line-1, line-2]
```


## Header Messages

The header message describes the group as a whole. Formatters render it as the parent node of the group's entries,
as the `message` property of a JSON group object or as the text of a nested HTML list.

`setGroupMessage(String)` sets the header. The text is processed by the factory's message processor, exactly like the
text passed to `message(...)`. The method returns a `ProtocolGroup.MessageParameterBuilder`, which accepts parameters
for the header and is at the same time the group itself. Visibility and level limit can therefore be set in the same
chain.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;

ProtocolGroup<String> batch = protocol
    .createGroup("batch-7")
    .setGroupMessage("Batch {0} with {1} orders")
    .with("0", 7)
    .with("1", 50)
    .setVisibility(Visibility.SHOW_HEADER_ALWAYS)
    .setLevelLimit(Level.Shared.WARN);
// a group with header "Batch 7 with 50 orders", always shown,
// whose messages count as warnings at most
```

A header has no level of its own. When a protocol is formatted, the header receives the highest level among the
visible messages of the group, limited by the group's level limit. A group with an error shows its header as an error,
so the severity of the group is visible even when the group is collapsed. Headers have no tags and no exception.

`removeGroupMessage()` removes the header. Without a header, the group is displayed differently, as the next section
explains.


## Visibility

A group's visibility decides what a formatter shows of it: the header, the entries, both or nothing. The visibility is
set with `setVisibility(Visibility)` and read with `getVisibility()`. A new group has the visibility
`SHOW_HEADER_IF_NOT_EMPTY`.

The following sections show each visibility with the same scenario: an import whose protocol contains a message
before and after the group.


### SHOW_HEADER_IF_NOT_EMPTY

The header is shown if the group contains at least one message that is visible for the current matcher. A group that is
empty, or whose messages are all excluded by the matcher, does not appear at all. This default suits groups that may
or may not receive messages, such as one group per order.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1002");
order.info().message("3 line items read");

String warnings = protocol.format(
    new de.sayayi.lib.protocol.formatter.JsonProtocolFormatter<>(),
    isWarn());
// warnings == "[]": the group is left out, because no message
// is a warning

order.warn().message("Delivery address is missing");

String tree = protocol.toStringTree();
// ■──Order 1002  {level=WARN}
//    │
//    ├──3 line items read  {level=INFO,tags=[default]}
//    │
//    └──Delivery address is missing  {level=WARN,tags=[default]}
```


### SHOW_HEADER_ALWAYS

The header is shown even if the group has no visible messages. A section title or a status line that must always
appear uses this visibility. A header without visible messages, because the group is empty or because the matcher
excludes all of its messages, is shown with the level `LOWEST`.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol
    .createGroup()
    .setGroupMessage("Compliance checks")
    .setVisibility(Visibility.SHOW_HEADER_ALWAYS);

String tree = protocol.toStringTree();
// ■──Compliance checks  {level=LOWEST,tags=[]}
```


### SHOW_HEADER_ONLY

Only the header is shown, never the messages. The group acts as a summary line whose level is derived from the
messages that match the matcher. The header is shown for every matcher, with the level `LOWEST` if no message
matches. The messages stay in the protocol, but formatters and queries do not see them: `matches(...)` ignores them,
and `getVisibleEntryCount(...)` counts the header only. Switching the visibility makes them visible again.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> lines = protocol.createGroup();
lines
    .setGroupMessage("3 line items checked")
    .setVisibility(Visibility.SHOW_HEADER_ONLY);
lines.debug().message("Line 1 is valid");
lines.debug().message("Line 2 is valid");
lines.warn().message("Line 3 has a zero quantity");

String tree = protocol.toStringTree();
// ■──3 line items checked  {level=WARN,tags=[]}
```


### FLATTEN

The header is not shown, and the messages appear as if they had been added to the enclosing protocol. A group used
only to structure code, for example to apply a level limit or tag propagation rules to a part of the operation, can be
made invisible this way.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import started");

ProtocolGroup<String> steps = protocol.createGroup();
steps
    .setGroupMessage("Internal steps")
    .setVisibility(Visibility.FLATTEN);
steps.info().message("File decoded");
steps.warn().message("2 empty lines skipped");

protocol.info().message("Import finished");

String tree = protocol.toStringTree();
// ■──Import started  {level=INFO,tags=[default]}
// │
// ├──File decoded  {level=INFO,tags=[default]}
// │
// ├──2 empty lines skipped  {level=WARN,tags=[default]}
// │
// └──Import finished  {level=INFO,tags=[default]}
```


### FLATTEN_ON_SINGLE_ENTRY

The group is shown with its header if it contains more than one visible entry, and flattened if it contains exactly
one. A visible subgroup counts as one entry, and a flattened subgroup contributes its own entries. A group without
visible entries does not appear. An order with a single finding is then shown as one line, while an order with
several findings gets its own subtree.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> order1002 = protocol.createGroup();
order1002
    .setGroupMessage("Order 1002")
    .setVisibility(Visibility.FLATTEN_ON_SINGLE_ENTRY);
order1002.info().message("Order 1002 imported");

ProtocolGroup<String> order1003 = protocol.createGroup();
order1003
    .setGroupMessage("Order 1003")
    .setVisibility(Visibility.FLATTEN_ON_SINGLE_ENTRY);
order1003.info().message("3 line items read");
order1003.warn().message("Delivery address is missing");

String tree = protocol.toStringTree();
// ■──Order 1002 imported  {level=INFO,tags=[default]}
// │
// └──Order 1003  {level=WARN}
//    │
//    ├──3 line items read  {level=INFO,tags=[default]}
//    │
//    └──Delivery address is missing  {level=WARN,tags=[default]}
```


### HIDDEN

Neither the header nor the messages are shown. The messages are still part of the protocol, but every formatter and
every count ignores them. This visibility suits diagnostic details that are only needed in special situations: the
visibility can be switched back before formatting.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> internals = protocol.createGroup();
internals
    .setGroupMessage("Cache statistics")
    .setVisibility(Visibility.HIDDEN);
internals.debug().message("Hit ratio 0.92");

int visible = protocol.getVisibleEntryCount(any());
// visible == 0
```

`Visibility.isShowEntries()` returns `false` for `SHOW_HEADER_ONLY` and `HIDDEN`, the two visibilities that never
show the group's messages.


## Effective Visibility

Most visibilities show a header, but a header can only be shown if the group has one. For a group without a header
message, the visibility is therefore replaced by an effective visibility, which `getEffectiveVisibility()` returns.
Formatting, iteration and queries always use the effective visibility.

| Visibility                 | Effective visibility without header |
|----------------------------|-------------------------------------|
| `SHOW_HEADER_ALWAYS`       | `FLATTEN`                           |
| `SHOW_HEADER_IF_NOT_EMPTY` | `FLATTEN`                           |
| `FLATTEN_ON_SINGLE_ENTRY`  | `FLATTEN`                           |
| `FLATTEN`                  | `FLATTEN`                           |
| `SHOW_HEADER_ONLY`         | `HIDDEN`                            |
| `HIDDEN`                   | `HIDDEN`                            |

The rule behind the table is simple. A visibility that shows the messages flattens them into the enclosing protocol,
and a visibility that shows nothing but the header shows nothing at all. With a header, the effective visibility is
the configured one. `Visibility.forAbsentHeader()` performs the same mapping for a single value.

```java
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;

ProtocolGroup<String> group = protocol
    .createGroup()
    .setVisibility(Visibility.SHOW_HEADER_ALWAYS);

Visibility withoutHeader = group.getEffectiveVisibility();
// withoutHeader == FLATTEN

group.setGroupMessage("Batch results");

Visibility withHeader = group.getEffectiveVisibility();
// withHeader == SHOW_HEADER_ALWAYS
```

As a consequence, a group without a header never produces an empty header line. A group created only to organize code
shows its messages as part of the enclosing protocol, whatever visibility it has, unless the visibility is
`SHOW_HEADER_ONLY` or `HIDDEN`.


## Level Limits

Some parts of an operation must not escalate the result of the whole operation. An optional plausibility check might
find problems that are worth a warning but never an error, even if its code reports them as errors. A level limit caps
the level of all messages in a group.

`setLevelLimit(Level)` sets the limit, and `getLevelLimit()` returns it. The default limit is `Level.Shared.HIGHEST`,
which caps nothing. A message whose level is above the limit is formatted, queried and iterated as if it had the level
of the limit. The message itself is not changed.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> check = protocol.createGroup();
check
    .setGroupMessage("Plausibility check")
    .setLevelLimit(Level.Shared.WARN);
check.error().message("Unit price differs from the catalog");

boolean failed = protocol.matches(isError());
// failed == false: the error counts as a warning

String tree = protocol.toStringTree();
// ■──Plausibility check  {level=WARN}
//    │
//    └──Unit price differs from the catalog  {level=WARN,tags=[default]}
```

Level limits of nested groups combine. A message is capped by the lowest limit of all groups that contain it, so a
subgroup cannot raise the limit set by an enclosing group. This applies when the protocol or an enclosing group is
queried, iterated or formatted. A subgroup that is queried, iterated or formatted on its own is not affected by the
limits of its enclosing groups. `getLevelLimit()` returns the limit set on the group itself. The header level of a
group is capped by its limit as well.


## Nested Groups

Groups can be nested to any depth by calling `createGroup()` on a group. Each subgroup has its own header, name,
visibility, level limit, parameters and tag propagation rules. Parameters and propagation rules of enclosing groups
apply to the subgroup as well.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

Protocol<String> protocol = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();

ProtocolGroup<String> order = protocol.createGroup("order-1002");
order.setGroupMessage("Order {0}").with("0", "1002");

ProtocolGroup<String> line = order.createGroup("line-1");
line.setGroupMessage("Line item {0}").with("0", 1);
line.warn().message("Quantity exceeds the stock");

order.info().message("Order 1002 imported");

String tree = protocol.toStringTree();
// ■──Order 1002  {level=WARN}
//    │
//    ├──Line item 1  {level=WARN}
//    │  │
//    │  └──Quantity exceeds the stock  {level=WARN,tags=[default]}
//    │
//    └──Order 1002 imported  {level=INFO,tags=[default]}
```


## Groups in Formatting and Iteration

Formatters do not see groups directly. They receive a sequence of entries, and a group contributes structural entries
to that sequence: a group start entry before its messages and a group end entry after them, or a single group message
entry if only the header is visible. The visibility and the level limit determine which entries a group produces. The
[Iterating and Streaming](../formatting/iterating.md) page describes the entries and their order.

`isHeaderVisible(MessageMatcher)` tells whether a group's header would appear for a given matcher, which helps
custom code that renders groups itself.
