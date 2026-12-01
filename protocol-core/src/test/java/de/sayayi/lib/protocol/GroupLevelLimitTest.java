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

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.Shared.WARN;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolIteratorAssertions.assertMessageEntry;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.is;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isError;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isInfo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;


/**
 * Tests the level limit of protocol groups: messages more severe than the level limit of their group are reported with
 * the limit level, and the lowest level limit of all enclosing groups applies.
 *
 * @author Jeroen Gremmen
 * @since 0.4.1
 */
@DisplayName("Group level limit")
class GroupLevelLimitTest
{
  @Test
  @DisplayName("Messages more severe than the group level limit are reported with the limit level")
  void levelLimitCapsMessageLevels()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var gp = factory.createProtocol().createGroup();

    gp.setGroupMessage("Test");
    gp.debug().message("Msg #1");
    gp.info().message("Msg #2");
    gp.error().message("Msg #3");

    gp.setLevelLimit(WARN);

    assertFalse(gp.matches(isError()));

    final var iterator = gp.iterator(isInfo());

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertInstanceOf(ProtocolIterator.GroupStartEntry.class, iterator.next());
    assertMessageEntry(iterator.next(), 1, true, false, "Msg #2", INFO);
    assertMessageEntry(iterator.next(), 1, false, true, "Msg #3", WARN);
    assertInstanceOf(ProtocolIterator.GroupEndEntry.class, iterator.next());
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }


  @Test
  @DisplayName("The lowest level limit of all enclosing groups applies to a message")
  void levelLimitOfParentGroupApplies()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var p = factory.createProtocol();
    final var gp1 = p.createGroup().createGroup();
    final var gp2 = gp1.createGroup().createGroup();

    gp2.setVisibility(FLATTEN_ON_SINGLE_ENTRY).error().message("msg").setLevelLimit(ERROR);
    gp1.setLevelLimit(WARN);

    final var iterator = p.iterator(is(LOWEST));

    assertInstanceOf(ProtocolIterator.ProtocolStart.class, iterator.next());
    assertMessageEntry(iterator.next(), 0, true, true, "msg", WARN);
    assertInstanceOf(ProtocolIterator.ProtocolEnd.class, iterator.next());
  }
}
