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

import de.sayayi.lib.protocol.Protocol.GenericMessageWithLevel;
import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.BoundedDepthEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.DepthEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.GroupEndEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.GroupMessageEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.GroupStartEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.MessageEntryImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.ProtocolEndImpl;
import de.sayayi.lib.protocol.internal.ProtocolStructureIterator.ProtocolStartImpl;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;


/**
 * Iterator that traverses a protocol hierarchy in depth-first order and yields a flat sequence of typed
 * {@link DepthEntry} instances. This is the entry point for all formatting and streaming operations in the protocol
 * API.
 * <p>
 * A complete iteration sequence has the following structure:
 * <ol>
 *   <li>
 *     {@link ProtocolStart}: emitted once before any other entry
 *   </li>
 *   <li>
 *     For each visible protocol entry, one of:
 *     <ul>
 *       <li>{@link MessageEntry}: a regular or standalone group-header message</li>
 *       <li>
 *         {@link GroupStartEntry} / inner entries / {@link GroupEndEntry}: a group that has both a visible header
 *         message and at least one visible child entry
 *       </li>
 *       <li>
 *         {@link GroupMessageEntry}: a group whose header is visible but that has no visible child entries (e.g.
 *         {@link ProtocolGroup.Visibility#SHOW_HEADER_ONLY})
 *       </li>
 *     </ul>
 *   </li>
 *   <li>
 *     {@link ProtocolEnd}: emitted once after all entries
 *   </li>
 * </ol>
 * {@link ProtocolFormatter} implementations consume this sequence to build their output.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 *
 * @see Protocol#iterator(de.sayayi.lib.protocol.matcher.MessageMatcher)
 * @see ProtocolFormatter
 */
public interface ProtocolIterator<M> extends Iterator<DepthEntry<M>>
{
  /**
   * This class is the basis for every entry produced by the protocol iterator. It provides the group depth (starting
   * with {@code 0}) for each entry. Every {@link GroupStartEntry} increases the depth and every {@link GroupEndEntry}
   * decreases the depth. This information can be used by {@linkplain ProtocolFormatter ProtocolFormatters} to format
   * the protocol in a structural form (e.g. a tree).
   *
   * @param <M>  internal message object type
   */
  @SuppressWarnings("unused")
  sealed interface DepthEntry<M>
      permits BoundedDepthEntry, ProtocolStart, ProtocolEnd, GroupEndEntry, DepthEntryImpl
  {
    /**
     * Returns the depth for this entry.
     * <p>
     * The first entry (message or group entry) returned by a protocol iterator starts at depth 0. For each group with
     * group message, the messages belonging to that group have an incremented depth:
     * <ul>
     *   <li>Message 1 (depth = 0)</li>
     *   <li>
     *     Group message (depth = 1)
     *     <ul>
     *       <li>Message 2 (depth = 1)</li>
     *       <li>Message 3 (depth = 1)</li>
     *     </ul>
     *   </li>
     *   <li>Message 4 (depth = 0)</li>
     * </ul>
     *
     * @return  entry depth &gt;= 0
     */
    @Contract(pure = true)
    int getDepth();
  }




  /**
   * Extends {@link DepthEntry} with positional information that indicates whether this entry is the first or last among
   * sibling entries at the same depth level. This is useful for formatters that need to emit structural markup such as
   * list delimiters or tree connectors.
   *
   * @param <M>  internal message object type
   */
  sealed interface BoundedDepthEntry<M> extends DepthEntry<M>
      permits MessageEntry, GroupStartEntry, BoundedDepthEntryImpl
  {
    /**
     * Tells if this is the first entry with respect to its depth.
     *
     * @return  {@code true} if this is the first entry, {@code false} otherwise.
     *
     * @see #getDepth()
     * @see #isLast()
     */
    @Contract(pure = true)
    boolean isFirst();


    /**
     * Tells if this is the last entry with respect to its depth.
     *
     * @return  {@code true} if this is the last entry, {@code false} otherwise.
     *
     * @see #getDepth()
     * @see #isFirst()
     */
    @Contract(pure = true)
    boolean isLast();
  }




  /**
   * This entry marks the start of a protocol iteration. It is generated unconditionally.
   *
   * @param <M>  internal message object type
   */
  sealed interface ProtocolStart<M> extends DepthEntry<M> permits ProtocolStartImpl {
  }




  /**
   * This entry marks the end of a protocol iteration. It is generated unconditionally.
   *
   * @param <M>  internal message object type
   */
  sealed interface ProtocolEnd<M> extends DepthEntry<M> permits ProtocolEndImpl {
  }




  /**
   * Represents a single protocol message as yielded by the iterator. It provides access to the message content, level,
   * tags and optional throwable, and indicates via {@link #isGroupMessage()} whether the message is a regular entry or
   * a group header that appears without a surrounding group (i.e. the group has no visible child entries).
   *
   * @param <M>  internal message object type
   *
   * @see GroupMessageEntry
   * @see GroupStartEntry
   */
  sealed interface MessageEntry<M> extends BoundedDepthEntry<M>, Protocol.Message<M>
      permits GroupMessageEntry, MessageEntryImpl
  {
    /**
     * Tells if this message is a group header message.
     *
     * @return  {@code true} if this is a group header message, {@code false} otherwise
     *
     * @see GroupMessageEntry
     */
    @Contract(pure = true)
    boolean isGroupMessage();
  }




  /**
   * Group message entry. This entry is generated for groups which have no visible entries themselves but have a visible
   * group header message. E.g. for visibility {@link ProtocolGroup.Visibility#SHOW_HEADER_ONLY}.
   *
   * @param <M>  internal message object type
   *
   * @see ProtocolGroup#setVisibility(ProtocolGroup.Visibility)
   * @see GroupStartEntry
   */
  sealed interface GroupMessageEntry<M> extends MessageEntry<M> permits GroupMessageEntryImpl
  {
    /**
     * Returns the unique name for this group.
     *
     * @return  unique name for this group or {@code null} if no name is set.
     *
     * @since 1.1.0
     */
    @Contract(pure = true)
    String getName();


    /**
     * {@inheritDoc}
     *
     * @return  always {@code null}
     */
    @Override
    @Contract(value = "-> null", pure = true)
    default Throwable getThrowable() {
      return null;
    }


    /**
     * {@inheritDoc}
     *
     * @return  always {@code true}
     */
    @Override
    @Contract(value = "-> true", pure = true)
    default boolean isGroupMessage() {
      return true;
    }
  }




  /**
   * Marks the beginning of a protocol group.
   * <p>
   * This entry is generated only if the protocol group has a visible group header message and at least 1 containing
   * visible entry.
   *
   * @param <M>  internal message object type
   *
   * @see GroupMessageEntry
   * @see GroupEndEntry
   */
  sealed interface GroupStartEntry<M> extends BoundedDepthEntry<M>, Protocol.Group<M> permits GroupStartEntryImpl
  {
    /**
     * {@inheritDoc}
     *
     * @return  group header message, never {@code null}
     */
    @Override
    @Contract(pure = true)
    @NotNull GenericMessageWithLevel<M> getGroupMessage();


    /**
     * Returns the number of visible entries in this group with the same depth as this entry. These are the messages of
     * the group and the headers of its sub-groups: a sub-group shown with its header counts as one entry, while the
     * entries of a flattened sub-group are counted individually. Entries nested deeper are not counted.
     *
     * @return  number of messages in the group (at least 1)
     *
     * @see #getDepth()
     */
    @Contract(pure = true)
    int getMessageCount();
  }




  /**
   * Marks the end of a protocol group.
   *
   * @param <M>  internal message object type
   *
   * @see GroupStartEntry
   */
  sealed interface GroupEndEntry<M> extends DepthEntry<M> permits GroupEndEntryImpl {
  }
}
