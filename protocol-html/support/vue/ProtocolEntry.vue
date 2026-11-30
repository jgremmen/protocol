<!--
  Copyright 2026 Jeroen Gremmen

  Licensed under the Apache License, Version 2.0 (the "License");
  you may not use this file except in compliance with the License.
  You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.
-->

<!--
  A single protocol entry: a message, a header-only group or a group with entries. Groups with entries get a +/-
  button to collapse and expand them; a collapsed group shows its number of messages after the group header.
  The nested entries of a group are rendered recursively.
-->
<template>
  <li :class="[entry.itemClass, { 'protocol-collapsible': isGroup, 'protocol-collapsed': isGroup && collapsed }]">
    <span class="fa-li"><i :class="entry.iconClass"></i></span>
    <template v-if="isGroup">
      <button type="button" class="protocol-toggle" :aria-expanded="String(!collapsed)"
              :aria-label="collapsed ? 'Expand group' : 'Collapse group'" @click="collapsed = !collapsed">
        <i :class="['fa', collapsed ? 'fa-plus-square-o' : 'fa-minus-square-o']" aria-hidden="true"></i>
      </button>
      <span :class="entry.textClass">{{ entry.text }}<span class="protocol-count"> ({{ entry.messageCount }})</span></span>
      <ul :class="entry.listClass">
        <ProtocolEntry v-for="(child, index) in entry.entries" :key="index" :entry="child" />
      </ul>
    </template>
    <span v-else :class="entry.textClass">{{ entry.text }}</span>
  </li>
</template>

<script>
export default {
  name: 'ProtocolEntry',

  props: {
    /**
     * Entry as parsed by ProtocolTree:
     * { itemClass, iconClass, textClass, text, listClass, entries, messageCount }
     * where listClass, entries and messageCount are only set for groups with entries.
     */
    entry: { type: Object, required: true }
  },

  data() {
    return { collapsed: false };
  },

  computed: {
    isGroup() {
      return Array.isArray(this.entry.entries);
    }
  }
};
</script>
