/*
 * Copyright 2026 Jeroen Gremmen
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/**
 * ES module providing a jQuery plugin which makes the groups of protocols rendered by
 * HtmlProtocolFormatter.WithFontAwesome (Font Awesome 4) collapsible. Requires jQuery 3, protocol.css and
 * protocol-collapsible.css.
 *
 * Usage:
 *
 *   import { install } from './jquery.protocol-collapsible.js';
 *
 *   install(jQuery);                                   // register the plugin
 *
 *   $('.protocol').protocolCollapsible();              // initialize
 *   $('.protocol').protocolCollapsible('collapseAll'); // collapse all groups
 *   $('.protocol').protocolCollapsible('expandAll');   // expand all groups
 *
 * Each group with entries gets a +/- button in front of its header. A collapsed group hides its entries and shows
 * the number of messages it contains (including messages of nested groups) after the group header, e.g. " (4)".
 */

const ICON_EXPANDED = 'fa-minus-square-o';
const ICON_COLLAPSED = 'fa-plus-square-o';


/**
 * Registers the {@code protocolCollapsible} plugin with jQuery.
 *
 * @param {jQuery} [$=globalThis.jQuery]  jQuery instance to register the plugin with
 *
 * @returns {jQuery}  the given jQuery instance
 */
export function install($ = globalThis.jQuery)
{
  if (!$ || !$.fn)
    throw new Error('jQuery is required to install the protocolCollapsible plugin');

  const methods = {
    init: function() {
      return this.find('li').each(function() { initGroup($, $(this)); }).end();
    },

    collapseAll: function() {
      return this.find('li.protocol-collapsible').each(function() { setCollapsed($(this), true); }).end();
    },

    expandAll: function() {
      return this.find('li.protocol-collapsible').each(function() { setCollapsed($(this), false); }).end();
    }
  };

  $.fn.protocolCollapsible = function(method = 'init')
  {
    if (!Object.hasOwn(methods, method))
      $.error('Unknown method ' + method + ' for jQuery.protocolCollapsible');

    return methods[method].call(this);
  };

  return $;
}


function setCollapsed($item, collapsed)
{
  const $button = $item.children('.protocol-toggle');

  $item.toggleClass('protocol-collapsed', collapsed);
  $button.children('i')
      .toggleClass(ICON_EXPANDED, !collapsed)
      .toggleClass(ICON_COLLAPSED, collapsed);
  $button.attr({
    'aria-expanded': String(!collapsed),
    'aria-label': collapsed ? 'Expand group' : 'Collapse group'
  });
}


/** Adds the toggle button and message count to a group item, unless it has been initialized before. */
function initGroup($, $item)
{
  const $header = $item.children('span.group');
  const $list = $item.children('ul.group');

  if (!$header.length || !$list.length || $item.hasClass('protocol-collapsible'))
    return;

  // number of messages inside the group, including messages of nested groups
  const count = $list.find('li > .message').length;

  $('<span class="protocol-count">').text(' (' + count + ')').appendTo($header);
  $('<button type="button" class="protocol-toggle">')
      .append($('<i class="fa" aria-hidden="true">').addClass(ICON_EXPANDED))
      .on('click', () => setCollapsed($item, !$item.hasClass('protocol-collapsed')))
      .insertBefore($header);

  $item.addClass('protocol-collapsible');
  setCollapsed($item, false);
}
