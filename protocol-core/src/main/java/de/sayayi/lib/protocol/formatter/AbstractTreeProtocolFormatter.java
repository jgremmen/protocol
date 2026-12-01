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
package de.sayayi.lib.protocol.formatter;

import de.sayayi.lib.protocol.Protocol.GenericMessageWithLevel;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.NotNull;


/**
 * Abstract class capable of representing the protocol as a tree using box-drawing characters. The output uses
 * {@code ■──} for the first top level entry, {@code ├──} and {@code └──} for intermediate and last sibling nodes, and
 * {@code │} for vertical connectors between depth levels.
 * <p>
 * Subclasses control how individual messages are rendered by overriding {@link #format(GenericMessageWithLevel)}.
 * <p>
 * A formatter collects its output in internal state and is therefore not thread safe. It can be reused for another
 * protocol, as {@link #init(ProtocolFactory, MessageMatcher, int) init} resets that state.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
public abstract class AbstractTreeProtocolFormatter<M> implements ProtocolFormatter<M,String>
{
  /** Node prefix for the first top level entry. */
  private static final String GRAPH_ROOT_NODE_PREFIX = "■──";

  /** Node prefix for an entry that is followed by a sibling. */
  private static final String GRAPH_MIDDLE_NODE_PREFIX = "├──";

  /** Node prefix for the last entry among its siblings. */
  private static final String GRAPH_LAST_NODE_PREFIX = "└──";

  /** Connector line written above each node, except the first top level entry. */
  private static final String GRAPH_VERTICAL_BAR = "│\n";

  /** Indentation for a depth level whose group has further siblings. */
  private static final String GRAPH_LEVEL_SEPARATOR_BAR = "│  ";

  /** Indentation for a depth level whose group is the last among its siblings. */
  private static final String GRAPH_LEVEL_SEPARATOR_EMPTY = "   ";

  /** Formatted tree, collected while the protocol is being iterated. */
  private final StringBuilder result;

  /** Message formatter of the protocol factory, set by {@code init}. */
  private MessageFormatter<M> messageFormatter;

  /** Indentation prefix per group depth, built up while groups are started. */
  private String[] prefixes;


  /**
   * Creates a new tree protocol formatter.
   */
  @SuppressWarnings("WeakerAccess")
  protected AbstractTreeProtocolFormatter() {
    this.result = new StringBuilder();
  }


  /** {@inheritDoc} */
  @Override
  public void init(@NotNull ProtocolFactory<M> factory, @NotNull MessageMatcher matcher, int estimatedGroupDepth)
  {
    result.setLength(0);

    messageFormatter = factory.getMessageFormatter();

    prefixes = new String[estimatedGroupDepth + 1];
    prefixes[0] = "";
  }


  /**
   * Converts the given message into the text that will appear after the tree node prefix ({@code ■──}, {@code ├──} or
   * {@code └──}). The default implementation delegates to the factory's {@link MessageFormatter}. Subclasses can
   * override this to append additional information (e.g. level, tags).
   *
   * @param message  message with level to format, not {@code null}
   *
   * @return  text to display as tree node label, never {@code null}
   */
  protected String format(@NotNull GenericMessageWithLevel<M> message) {
    return messageFormatter.formatMessage(message);
  }


  /** {@inheritDoc} */
  @Override
  public void message(@NotNull MessageEntry<M> message)
  {
    final var depth = message.getDepth();

    if (depth == 0 && message.isFirst())
      result.append(GRAPH_ROOT_NODE_PREFIX);
    else
    {
      final var prefix = prefixes[depth];

      result.append(prefix).append(GRAPH_VERTICAL_BAR)
            .append(prefix).append(message.isLast() ? GRAPH_LAST_NODE_PREFIX : GRAPH_MIDDLE_NODE_PREFIX);
    }

    result.append(format(message)).append('\n');
  }


  /** {@inheritDoc} */
  @Override
  public void groupStart(@NotNull GroupStartEntry<M> group)
  {
    final var depth = group.getDepth();
    final var prefix = prefixes[depth - 1];

    if (depth == 1 && group.isFirst())
      result.append(GRAPH_ROOT_NODE_PREFIX);
    else
    {
      result.append(prefix).append(GRAPH_VERTICAL_BAR)
            .append(prefix).append(group.isLast() ? GRAPH_LAST_NODE_PREFIX : GRAPH_MIDDLE_NODE_PREFIX);
    }

    result.append(format(group.getGroupMessage())).append('\n');

    prefixes[depth] = prefix + (group.isLast() ? GRAPH_LEVEL_SEPARATOR_EMPTY : GRAPH_LEVEL_SEPARATOR_BAR);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull String getResult() {
    return result.toString();
  }
}
