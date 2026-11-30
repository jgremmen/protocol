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
package de.sayayi.lib.protocol.internal;

import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicLong;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.inProtocol;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.commons.support.HierarchyTraversalMode.TOP_DOWN;
import static org.junit.platform.commons.support.ReflectionSupport.findFields;
import static org.junit.platform.commons.support.ReflectionSupport.tryToReadFieldValue;


/**
 * Tests the uniqueness of protocol ids.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Protocol ids")
class ProtocolIdTest
{
  @Test
  @DisplayName("Protocols and groups get distinct ids")
  void idsAreDistinct()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var group1 = protocol.createGroup();
    final var group2 = protocol.createGroup();

    assertNotEquals(protocol.getId(), group1.getId());
    assertNotEquals(protocol.getId(), group2.getId());
    assertNotEquals(group1.getId(), group2.getId());
  }


  @Test
  @DisplayName("Ids beyond the int range stay unique, so protocols remain distinct for equals and in-protocol")
  void idsBeyondIntRangeStayUnique()
  {
    // move the global id counter close to the int range limit; moving it forward never breaks uniqueness
    final var counter = protocolIdCounter();
    counter.accumulateAndGet(Integer.MAX_VALUE - 1L, Math::max);

    final var factory = StringProtocolFactory.createPlainTextFactory();
    final var protocol1 = factory.createProtocol();
    final var protocol2 = factory.createProtocol();
    final var protocol3 = factory.createProtocol();

    assertTrue(protocol3.getId() > Integer.MAX_VALUE, "id " + protocol3.getId() + " not beyond int range");
    assertEquals(protocol1.getId() + 1, protocol2.getId());
    assertEquals(protocol2.getId() + 1, protocol3.getId());

    assertNotEquals(protocol1, protocol3);
    assertNotEquals(protocol2, protocol3);

    protocol3.info().message("in protocol 3");

    assertTrue(protocol3.matches(inProtocol(protocol3)));
    assertFalse(protocol3.matches(inProtocol(protocol2)));
  }


  @SuppressWarnings("DataFlowIssue")
  private static @NotNull AtomicLong protocolIdCounter()
  {
    final var field =
        findFields(AbstractProtocol.class, f -> f.getName().equals("PROTOCOL_ID"), TOP_DOWN).getFirst();

    return (AtomicLong)tryToReadFieldValue(field, null)
        .getOrThrow(IllegalStateException::new);
  }
}
