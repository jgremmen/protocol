# Iterating and Streaming

A formatter receives the entries of a protocol through callbacks. Sometimes it is simpler to pull the entries
instead: a test that checks the structure of a protocol, a converter that maps entries to objects of a user interface
framework, or code that collects statistics. `Protocol.iterator(MessageMatcher)` returns the same entries that a
formatter receives, in the same order, as a `ProtocolIterator`. `spliterator(...)` and `stream(...)` provide them
for the Java stream API.


## The Entry Sequence

Iterating a protocol yields a sequence of `DepthEntry` objects. The sequence always starts with a `ProtocolStart`
entry and ends with a `ProtocolEnd` entry. In between, each visible entry of the protocol appears once, in the order
in which it was added.

A message produces a `MessageEntry`. A group whose header and entries are shown produces a `GroupStartEntry`, followed
by the entries of the group and a `GroupEndEntry`. A group shown with its header only produces a `GroupMessageEntry`,
which is a `MessageEntry` as well. Flattened groups produce no entries of their own; their messages appear in the
enclosing level. Hidden groups produce nothing. The matcher, the visibility and the level limits are applied exactly
as for [formatting](protocol-formatter.md).

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;
import de.sayayi.lib.protocol.ProtocolIterator;
import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupMessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import started");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1002");
order.info().message("Order read");

ProtocolGroup<String> lines = order.createGroup();
lines.setGroupMessage("Line items");
lines.warn().message("Line 3 has a zero quantity");

ProtocolGroup<String> check = order.createGroup();
check
    .setGroupMessage("Address check passed")
    .setVisibility(Visibility.SHOW_HEADER_ONLY);
check.debug().message("Street found");

protocol.info().message("Import finished");

StringBuilder outline = new StringBuilder();

for(ProtocolIterator<String> iterator = protocol.iterator(any());
    iterator.hasNext();)
{
  DepthEntry<String> entry = iterator.next();
  String text = switch(entry) {
    case ProtocolStart<String> start -> "start";
    case ProtocolEnd<String> end -> "end";
    case GroupStartEntry<String> group ->
        "group " + group.getGroupMessage().getMessage();
    case GroupEndEntry<String> end -> "group end";
    case GroupMessageEntry<String> header ->
        "header " + header.getMessage();
    case MessageEntry<String> message ->
        "message " + message.getMessage();
  };

  outline.append(entry.getDepth()).append(' ').append(text)
         .append('\n');
}
// outline contains:
// 0 start
// 0 message Import started
// 1 group Order 1002
// 1 message Order read
// 2 group Line items
// 2 message Line 3 has a zero quantity
// 2 group end
// 1 header Address check passed
// 1 group end
// 0 message Import finished
// 0 end
```

The entry types form a sealed hierarchy, so a `switch` over a `DepthEntry` that covers `ProtocolStart`, `ProtocolEnd`,
`GroupStartEntry`, `GroupEndEntry` and `MessageEntry` is exhaustive and needs no `default` branch. A case for
`GroupMessageEntry` must come before the case for `MessageEntry`, because it is a subtype.


## Entry Types

All entry types are interfaces. The diagram shows how they relate and the methods that each of them adds.

<div>
<svg xmlns="http://www.w3.org/2000/svg" class="iterator-entries" viewBox="0 0 880 550"
     style="width: 100%; max-width: 880px; height: auto;"
     font-family="Roboto, 'trebuchet ms', verdana, arial, sans-serif" role="img" aria-labelledby="iterator-entries-title">
  <title id="iterator-entries-title">Entry types of ProtocolIterator</title>
  <style>
    .iterator-entries .box { fill: #ececff; stroke-width: 2px; }
    .iterator-entries .pink { stroke: #ff99ff; }
    .iterator-entries .orange { stroke: #ffaa33; }
    .iterator-entries .green { stroke: #3bcc00; }
    .iterator-entries text { fill: var(--md-default-fg-color, #333); }
    .iterator-entries .name { font-size: 14px; font-weight: bold; text-anchor: middle; }
    .iterator-entries .member { font-size: 12.5px; }
    .iterator-entries .edge,
    .iterator-entries .head {
      fill: none; stroke: var(--md-default-fg-color--light, #333); stroke-width: 1.2px;
    }
    [data-md-color-scheme="slate"] .iterator-entries .box { fill: var(--md-code-bg-color, #2a2d3e); }
  </style>
  <!-- inheritance edges (drawn first, so boxes cover the line ends) -->
  <!-- ProtocolStart, BoundedDepthEntry, ProtocolEnd, GroupEndEntry -> DepthEntry -->
  <polyline class="edge" points="105,140 105,110 770,110 770,360"/>
  <polyline class="edge" points="320,210 320,110"/>
  <polyline class="edge" points="625,140 625,110"/>
  <polyline class="edge" points="437,110 437,92"/>
  <polygon class="head" points="437,80 430,92 444,92"/>
  <!-- MessageEntry, GroupStartEntry -> BoundedDepthEntry -->
  <polyline class="edge" points="220,360 220,330 420,330 420,360"/>
  <polyline class="edge" points="320,330 320,300"/>
  <polygon class="head" points="320,288 313,300 327,300"/>
  <!-- MessageEntry -> Protocol.Message -->
  <polyline class="edge" points="100,360 100,254"/>
  <polygon class="head" points="100,242 93,254 107,254"/>
  <!-- GroupStartEntry -> Protocol.Group -->
  <polyline class="edge" points="560,360 560,300"/>
  <polygon class="head" points="560,288 553,300 567,300"/>
  <!-- GroupMessageEntry -> MessageEntry -->
  <polyline class="edge" points="160,470 160,432"/>
  <polygon class="head" points="160,420 153,432 167,432"/>
  <!-- row 1 -->
  <rect class="box pink" x="342" y="20" width="190" height="60"/>
  <line class="pink" x1="342" y1="52" x2="532" y2="52" stroke-width="2"/>
  <text class="name" x="437" y="41">DepthEntry</text>
  <text class="member" x="352" y="70">getDepth() int</text>
  <!-- row 2 -->
  <rect class="box orange" x="40" y="140" width="130" height="32"/>
  <text class="name" x="105" y="161">ProtocolStart</text>
  <rect class="box orange" x="560" y="140" width="130" height="32"/>
  <text class="name" x="625" y="161">ProtocolEnd</text>
  <!-- row 3 -->
  <rect class="box green" x="20" y="210" width="160" height="32"/>
  <text class="name" x="100" y="231">Protocol.Message</text>
  <rect class="box pink" x="225" y="210" width="190" height="78"/>
  <line class="pink" x1="225" y1="242" x2="415" y2="242" stroke-width="2"/>
  <text class="name" x="320" y="231">BoundedDepthEntry</text>
  <text class="member" x="235" y="260">isFirst() boolean</text>
  <text class="member" x="235" y="278">isLast() boolean</text>
  <rect class="box orange" x="440" y="210" width="250" height="78"/>
  <line class="orange" x1="440" y1="242" x2="690" y2="242" stroke-width="2"/>
  <text class="name" x="565" y="231">Protocol.Group</text>
  <text class="member" x="450" y="260">getName() String</text>
  <text class="member" x="450" y="278">getGroupMessage() GenericMessage</text>
  <!-- row 4 -->
  <rect class="box green" x="60" y="360" width="200" height="60"/>
  <line class="green" x1="60" y1="392" x2="260" y2="392" stroke-width="2"/>
  <text class="name" x="160" y="381">MessageEntry</text>
  <text class="member" x="70" y="410">isGroupMessage() boolean</text>
  <rect class="box orange" x="360" y="360" width="300" height="78"/>
  <line class="orange" x1="360" y1="392" x2="660" y2="392" stroke-width="2"/>
  <text class="name" x="510" y="381">GroupStartEntry</text>
  <text class="member" x="370" y="410">getGroupMessage() GenericMessageWithLevel</text>
  <text class="member" x="370" y="428">getMessageCount() int</text>
  <rect class="box orange" x="700" y="360" width="140" height="32"/>
  <text class="name" x="770" y="381">GroupEndEntry</text>
  <!-- row 5 -->
  <rect class="box green" x="60" y="470" width="200" height="60"/>
  <line class="green" x1="60" y1="502" x2="260" y2="502" stroke-width="2"/>
  <text class="name" x="160" y="491">GroupMessageEntry</text>
  <text class="member" x="70" y="520">getName() String</text>
</svg>
</div>

`DepthEntry` is the common supertype, with `getDepth()` as its only method. `ProtocolStart`, `ProtocolEnd` and
`GroupEndEntry` add nothing to it.

`BoundedDepthEntry` adds `isFirst()` and `isLast()`, which tell whether the entry is the first or the last visible
entry at its level. `MessageEntry` and `GroupStartEntry` are bounded entries.

`MessageEntry` is also a `Protocol.Message` and provides the level, the internal message, the message id, the creation
time, the parameter values, the tags and the exception. `isGroupMessage()` returns `true` for a `GroupMessageEntry`,
which additionally provides the group name through `getName()`. Its tags are empty and it has no exception.

`GroupStartEntry` is also a `Protocol.Group` and provides `getName()` for the group name and `getGroupMessage()` for
the header. The header is a `GenericMessageWithLevel` with the derived header level. `getMessageCount()` returns the
number of visible entries at the depth of the group's entries, at least 1. A nested group shown with its header counts
as one entry, while a flattened nested group contributes each of its entries.

All entry types are interfaces of `ProtocolIterator`. Their implementations belong to the library, and the interfaces
cannot be implemented elsewhere.


## Depths and Positions

Entries of the root protocol have depth 0. The entries of a group have a depth one higher than the level the group
appears in. A `GroupStartEntry` and its `GroupEndEntry` have the depth of the group's entries, although the header is
displayed at the enclosing level. A `GroupMessageEntry` has the depth of its siblings, because the group does not open
a new level. `ProtocolStart` and `ProtocolEnd` have depth 0.

`isFirst()` and `isLast()` refer to the visible entries of a level. Entries removed by the matcher or by visibility
do not count, so the flags are reliable for drawing tree connectors or placing separators.

When a group is iterated or formatted on its own, the sequence still starts with `ProtocolStart` and ends with
`ProtocolEnd`, and the group's own header is the first entry after `ProtocolStart`.


## Streams

`spliterator(MessageMatcher)` returns a spliterator over the same entries, and `stream(MessageMatcher)` a sequential
stream. The spliterator is ordered, contains no duplicates and no `null` values, and does not know its size in
advance. Streams are convenient for statistics and conversions.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;

import java.util.Map;
import java.util.stream.Collectors;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Map<Level,Long> countByLevel = protocol
    .stream(any())
    .filter(entry -> entry instanceof MessageEntry<String> message && 
                     !message.isGroupMessage())
    .map(entry -> ((MessageEntry<String>)entry).getLevel())
    .collect(Collectors.groupingBy(
        level -> level, Collectors.counting()));
// countByLevel maps INFO to 3 and WARN to 1; the debug message is in
// the header-only group, and the header itself is filtered out
```

The levels of the entries are effective levels: for a message in a group with a level limit, `getLevel()` returns the
capped level.


## Iterating Group Structure

The entry sequence reflects what a formatter would show. To walk the groups of a protocol regardless of their
visibility and of a matcher, `groupIterator()` and `groupSpliterator()` return the direct child groups of a protocol or
group. The [Groups](../core/groups.md#finding-groups) page describes them.
