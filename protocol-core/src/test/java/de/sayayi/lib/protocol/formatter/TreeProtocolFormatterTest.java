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
package de.sayayi.lib.protocol.formatter;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;


/**
 * Tests the ASCII tree output of {@link AbstractTreeProtocolFormatter} and {@link TechnicalProtocolFormatter}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Tree protocol formatters")
class TreeProtocolFormatterTest
{
  /**
   * Creates a protocol with messages before, inside and after a group, which itself contains a nested group.
   */
  private static @NotNull Protocol<String> createProtocol()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    protocol.debug().message("first");

    final var group = protocol.createGroup().setGroupMessage("group");
    group.info().forTags("ui", "audit").message("g1");
    group.createGroup().setGroupMessage("sub").warn().message("s1");
    group.error().message("g2");

    protocol.warn().message("last");

    return protocol;
  }


  @Test
  @DisplayName("The technical formatter renders all messages with level and sorted tags; group headers have no tags")
  void technicalFormatter()
  {
    assertEquals("""
        ■──first  {level=DEBUG,tags=[default]}
        │
        ├──group  {level=ERROR}
        │  │
        │  ├──g1  {level=INFO,tags=[audit,default,ui]}
        │  │
        │  ├──sub  {level=WARN}
        │  │  │
        │  │  └──s1  {level=WARN,tags=[default]}
        │  │
        │  └──g2  {level=ERROR,tags=[default]}
        │
        └──last  {level=WARN,tags=[default]}
        """, createProtocol().format(new TechnicalProtocolFormatter<>()));
  }


  @Test
  @DisplayName("toStringTree() uses the technical formatter")
  void toStringTree()
  {
    final var protocol = createProtocol();

    assertEquals(protocol.format(new TechnicalProtocolFormatter<>()), protocol.toStringTree());
  }


  @Test
  @DisplayName("The technical formatter is configured to match all messages")
  void technicalFormatterMatcher()
  {
    final var factory = StringProtocolFactory.createPlainTextFactory();

    assertSame(any(), new TechnicalProtocolFormatter<String>().getMatcher(factory));
  }


  @Test
  @DisplayName("A tree formatter subclass can change the node labels")
  void customNodeLabels()
  {
    assertEquals("""
        ■──first
        │
        ├──group
        │  │
        │  ├──g1
        │  │
        │  ├──sub
        │  │  │
        │  │  └──s1
        │  │
        │  └──g2
        │
        └──last
        """, createProtocol().format(new PlainTreeFormatter(), any()));
  }


  @Test
  @DisplayName("Only messages accepted by the matcher are rendered, and the tree lines follow the visible entries")
  void filteredTree()
  {
    assertEquals("""
        ■──group
        │  │
        │  ├──sub
        │  │  │
        │  │  └──s1
        │  │
        │  └──g2
        │
        └──last
        """, createProtocol().format(new PlainTreeFormatter(), isWarn()));
  }


  @Test
  @DisplayName("A protocol without messages is rendered as an empty string")
  void emptyProtocol()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    assertEquals("", protocol.format(new TechnicalProtocolFormatter<>()));
  }


  @Test
  @DisplayName("A formatter instance can be reused and starts with an empty result")
  void formatterReuse()
  {
    final var formatter = new PlainTreeFormatter();
    final var protocol = createProtocol();

    final var first = protocol.format(formatter, any());
    final var second = protocol.format(formatter, any());

    assertEquals(first, second);

    final var single = StringProtocolFactory.createPlainTextFactory().createProtocol();
    single.info().message("only");

    assertEquals("■──only\n", single.format(formatter, any()));
  }




  /** Tree formatter which renders the formatted message text only. */
  private static final class PlainTreeFormatter extends AbstractTreeProtocolFormatter<String> {
  }
}
