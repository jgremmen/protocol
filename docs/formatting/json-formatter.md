---
icon: material/code-json
---

# JSON Formatter

A user interface that displays the findings of an import, a REST endpoint that returns them, and a log pipeline that
indexes them all need the protocol as structured data. The `JsonProtocolFormatter` renders a protocol as a JSON array
without any JSON library. Each message becomes an object, and each group becomes an object with a nested array of
its entries.


## Creating the Formatter

The no-argument constructor creates a formatter for indented, multi-line output. `new JsonProtocolFormatter<>(false)`
creates one for compact output without whitespace. The formatter is an ordinary protocol formatter, so `format(...)`
needs a matcher.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().forTag("audit").message("Import started");

ProtocolGroup<String> order = protocol.createGroup("order-1002");
order.setGroupMessage("Order 1002");
order.warn().forTag("ui").message("Delivery address is missing");

String compact =
    protocol.format(new JsonProtocolFormatter<>(false), any());
// the document on a single line

String pretty = protocol.format(new JsonProtocolFormatter<>(), any());
// the document below, indented by two spaces per level
```

```json title="Output"
// value of pretty; creation times differ from run to run
[
  {
    "creation-time": "2026-12-01T20:04:36.750Z",
    "group": false,
    "group-message": false,
    "level": "info",
    "level-severity": 200,
    "message": "Import started",
    "message-id": "Import started",
    "throwable": false,
    "tags": [
      "audit"
    ]
  },
  {
    "creation-time": "2026-12-01T20:04:36.752Z",
    "group": true,
    "group-message": true,
    "level": "warn",
    "level-severity": 300,
    "message": "Order 1002",
    "message-id": "Order 1002",
    "name": "order-1002",
    "messages": [
      {
        "creation-time": "2026-12-01T20:04:36.753Z",
        "group": false,
        "group-message": false,
        "level": "warn",
        "level-severity": 300,
        "message": "Delivery address is missing",
        "message-id": "Delivery address is missing",
        "throwable": false,
        "tags": [
          "ui"
        ]
      }
    ]
  }
]
```


## Output Structure

The document is an array with one object per entry at the top level of the protocol. A message object has the
following properties.

| Property         | Type    | Content                                                               |
|------------------|---------|-----------------------------------------------------------------------|
| `level`          | string  | the level, see [Levels](#levels)                                      |
| `message`        | string  | the message text, formatted by the factory's message formatter        |
| `group`          | boolean | `false`                                                               |
| `group-message`  | boolean | `true` for a group shown with its header only, otherwise `false`      |
| `creation-time`  | string  | the creation time as an ISO-8601 instant in UTC                       |
| `message-id`     | string  | the message id assigned by the message processor                      |
| `level-severity` | number  | the severity of the level                                             |
| `throwable`      | boolean | `true` if the message has an exception                                |
| `tags`           | array   | the tags without `default`; omitted if there are none, and for groups |

A group whose entries follow becomes an object with `group` and `group-message` set to `true`. It contains `level`,
`message`, `creation-time`, `message-id` and `level-severity` as well, and `name` if the group has a name. The level is
the header level derived from the group's messages. The group's entries follow in the array `messages`, using the same
object format.

The properties of an object are written in alphabetical order, followed by `tags` or `messages`. The exception
itself, the parameters and the time of day in the local time zone are not part of the output; a
[subclass](#customization) can add them.

String values are escaped so that the output consists of ASCII characters only and can be embedded in HTML. Quotes,
backslashes and the control characters with a short escape (`\b`, `\f`, `\n`, `\r`, `\t`) use that escape. The
characters `<`, `>`, `&` and `=`, all other characters below U+0020 and all characters outside the ASCII range are
written as `\uXXXX`. The JSON value can therefore be placed inside an HTML `<script>` element without breaking out of
it. The delete character U+007F is written as it is, which JSON permits.


## Levels

The `level` property contains the level's name in lowercase, such as `"warn"`. The name is the result of the level's
`toString()` method, converted independently of the default locale. Levels whose class does not override `toString()`,
such as lambdas, have no name; for them, the property contains the severity as a string, such as `"250"`. The
`level-severity` property always contains the severity as a number.


## Customization

The formatter can be subclassed. Four protected methods control the content of the objects, while the structure of
the document stays fixed.

`decorateMessageEntries(MessageEntry, Map)` receives a sorted map that already contains `level`, `message` and `group`,
and adds the remaining properties of a message object. `decorateGroupEntries(GroupStartEntry, Map)` does the same for
group objects. An override can add, replace or remove properties. The values must be `null`, a `Boolean`, a
`CharSequence` or a `Number`. Numbers are written as whole numbers, so fractions are lost, and values of other types
produce invalid JSON.

`extractTagNames(MessageEntry)` returns the tags written to `tags`, or `null` to omit the property. The default
removes `default` and returns `null` if no tag remains. `levelToString(Level)` returns the value of `level`.

```java title="OrderJsonFormatter.java"
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;

import java.util.Map;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

// adds the order number and the exception message, and writes
// the level in upper case
public class OrderJsonFormatter extends JsonProtocolFormatter<String>
{
  public OrderJsonFormatter() {
    super(false);
  }

  @Override
  protected void decorateMessageEntries(MessageEntry<String> message,
                                        Map<String,Object> entries)
  {
    super.decorateMessageEntries(message, entries);

    entries.remove("message-id");
    entries.put("order", message.getParameterValues().get("order"));

    if (message.getThrowable() != null)
      entries.put("error", message.getThrowable().getMessage());
  }

  @Override
  protected String levelToString(Level level) {
    return super.levelToString(level).toUpperCase();
  }

  public static void main(String[] args)
  {
    Protocol<String> protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol
        .error(new IllegalStateException("table locked"))
        .message("Order could not be saved")
        .with("order", "1003");

    System.out.println(
        protocol.format(new OrderJsonFormatter(), any()));
    // prints (on one line, wrapped here):
    // [{"creation-time":"2026-12-01T20:04:37.102Z",
    //   "error":"table locked","group":false,"group-message":false,
    //   "level":"ERROR","level-severity":400,
    //   "message":"Order could not be saved","order":"1003",
    //   "throwable":true}]
  }
}
```


## Displaying in a Browser

The [support directory](html/styling.md) of the repository contains an ES module and a Vue 3 component that render the
output of the JSON formatter as a tree with [collapsible groups](html/collapsible-groups.md). They produce the same
markup as the HTML formatter, so the same stylesheets apply, and their [icons](html/collapsible-groups.md#icons) can
be configured for Font Awesome 4 to 7.


## Thread Safety

A formatter instance collects its output in fields and must not be used by several threads at the same time. It can be
reused for sequential formatting runs, because `init(...)` resets its state.
