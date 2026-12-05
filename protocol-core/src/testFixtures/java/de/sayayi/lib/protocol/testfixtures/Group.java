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
package de.sayayi.lib.protocol.testfixtures;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolGroup.Visibility;

import org.jetbrains.annotations.NotNull;

import java.util.List;

import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;


/**
 * Group entry of a protocol structure.
 *
 * @param visibility  group visibility
 * @param header      group header message, or {@code null} if the group has no header
 * @param levelLimit  group level limit
 * @param entries     group entries
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
public record Group(@NotNull Visibility visibility, String header, @NotNull Level levelLimit,
                    @NotNull List<Node> entries) implements Node
{
  @Override
  public @NotNull String toString()
  {
    return (header == null ? "headerless" : header) + '(' + visibility +
        (Level.equals(levelLimit, HIGHEST) ? "" : ",limit=" + levelLimit) + ')' + entries;
  }
}
