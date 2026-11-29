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

import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatchers;
import de.sayayi.lib.protocol.message.formatter.ToStringMessageFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.util.Set;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * @author Jeroen Gremmen
 */
public class ProtocolTest
{
  @Test
  public void testBasics()
  {
    final var factory = new StringProtocolFactory(ToStringMessageFormatter.IDENTITY);
    final var protocol = factory.createProtocol();

    protocol.add(DEBUG).message("Just sayin'")
            .error(new NullPointerException()).forTags("ui").message("MSG-048");

    final var gp = protocol.createGroup().setGroupMessage("Huhu");

    gp.error().message("MSG-104").with("test", true)
      .setGroupMessage("GRP-771").with("idx", 45);
  }


  @Test
  @DisplayName("Reusing a message builder does not change the tags of previously added messages")
  public void testMessageBuilderReuseKeepsTags()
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


  private static @NotNull Set<String> tagsOf(@NotNull Protocol<String> protocol, @NotNull String message)
  {
    for(var iterator = protocol.iterator(MessageMatchers.any()); iterator.hasNext();)
      if (iterator.next() instanceof MessageEntry<String> entry && message.equals(entry.getMessage()))
        return entry.getTagNames();

    throw new AssertionError("message '" + message + "' not found");
  }
}