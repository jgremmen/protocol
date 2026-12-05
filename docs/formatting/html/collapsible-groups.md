# Collapsible Groups

A protocol with many groups, such as one group per order of a large import, is long even if only a few orders have
findings. Collapsible groups let the reader fold away the groups that are not of interest. The
[support directory](styling.md) contains two implementations: ES modules without dependencies and Vue 3 components.
Each comes in a variant for the output of `HtmlProtocolFormatter.WithFontAwesome` and a variant for the output of the
[JSON formatter](../json-formatter.md). All of them require the stylesheets `protocol.css` and
`protocol-collapsible.css`, produce the same markup and work with Font Awesome 4 to 7.


## Behavior

Each group whose entries are shown receives a button in front of its header. Clicking the button collapses or expands
the group; all groups start expanded. A collapsed group hides its entries and shows the number of messages it contains
after its header, for example " (4)". The number includes the messages of nested groups, and a group shown with its
header only counts as one message. While the mouse pointer is over a button, everything the button would collapse is
highlighted.

![A protocol with two collapsed groups and their message counts](../../assets/images/html-collapsible-groups.png)

The screenshot shows the example `examples/05-nested-groups.html` with `protocol-html.js`. The group of
position 1 and the group of customer K-1002 are collapsed and show the number of messages they contain, 2 and 4.

The buttons are `<button>` elements with the attributes `aria-expanded` and `aria-label` ("Collapse group" or "Expand
group"), so they can be operated with the keyboard and are announced by screen readers. Their icons are
[configurable](#icons); by default, they are the Font Awesome 4 icons `fa-minus-square-o` and `fa-plus-square-o`.

The highlighting uses the CSS selector `:has()`, which requires Chrome 105, Safari 15.4, Firefox 121 or later. Older
browsers show the groups without highlighting.


## ES Modules

`javascript/protocol-html.js` is an ES module without external dependencies. `init(root)` makes the groups of all
protocols inside `root` collapsible; without an argument, it processes the whole document. Groups that have been
initialized before are left unchanged, so `init(...)` can be called again after protocols have been added to the page.
`collapseAll(root)` and `expandAll(root)` collapse or expand all groups inside `root`.

```html
<!-- makes all protocols of the page collapsible -->
<link rel="stylesheet" href="css/protocol.css">
<link rel="stylesheet" href="css/protocol-collapsible.css">

<button id="collapse">Collapse all</button>

<script type="module">
  import { init, collapseAll } from './protocol-html.js';

  init();
  document.getElementById('collapse')
          .addEventListener('click', () => collapseAll());
</script>
```


`javascript/protocol-json.js` renders the output of the JSON formatter. `render(container, json)` replaces the content
of `container` with the protocol and makes its groups collapsible; `json` is the JSON text or the parsed array. With
the option `{ collapsible: false }`, the protocol is rendered without buttons. `createProtocolElement(json)` returns
the protocol element without adding it to the page. The module also exports `collapseAll` and `expandAll`, and the
icon configurations of `protocol-icons.js`. The three modules import each other and must be in the same directory.

`parseProtocolJson(json)` of `protocol-json.js` and `parseProtocolHtml(html)` of `protocol-html.js` convert the output
of either formatter into the same tree of entries, which holds the texts, the message counts and the CSS classes of the
markup. `createProtocolElement(...)` and the Vue components render this tree; it can also be used to render protocols
with other frameworks.

```html
<div id="protocol"></div>

<script type="module">
  import { render } from './protocol-json.js';

  const response = await fetch('/orders/1002/protocol');
  render(document.getElementById('protocol'), await response.json());
</script>
```

The markup is the same as that of `HtmlProtocolFormatter.WithFontAwesome`. An entry receives the class `level-`
followed by its `level` property. Properties added by a subclass of the JSON formatter are ignored.

The icon of an entry is selected by its `level-severity`, see [Icons](#icons).


## Icons

Both the level icons of the JSON variants and the icons of the buttons are configurable, so the implementations work
with any Font Awesome version from 4 to 7. Without configuration, they use Font Awesome 4 icons.

- `levelIcons` is an array of entries with a `severity` and the `iconClass` to use. Like the level-to-icon map of
  `HtmlProtocolFormatter.WithFontAwesome`, a message receives the icon of the most severe entry whose severity is not
  above the severity of the message; if no entry matches, the icon has no classes. It applies to JSON only, because
  the HTML formatter writes the level icons into its output.
- `toggleIcons` contains the icon classes of the button of an expanded and of a collapsed group, as
  `{ expanded, collapsed }`.

`init(...)` accepts `toggleIcons`, `render(...)` both and `createProtocolElement(...)` `levelIcons`, each as an
option. Groups that `init(...)` has made collapsible before keep their icons. The Vue components accept the same
values as properties: `ProtocolJsonTree` both, `ProtocolHtmlTree` `toggleIcons`.

`javascript/protocol-icons.js` provides two configurations with both. All icons are part of the free icon set.

| Configuration    | Font Awesome | Level icons                                            | Toggle icons                                  |
|------------------|--------------|--------------------------------------------------------|-----------------------------------------------|
| `FONT_AWESOME_4` | 4            | those of `FA4_LEVEL_ICON_CLASSES`, e.g. `fa fa-times`  | `fa fa-minus-square-o`, `fa fa-plus-square-o` |
| `FONT_AWESOME_5` | 5 to 7       | those of `FA5_LEVEL_ICON_CLASSES`, e.g. `fas fa-times` | `far fa-minus-square`, `far fa-plus-square`   |

Versions 6 and 7 support the class prefixes and icon names of version 5 as aliases, so one configuration serves all
three. Version 5 dropped the outline icons of version 4, such as `fa-minus-square-o`. The icons still look different
in each version, because Font Awesome redraws them for every major version.

```js
import { init } from './protocol-html.js';
import { render, FONT_AWESOME_5 } from './protocol-json.js';

// Font Awesome 5 to 7 icons for a protocol from the HTML formatter
init(document, FONT_AWESOME_5);

// Font Awesome 5 to 7 icons for a protocol from the JSON formatter
render(container, json, FONT_AWESOME_5);

// a ban icon for errors, a check mark for everything below,
// and carets for the buttons
render(container, json, {
  levelIcons: [
    { severity: 400, iconClass: 'fas fa-ban' },
    { severity: -Infinity, iconClass: 'fas fa-check' }
  ],
  toggleIcons: {
    expanded: 'fas fa-caret-down',
    collapsed: 'fas fa-caret-right'
  }
});
```


## Vue Components

`vue/ProtocolHtmlTree.vue`, `vue/ProtocolJsonTree.vue` and `vue/ProtocolEntry.vue` are Vue 3 single-file components.
`ProtocolHtmlTree` receives the HTML produced by the formatter as the property `html`, parses it and renders the
protocol with the same structure and classes, including the buttons. `ProtocolJsonTree` receives the output of the
JSON formatter as the property `protocol`, either as JSON text or as the parsed array, and renders the same markup.
The properties `levelIcons` and `toggleIcons` configure the [icons](#icons). `ProtocolEntry` is used by both
internally.

The components reuse the ES modules: they convert the formatter output with `parseProtocolHtml(...)` and
`parseProtocolJson(...)` and take their default icons from `protocol-icons.js`. They import the modules from
`../javascript/`, so an application copies both directories.

```html
<!-- template of a component that shows a protocol from the server -->
<template>
  <ProtocolHtmlTree :html="protocolHtml"
                    :toggle-icons="icons.toggleIcons" />
</template>

<script>
import ProtocolHtmlTree from './ProtocolHtmlTree.vue';
import { FONT_AWESOME_5 } from '../javascript/protocol-icons.js';

export default {
  components: { ProtocolHtmlTree },
  props: { protocolHtml: String },
  data: () => ({ icons: FONT_AWESOME_5 })
};
</script>
```

In an application with a build step, such as Vite, the components are imported like any other single-file component.
The test page loads them at runtime with vue3-sfc-loader instead. Because vue3-sfc-loader compiles `.js` files as
CommonJS modules, it is configured to leave the ES modules imported by the components to the browser.

The components render message texts and group headers as text, using Vue interpolation. Content added by the
formatter's [prefix and suffix hooks](customization.md#customization-hooks), such as timestamps or badges, is not
rendered by `ProtocolHtmlTree`. Because the texts are not inserted as HTML, the components add no risk of cross-site
scripting.
