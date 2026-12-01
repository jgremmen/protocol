# Querying

An operation often has to react to what it recorded before the protocol is formatted. An import that recorded an
error rolls back its transaction, a user interface shows a warning symbol only if there are warnings for the user,
and a report states how many orders were rejected. Querying answers such questions without formatting the protocol.

Queries use the same `MessageMatcher` predicates as formatting. A query therefore sees exactly the messages that a
formatter with the same matcher would show.


## The ProtocolQueryable Interface

`ProtocolQueryable` declares the two query methods. It is implemented by `Protocol`, and therefore by `ProtocolGroup`,
and by `ProtocolEntry`, the entry type returned when the structure of a protocol is inspected.

`matches(MessageMatcher)` returns `true` if at least one visible message matches the matcher.
`getVisibleEntryCount(MessageMatcher)` returns the number of entries a formatter would show for the matcher, which
includes the headers of visible groups.


## Checking for Messages

`matches(MessageMatcher)` searches the protocol and all its groups. It stops at the first matching message, which
makes it cheaper than counting.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().forTag("ui").message("Import started");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1003");
order.error().forTag("ops").message("Order could not be saved");

boolean failed = protocol.matches(isError());
// failed == true: the error inside the group counts

boolean auditTrail = protocol.matches(hasTag("audit"));
// auditTrail == false

boolean userWarnings = protocol.matches(hasTag("ui").and(isWarn()));
// userWarnings == false: the only ui message is INFO
```


## Counting Visible Entries

`getVisibleEntryCount(MessageMatcher)` counts what a formatter would render: messages that match, plus the headers of
groups that are shown. Groups whose visibility hides their messages contribute accordingly. A `HIDDEN` group adds
nothing, a `SHOW_HEADER_ONLY` group adds its header, and a flattened group adds its messages but no header.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import started");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1002");
order.info().message("3 line items read");
order.warn().message("Delivery address is missing");

int all = protocol.getVisibleEntryCount(any());
// all == 4: one message, the group header and two messages

int warnings = protocol.getVisibleEntryCount(isWarn());
// warnings == 2: the warning and the header, whose level is WARN

order.setVisibility(Visibility.SHOW_HEADER_ONLY);
int headerOnly = protocol.getVisibleEntryCount(any());
// headerOnly == 2: one message and the group header

order.setVisibility(Visibility.HIDDEN);
int hidden = protocol.getVisibleEntryCount(any());
// hidden == 1: only the message outside the group

boolean warningFound = protocol.matches(isWarn());
// warningFound == false: the warning is in the hidden group
```

The last two results show that visibility applies to queries as well. The messages of a hidden group are still in the
protocol, but queries on the protocol do not see them, just as formatters do not show them. Querying the group itself
also takes its visibility into account.


## Level Limits in Queries

A group's [level limit](groups.md#level-limits) caps the level of its messages for queries as well. A matcher sees the
capped level, so an error in a group limited to `WARN` does not satisfy `isError()`.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

ProtocolGroup<String> check = protocol.createGroup();
check
    .setGroupMessage("Plausibility check")
    .setLevelLimit(Level.Shared.WARN);
check.error().message("Unit price differs from the catalog");

boolean error = protocol.matches(isError());
// error == false: the message counts as WARN

boolean warning = check.matches(isWarn());
// warning == true
```


## Queries as Expressions

`Protocol.matches(String)` accepts the matcher as an expression and parses it with the factory's message matcher.
This requires the `protocol-message-matcher` module; without it, the method throws a `MessageMatcherException`. The
[Expression Language](../matcher/expression-language/index.md) page describes the syntax.

```java
// equivalent to matches(isWarn().and(hasTag("ops")))
boolean opsWarnings = protocol.matches("warn and tag(ops)");
// opsWarnings == false
```

The expression is parsed on every call. Code that evaluates the same expression repeatedly can parse it once with
`protocol.getFactory().parseMessageMatcher(...)` and keep the resulting matcher.


## Queries in Application Logic

The results of queries fit directly into the control flow of an operation. The following service imports orders,
rolls back if any error was recorded, and reports the number of warnings for the user.

```java title="OrderImportService.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.util.List;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

public class OrderImportService
{
  private static final StringProtocolFactory FACTORY =
      StringProtocolFactory.createJavaMessageFormatFactory();

  public String importOrders(List<String> orderNumbers)
  {
    Protocol<String> protocol = FACTORY.createProtocol();

    for(String orderNumber: orderNumbers)
    {
      if (orderNumber.isBlank())
        protocol.error().forTag("ui").message("Empty order number");
      else if (orderNumber.startsWith("X"))
      {
        protocol
            .warn()
            .forTag("ui")
            .message("Order {0} is a test order")
            .with("0", orderNumber);
      }
    }

    if (protocol.matches(isError()))
      return "rolled back";

    int warnings =
        protocol.getVisibleEntryCount(hasTag("ui").and(isWarn()));
    return "committed with " + warnings + " warning(s)";
  }

  public static void main(String[] args)
  {
    OrderImportService service = new OrderImportService();

    System.out.println(service.importOrders(List.of("1002", "X17")));
    // prints: committed with 1 warning(s)

    System.out.println(service.importOrders(List.of("1002", " ")));
    // prints: rolled back
  }
}
```

The [Programmatic Matchers](../matcher/programmatic-matchers/index.md) section lists all matchers and explains how
they are combined.
