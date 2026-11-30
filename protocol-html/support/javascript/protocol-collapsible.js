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
 * ES module making the groups of protocols rendered by HtmlProtocolFormatter.WithFontAwesome (Font Awesome 4)
 * collapsible. Requires protocol.css and protocol-collapsible.css.
 *
 * Usage:
 *
 *   import { init, collapseAll, expandAll } from './protocol-collapsible.js';
 *
 *   init();                  // all protocols in the document
 *   init(element);           // all protocols inside element
 *   collapseAll(element);    // collapse all groups inside element
 *   expandAll(element);      // expand all groups inside element
 *
 * Each group with entries gets a +/- button in front of its header. A collapsed group hides its entries and shows
 * the number of messages it contains (including messages of nested groups) after the group header, e.g. " (4)".
 */

const ICON_EXPANDED = 'fa-minus-square-o';
const ICON_COLLAPSED = 'fa-plus-square-o';


/**
 * Makes all groups of the protocols inside {@code root} collapsible. Groups which have been initialized before are
 * left unchanged, so the function can be called again after protocols have been added.
 *
 * @param {ParentNode} [root=document]  element or document containing the protocols
 */
export function init(root = document) {
  groupItems(root).forEach(initGroup);
}


/**
 * Collapses all collapsible groups of the protocols inside {@code root}.
 *
 * @param {ParentNode} [root=document]  element or document containing the protocols
 */
export function collapseAll(root = document) {
  collapsibleItems(root).forEach(item => setCollapsed(item, true));
}


/**
 * Expands all collapsible groups of the protocols inside {@code root}.
 *
 * @param {ParentNode} [root=document]  element or document containing the protocols
 */
export function expandAll(root = document) {
  collapsibleItems(root).forEach(item => setCollapsed(item, false));
}


function groupItems(root) {
  return root.querySelectorAll('.protocol li');
}


function collapsibleItems(root) {
  return root.querySelectorAll('.protocol li.protocol-collapsible');
}


/** Number of messages inside a group list, including messages of nested groups. */
function countMessages(list) {
  return list.querySelectorAll('li > .message').length;
}


function setCollapsed(item, collapsed)
{
  const button = item.querySelector(':scope > .protocol-toggle');
  const icon = button.querySelector('i');

  item.classList.toggle('protocol-collapsed', collapsed);
  icon.classList.toggle(ICON_EXPANDED, !collapsed);
  icon.classList.toggle(ICON_COLLAPSED, collapsed);
  button.setAttribute('aria-expanded', String(!collapsed));
  button.setAttribute('aria-label', collapsed ? 'Expand group' : 'Collapse group');
}


/** Adds the toggle button and message count to a group item, unless it has been initialized before. */
function initGroup(item)
{
  const header = item.querySelector(':scope > span.group');
  const list = item.querySelector(':scope > ul.group');

  if (!header || !list || item.classList.contains('protocol-collapsible'))
    return;

  const count = document.createElement('span');
  count.className = 'protocol-count';
  count.textContent = ' (' + countMessages(list) + ')';
  header.appendChild(count);

  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'protocol-toggle';
  button.innerHTML = '<i class="fa ' + ICON_EXPANDED + '" aria-hidden="true"></i>';
  button.addEventListener('click', () => setCollapsed(item, !item.classList.contains('protocol-collapsed')));
  item.insertBefore(button, header);

  item.classList.add('protocol-collapsible');
  setCollapsed(item, false);
}
