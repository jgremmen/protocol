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

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static de.sayayi.lib.protocol.Level.Shared.DEBUG;
import static de.sayayi.lib.protocol.Level.Shared.ERROR;
import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.INFO;
import static de.sayayi.lib.protocol.Level.Shared.WARN;


/**
 * Factory methods describing the structure of a protocol for parameterized tests. The structure consists of
 * {@link Node} entries: {@link Message messages} and nested {@link Group groups}. Its {@code toString()}
 * representation is compact, so it can be used in test display names.
 * <p>
 * Building the actual protocol from the structure is left to the tests, as each test needs different information
 * about the created groups.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
public final class ProtocolStructure
{
  private ProtocolStructure() {
  }


  /**
   * Returns the top level entries of a protocol.
   *
   * @param entries  top level entries
   *
   * @return  list of top level entries, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull List<Node> protocol(@NotNull Node... entries) {
    return List.of(entries);
  }


  /**
   * Returns a group with a header and no level limit.
   *
   * @param visibility  group visibility
   * @param header      group header message
   * @param entries     group entries
   *
   * @return  group, never {@code null}
   */
  @Contract(value = "_, _, _ -> new", pure = true)
  public static @NotNull Group group(@NotNull Visibility visibility, @NotNull String header, @NotNull Node... entries) {
    return new Group(visibility, header, HIGHEST, List.of(entries));
  }


  /**
   * Returns a group without header and no level limit.
   *
   * @param visibility  group visibility
   * @param entries     group entries
   *
   * @return  group, never {@code null}
   */
  @Contract(value = "_, _ -> new", pure = true)
  public static @NotNull Group headerless(@NotNull Visibility visibility, @NotNull Node... entries) {
    return new Group(visibility, null, HIGHEST, List.of(entries));
  }


  /**
   * Returns a copy of {@code group} with the given level limit.
   *
   * @param levelLimit  level limit
   * @param group       group to copy
   *
   * @return  group with level limit, never {@code null}
   */
  @Contract(value = "_, _ -> new", pure = true)
  public static @NotNull Group limited(@NotNull Level levelLimit, @NotNull Group group) {
    return new Group(group.visibility(), group.header(), levelLimit, group.entries());
  }


  /**
   * Returns a message with the given level.
   *
   * @param level  message level
   * @param text   message text
   *
   * @return  message, never {@code null}
   */
  @Contract(value = "_, _ -> new", pure = true)
  public static @NotNull Message message(@NotNull Level level, @NotNull String text) {
    return new Message(level, text);
  }


  /**
   * Returns a message with level {@link Level.Shared#DEBUG DEBUG}.
   *
   * @param text  message text
   *
   * @return  message, never {@code null}
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Message debug(@NotNull String text) {
    return new Message(DEBUG, text);
  }


  /**
   * Returns a message with level {@link Level.Shared#INFO INFO}.
   *
   * @param text  message text
   *
   * @return  message, never {@code null}
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Message info(@NotNull String text) {
    return new Message(INFO, text);
  }


  /**
   * Returns a message with level {@link Level.Shared#WARN WARN}.
   *
   * @param text  message text
   *
   * @return  message, never {@code null}
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Message warn(@NotNull String text) {
    return new Message(WARN, text);
  }


  /**
   * Returns a message with level {@link Level.Shared#ERROR ERROR}.
   *
   * @param text  message text
   *
   * @return  message, never {@code null}
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Message error(@NotNull String text) {
    return new Message(ERROR, text);
  }
}
