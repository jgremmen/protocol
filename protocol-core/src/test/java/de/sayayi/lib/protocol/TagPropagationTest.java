/*
 * Copyright 2020 Jeroen Gremmen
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
package de.sayayi.lib.protocol;

import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.util.Set;

import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.hasTag;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isDebug;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * Tests tag propagation rules: target tags are added to matching messages, rules are evaluated against the original
 * tags only and not transitively, and rules of the root protocol and of groups apply in their respective scope.
 *
 * @author Jeroen Gremmen
 */
@DisplayName("Tag propagation")
class TagPropagationTest
{
  @Test
  @DisplayName("A protocol propagation rule adds the target tag to all matching messages")
  void protocolPropagation()
  {
    final var protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol()
        .propagate(any().asTagSelector())
        .to("ui");

    protocol.debug().message("debug")
            .warn().message("warn");

    assertEquals(0, protocol.getVisibleEntryCount(isError().and(hasTag("ui"))));
    assertEquals(2, protocol.getVisibleEntryCount(isDebug().and(hasTag("ui"))));
  }


  @Test
  @DisplayName("Propagation rules are evaluated against the original tags and are not applied transitively")
  void propagationIsNotTransitive()
  {
    final var protocol = StringProtocolFactory
        .createPlainTextFactory()
        .createProtocol();

    protocol.propagate(hasTag("b").asTagSelector()).to("c");
    protocol.propagate(hasTag("a").asTagSelector()).to("b");
    protocol.info().forTag("a").message("msg");

    assertEquals(Set.of(DEFAULT_TAG_NAME, "a", "b"), tagsOf(protocol, "msg"));
  }


  @Test
  @DisplayName("Group and parent propagation rules both apply, each evaluated against the original tags")
  void groupAndParentPropagationAreIndependent()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var group = protocol.createGroup();

    protocol.propagate(hasTag("a").asTagSelector()).to("p");
    protocol.propagate(hasTag("g").asTagSelector()).to("x");
    group.propagate(hasTag("a").asTagSelector()).to("g");
    group.info().forTag("a").message("msg");

    assertEquals(Set.of(DEFAULT_TAG_NAME, "a", "g", "p"), tagsOf(protocol, "msg"));
  }


  @Test
  @DisplayName("Rules of the root protocol apply to nested groups; group rules do not apply to the root")
  void rulesApplyDownwardsOnly()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var group = protocol.createGroup();
    final var subGroup = group.createGroup();

    protocol.propagate(hasTag("audit").asTagSelector()).to("compliance");
    group.propagate(hasTag("validation").asTagSelector()).to("ui");

    subGroup.info().forTags("audit", "validation").message("sub-group message");
    protocol.info().forTags("audit", "validation").message("root message");

    assertEquals(Set.of(DEFAULT_TAG_NAME, "audit", "validation", "compliance", "ui"),
        tagsOf(protocol, "sub-group message"));
    assertEquals(Set.of(DEFAULT_TAG_NAME, "audit", "validation", "compliance"), tagsOf(protocol, "root message"));
  }


  private static @NotNull Set<String> tagsOf(@NotNull Protocol<String> protocol, @NotNull String message)
  {
    for(var iterator = protocol.iterator(any()); iterator.hasNext();)
      if (iterator.next() instanceof MessageEntry<String> entry && message.equals(entry.getMessage()))
        return entry.getTagNames();

    throw new AssertionError("message '" + message + "' not found");
  }
}
