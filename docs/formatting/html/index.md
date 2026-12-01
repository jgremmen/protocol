---
icon: material/language-html5
---

# HTML Formatter

Web applications show the findings of an operation to the user, often right below the form that started it. The
`HtmlProtocolFormatter` renders a protocol as nested HTML lists. Each message becomes a list item, each group a list
item with a nested list, and CSS classes carry the level and the depth, so a stylesheet decides how the protocol
looks.

The formatter is part of the `protocol-html` module, which needs an HTML escaping library at runtime. The
[Installation](../../getting-started/installation.md#transitive-dependencies) page lists the supported libraries and
shows the dependency declarations.

The pages of this section describe the formatter in detail. [HTML Encoding](encoding.md) explains how message texts
are escaped and how an encoder is chosen. [Customization](customization.md) covers the level classes and the hooks for
additional classes and HTML fragments, and [Font Awesome Icons](font-awesome.md) the variant with icons per level. The
repository contains a stylesheet and scripts for the formatter's output, which [Styling](styling.md) and
[Collapsible Groups](collapsible-groups.md) describe.


## Using the Formatter

`new HtmlProtocolFormatter<>()` uses the encoder from `HtmlEncoder.getInstance()`, and
`new HtmlProtocolFormatter<>(HtmlEncoder)` uses the given one. The formatter is an ordinary protocol formatter, so
`format(...)` needs a matcher.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.html.GuavaHtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.info().message("Import of orders.csv started");

ProtocolGroup<String> order = protocol.createGroup();
order.setGroupMessage("Order 1002");
order.warn().message("Customer name <unknown> is not valid");

protocol.info().message("Import finished");

String html = protocol.format(
    new HtmlProtocolFormatter<>(new GuavaHtmlEncoder()), any());
// the HTML shown below
```

```html title="Output"
<!-- value of html; long list items are wrapped between two tags here,
     the formatter writes each of them on one line -->
<div class="protocol">
  <ul class="depth-0">
    <li class="level-info">
      <span class="message">Import of orders.csv started</span></li>
    <li class="level-warn"><span class="group">Order 1002</span>
      <ul class="depth-1 group">
        <li class="level-warn">
          <span class="message">Customer name &lt;unknown&gt; is not
          valid</span></li>
      </ul>
    </li>
    <li class="level-info">
      <span class="message">Import finished</span></li>
  </ul>
</div>
```


## Output Structure

The formatter wraps the protocol in a `<div class="protocol">` that contains a `<ul class="depth-0">`. Each message is a
complete `<li>` on one line. Its class names the level, and the escaped text is wrapped in a
`<span class="message">`.

A group whose entries are shown becomes an `<li>` whose text is wrapped in a `<span class="group">`. The entries
follow in a `<ul class="depth-N group">` inside that `<li>`, where `N` is the depth of the entries. Every `<ul>`
therefore contains only `<li>` elements, as HTML requires. A group shown with its header only becomes an `<li>` like a
message, with the classes `group-message message` on its span.

Each `<div>`, `<ul>` and opened `<li>` indents its content by two spaces, which keeps the output readable.


## Thread Safety

A formatter instance collects its output in fields and must not be used by several threads at the same time. It can be
reused for sequential formatting runs, because `init(...)` resets its state. The encoder returned by
`HtmlEncoder.getInstance()` is shared and thread safe.
