# Collapsible Groups

A protocol with many groups, such as one group per order of a large import, is long even if only a few orders have
findings. Collapsible groups let the reader fold away the groups that are not of interest. The
[support directory](styling.md) contains three implementations: an ES module without dependencies, a jQuery plugin and
Vue 3 components. All three require the stylesheets `protocol.css` and `protocol-collapsible.css`, work on the output
of `HtmlProtocolFormatter.WithFontAwesome` with the Font Awesome 4 icons, and produce the same markup.


## Behavior

Each group whose entries are shown receives a button in front of its header. Clicking the button collapses or expands
the group; all groups start expanded. A collapsed group hides its entries and shows the number of messages it contains
after its header, for example " (4)". The number includes the messages of nested groups, and a group shown with its
header only counts as one message. While the mouse pointer is over a button, everything the button would collapse is
highlighted.

![A protocol with two collapsed groups and their message counts](../../assets/images/html-collapsible-groups.png)

The screenshot shows the example `examples/05-nested-groups.html` with `protocol-collapsible.js`. The group of
position 1 and the group of customer K-1002 are collapsed and show the number of messages they contain, 2 and 4.

The buttons are `<button>` elements with the attributes `aria-expanded` and `aria-label` ("Collapse group" or "Expand
group"), so they can be operated with the keyboard and are announced by screen readers. Their icons are the Font
Awesome 4 icons `fa-minus-square-o` and `fa-plus-square-o`.

The highlighting uses the CSS selector `:has()`, which requires Chrome 105, Safari 15.4, Firefox 121 or later. Older
browsers show the groups without highlighting.


## ES Module

`javascript/protocol-collapsible.js` is an ES module without dependencies. `init(root)` makes the groups of all
protocols inside `root` collapsible; without an argument, it processes the whole document. Groups that have been
initialized before are left unchanged, so `init(...)` can be called again after protocols have been added to the page.
`collapseAll(root)` and `expandAll(root)` collapse or expand all groups inside `root`.

```html
<!-- makes all protocols of the page collapsible -->
<link rel="stylesheet" href="css/protocol.css">
<link rel="stylesheet" href="css/protocol-collapsible.css">

<button id="collapse">Collapse all</button>

<script type="module">
  import { init, collapseAll } from './protocol-collapsible.js';

  init();
  document.getElementById('collapse')
          .addEventListener('click', () => collapseAll());
</script>
```


## jQuery Plugin

`jquery/jquery.protocol-collapsible.js` is an ES module that exports `install($)`. The function registers the jQuery
plugin `protocolCollapsible` with the given jQuery instance, by default the global `jQuery`, and requires jQuery 3. The
plugin takes the name of an operation: `init`, which is the default, `collapseAll` or `expandAll`. An unknown name is
reported with `$.error(...)`.

```html
<!-- jQuery is loaded as usual; the plugin is an ES module -->
<script type="module">
  import { install } from './jquery.protocol-collapsible.js';

  install(jQuery);
  $('.protocol').protocolCollapsible();
  $('#collapse').on('click',
      () => $('.protocol').protocolCollapsible('collapseAll'));
</script>
```


## Vue Components

`vue/ProtocolTree.vue` and `vue/ProtocolEntry.vue` are Vue 3 single-file components. `ProtocolTree` receives the HTML
produced by the formatter as the property `html`, parses it and renders the protocol with the same structure and
classes, including the buttons. `ProtocolEntry` is used by `ProtocolTree` internally.

```html
<!-- template of a component that shows a protocol from the server -->
<template>
  <ProtocolTree :html="protocolHtml" />
</template>

<script>
import ProtocolTree from './ProtocolTree.vue';

export default {
  components: { ProtocolTree },
  props: { protocolHtml: String }
};
</script>
```

In an application with a build step, such as Vite, the components are imported like any other single-file component.
The sample page loads them at runtime with vue3-sfc-loader instead.

The component renders message texts and group headers as text, using Vue interpolation. Content added by the
formatter's [prefix and suffix hooks](customization.md#customization-hooks), such as timestamps or badges, is not
rendered. Because the texts are not inserted as HTML, the component adds no risk of cross-site scripting.
