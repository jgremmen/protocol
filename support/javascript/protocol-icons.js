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
 * Icon configurations for Font Awesome 4 to 7, for protocol-html.js and protocol-json.js:
 *
 *   import { FONT_AWESOME_5 } from './protocol-icons.js';
 *
 *   init(element, FONT_AWESOME_5);           // protocol-html.js: toggle icons
 *   render(container, json, FONT_AWESOME_5); // protocol-json.js: level and toggle icons
 *
 * Each configuration contains
 *
 *   levelIcons:   icon classes by level severity, [ { severity, iconClass }, ... ]. A message gets the icon classes of
 *                 the most severe entry whose severity is not above the message severity, like the level-to-icon map
 *                 of HtmlProtocolFormatter.WithFontAwesome.
 *   toggleIcons:  icon classes of the button collapsing a group, { expanded, collapsed }.
 *
 * FONT_AWESOME_4 is for Font Awesome 4, FONT_AWESOME_5 for Font Awesome 5 to 7: versions 6 and 7 support the class
 * prefixes and icon names of version 5 as aliases. Version 5 dropped the outline icons of version 4 (e.g.
 * fa-minus-square-o), so the toggle icons of FONT_AWESOME_4 are not available in later versions. All icons are part of
 * the free icon set.
 */

function iconConfiguration(levelIcons, toggleIcons)
{
  return Object.freeze({
    levelIcons: Object.freeze(levelIcons.map(Object.freeze)),
    toggleIcons: Object.freeze(toggleIcons)
  });
}


/** Font Awesome 4, like HtmlProtocolFormatter.WithFontAwesome.FA4_LEVEL_ICON_CLASSES. */
export const FONT_AWESOME_4 = iconConfiguration([
  { severity: 400, iconClass: 'fa fa-times' },
  { severity: 300, iconClass: 'fa fa-exclamation-triangle' },
  { severity: 200, iconClass: 'fa fa-info-circle' },
  { severity: 100, iconClass: 'fa fa-puzzle-piece' },
  { severity: -Infinity, iconClass: 'fa fa-wrench' }
], {
  expanded: 'fa fa-minus-square-o',
  collapsed: 'fa fa-plus-square-o'
});


/** Font Awesome 5 to 7, like HtmlProtocolFormatter.WithFontAwesome.FA5_LEVEL_ICON_CLASSES. */
export const FONT_AWESOME_5 = iconConfiguration([
  { severity: 400, iconClass: 'fas fa-times' },
  { severity: 300, iconClass: 'fas fa-exclamation-triangle' },
  { severity: 200, iconClass: 'fas fa-info-circle' },
  { severity: 100, iconClass: 'fas fa-puzzle-piece' },
  { severity: -Infinity, iconClass: 'fas fa-wrench' }
], {
  expanded: 'far fa-minus-square',
  collapsed: 'far fa-plus-square'
});

