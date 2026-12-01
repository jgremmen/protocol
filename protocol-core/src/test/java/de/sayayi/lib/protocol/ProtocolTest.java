/*
 * Copyright 2019 Jeroen Gremmen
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

import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatchers;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;


/**
 * Tests the basic protocol API: messages are stored with their level, tags, throwables and parameters as built, and
 * messages added through a reused message builder do not affect each other.
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@DisplayName("Protocol")
class ProtocolTest
{
  @Test
  @DisplayName("Messages, groups, tags, throwables and parameters are stored as built")
  void basics()
  {
    final var factory = new StringProtocolFactory(ToStringMessageFormatter.IDENTITY);
    final var protocol = factory.createProtocol();
    final var exception = new NullPointerException();

    protocol.add(DEBUG).message("Just sayin'")
            .error(exception).forTags("ui").message("MSG-048");

    final var gp = protocol.createGroup().setGroupMessage("Huhu");

    gp.error().message("MSG-104").with("test", true)
      .setGroupMessage("GRP-771").with("idx", 45);

    assertEquals("""
        ■──Just sayin'  {level=DEBUG,tags=[default]}
        │
        ├──MSG-048  {level=ERROR,tags=[default,ui]}
        │
        └──GRP-771  {level=ERROR}
           │
           └──MSG-104  {level=ERROR,tags=[default]}
        """, protocol.toStringTree());

    final var msg048 = messageEntry(protocol, "MSG-048");
    assertSame(exception, msg048.getThrowable());
    assertEquals(Map.of(), msg048.getParameterValues());

    final var msg104 = messageEntry(protocol, "MSG-104");
    assertNull(msg104.getThrowable());
    assertEquals(Map.of("test", true), msg104.getParameterValues());

    final var groupMessage = groupStartEntry(protocol).getGroupMessage();
    assertEquals("GRP-771", groupMessage.getMessage());
    assertEquals(Map.of("idx", 45), groupMessage.getParameterValues());
  }


  @Test
  @DisplayName("Reusing a message builder does not change the tags of previously added messages")
  void messageBuilderReuseKeepsTags()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();
    final var builder = protocol.info().forTag("a");

    final var message1 = builder.message("m1");
    final var message2 = builder.forTag("x").message("m2");

    final var tags1 = tagsOf(protocol, "m1");
    final var tags2 = tagsOf(protocol, "m2");

    assertEquals(Set.of(DEFAULT_TAG_NAME, "a"), tags1);
    assertEquals(Set.of(DEFAULT_TAG_NAME, "a", "x"), tags2);
    assertEquals("m1", message1.getMessage());
    assertEquals("m2", message2.getMessage());
  }


  private static @NotNull Set<String> tagsOf(@NotNull Protocol<String> protocol, @NotNull String message) {
    return messageEntry(protocol, message).getTagNames();
  }


  private static @NotNull MessageEntry<String> messageEntry(@NotNull Protocol<String> protocol, @NotNull String message)
  {
    for(var iterator = protocol.iterator(MessageMatchers.any()); iterator.hasNext();)
      if (iterator.next() instanceof MessageEntry<String> entry && message.equals(entry.getMessage()))
        return entry;

    throw new AssertionError("message '" + message + "' not found");
  }


  private static @NotNull GroupStartEntry<String> groupStartEntry(@NotNull Protocol<String> protocol)
  {
    for(var iterator = protocol.iterator(MessageMatchers.any()); iterator.hasNext();)
      if (iterator.next() instanceof GroupStartEntry<String> entry)
        return entry;

    throw new AssertionError("group not found");
  }
}