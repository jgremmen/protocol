# Font Awesome Icons

`HtmlProtocolFormatter.WithFontAwesome` places a [Font Awesome](https://fontawesome.com) icon before every message and
group header, chosen by level. It uses the list layout of Font Awesome: the class `fa-ul` on every `<ul>` and a
`<span class="fa-li">` with the icon before each text.

The constructor takes a map from levels to the CSS classes of the icon, given as a collection because Font Awesome
needs several classes per icon. For a message, the formatter chooses the entry with the most severe level that does
not exceed the message's level. A message below all levels of the map gets an icon element without classes. Two maps
are predefined: `FA4_LEVEL_ICON_CLASSES` for Font Awesome 4 and `FA5_LEVEL_ICON_CLASSES` for Font Awesome 5. They
assign icons to `ERROR`, `WARN`, `INFO`, `DEBUG` and `LOWEST`.

The icon classes are subject to the same restriction as all
[class names](customization.md#customization-hooks) the formatter writes: ASCII letters, digits, `_` and `-`. The
constructor checks them and rejects an invalid name with an `IllegalArgumentException`, so a misconfigured map fails
where it is created rather than when the first protocol is formatted. `null` and empty names are skipped.

```java
import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.html.GuavaHtmlEncoder;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter;

import java.util.List;
import java.util.Map;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;

Protocol<String> protocol = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();

protocol.add(() -> 250).message("Order 1002 uses an old tariff");
protocol.debug().message("Order 1003 read");

Map<Level,List<String>> icons = Map.of(
    Level.Shared.WARN, List.of("fas", "fa-bell"),
    Level.Shared.INFO, List.of("fas", "fa-check"));

String html = protocol.format(
    new HtmlProtocolFormatter.WithFontAwesome<>(
        new GuavaHtmlEncoder(), icons),
    any());
// <div class="protocol">
//   <ul class="depth-0 fa-ul">
//     <li class="level-250">
//       <span class="fa-li"><i class="fas fa-check"></i></span>
//       <span class="message">Order 1002 uses an old tariff</span></li>
//     <li class="level-debug">
//       <span class="fa-li"><i></i></span>
//       <span class="message">Order 1003 read</span></li>
//   </ul>
// </div>
// (each list item is a single line; they are wrapped here)
```

The predefined maps can be used directly, for example
`new HtmlProtocolFormatter.WithFontAwesome<>(HtmlProtocolFormatter.WithFontAwesome.FA5_LEVEL_ICON_CLASSES)`. The page
must load the Font Awesome stylesheet of the matching version for the icons to appear.

Subclasses can change the icon markup by overriding `htmlPart(Set<String>)`, which receives the icon classes and
returns the HTML fragment. `getIconClassName(GenericMessageWithLevel)` returns the classes for a message and can be
overridden for a different icon selection. The returned set is unmodifiable and keeps the order of the classes in the
map, so a subclass cannot change the configured icons by accident.
