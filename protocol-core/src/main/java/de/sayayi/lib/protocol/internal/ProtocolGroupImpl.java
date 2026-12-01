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
package de.sayayi.lib.protocol.internal;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolEntry;
import de.sayayi.lib.protocol.ProtocolFactory.MessageProcessor.MessageWithId;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolGroup.ProtocolMessageBuilder;
import de.sayayi.lib.protocol.ProtocolIterator;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.Shared.LOWEST;
import static de.sayayi.lib.protocol.Level.compare;
import static de.sayayi.lib.protocol.Level.max;
import static de.sayayi.lib.protocol.Level.min;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ALWAYS;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_IF_NOT_EMPTY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static java.lang.Math.min;
import static java.util.Collections.emptyList;
import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.joining;


/**
 * Default implementation of a {@link ProtocolGroup}. A protocol group is a nested protocol that groups a set of
 * messages under an optional header message and controls how that group is rendered through its visibility and level
 * limit settings.
 *
 * @param <M>  internal message object type
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@Internal
final class ProtocolGroupImpl<M>
    extends AbstractProtocol<M,ProtocolMessageBuilder<M>>
    implements ProtocolGroup<M>, InternalProtocolEntry.Group<M>
{
  /** Protocol this group belongs to. */
  private final @NotNull AbstractProtocol<M,Protocol.ProtocolMessageBuilder<M>> parent;

  /** Highest level reported for the entries of this group. */
  private @NotNull Level levelLimit;

  /** Configured visibility of this group. */
  private @NotNull Visibility visibility;

  /** Group header message, or {@code null} if the group has no header message. */
  private GroupMessage groupMessage;

  /** Unique name of this group, or {@code null} if the group is unnamed. */
  private String name;


  /**
   * Creates a new protocol group as a child of the given parent protocol.
   *
   * @param parent  parent protocol, not {@code null}
   */
  ProtocolGroupImpl(@NotNull AbstractProtocol<M,Protocol.ProtocolMessageBuilder<M>> parent)
  {
    super(parent.getFactory(), parent);

    this.parent = parent;

    levelLimit = HIGHEST;
    visibility = SHOW_HEADER_IF_NOT_EMPTY;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Protocol<M> getParent() {
    return parent;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Level getLevelLimit() {
    return levelLimit;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Visibility getVisibility() {
    return visibility;
  }


  /** {@inheritDoc} */
  @Override
  public GenericMessage<M> getGroupMessage() {
    return groupMessage;
  }


  /** {@inheritDoc} */
  @Override
  public String getName() {
    return name;
  }


  /** {@inheritDoc} */
  @Override
  void collectPropagatedTags(@NotNull Set<String> tags, @NotNull Set<String> propagatedTags)
  {
    super.collectPropagatedTags(tags, propagatedTags);
    parent.collectPropagatedTags(tags, propagatedTags);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Visibility getEffectiveVisibility() {
    return groupMessage == null ? visibility.forAbsentHeader() : visibility;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup<M> setVisibility(@NotNull Visibility visibility)
  {
    this.visibility = requireNonNull(visibility, "visibility must not be null");
    return this;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup<M> setLevelLimit(@NotNull Level level)
  {
    levelLimit = requireNonNull(level, "level must not be null");
    return this;
  }


  /** {@inheritDoc} */
  @Override
  public boolean isHeaderVisible0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    if (groupMessage != null)
    {
      return switch(visibility) {
        case FLATTEN, HIDDEN -> false;
        case SHOW_HEADER_ONLY, SHOW_HEADER_ALWAYS -> true;
        case SHOW_HEADER_IF_NOT_EMPTY -> matches0(levelLimit, matcher, false);
        case FLATTEN_ON_SINGLE_ENTRY -> getVisibleGroupEntryMessageCount0(levelLimit, matcher) > 1;
      };
    }

    return false;
  }


  /** {@inheritDoc} */
  @Override
  public boolean isHeaderVisible(@NotNull MessageMatcher matcher) {
    return isHeaderVisible0(levelLimit, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Level getHeaderLevel0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher) {
    return buildGroupSummary(levelLimit, matcher).headerLevel();
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Level getHeaderLevel(@NotNull MessageMatcher matcher) {
    return getHeaderLevel0(levelLimit, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull List<ProtocolEntry<M>> getEntries0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    return getEffectiveVisibility().isShowEntries()
        ? super.getEntries(min(this.levelLimit, levelLimit), matcher)
        : emptyList();
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull List<ProtocolEntry<M>> getEntries(@NotNull MessageMatcher matcher) {
    return getEntries(levelLimit, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public int getVisibleEntryCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher) {
    return getEffectiveVisibility() == SHOW_HEADER_ONLY ? 1 : getVisibleEntryCount(buildGroupSummary(levelLimit, matcher));
  }


  /**
   * Returns the number of visible entries of this group, taking its effective visibility into account.
   *
   * @param groupSummary  summary of the entries of this group, not {@code null}
   *
   * @return  number of visible entries, including the header message if it is visible
   */
  private int getVisibleEntryCount(@NotNull GroupSummary groupSummary)
  {
    final var entryCount = groupSummary.entryCount();
    final var entryCountWithHeader = 1 + entryCount;

    return switch(getEffectiveVisibility()) {
      case SHOW_HEADER_ONLY -> 1;
      case SHOW_HEADER_ALWAYS -> entryCountWithHeader;
      case SHOW_HEADER_IF_NOT_EMPTY -> entryCount == 0 ? 0 : entryCountWithHeader;
      case FLATTEN_ON_SINGLE_ENTRY ->
          getVisibleGroupEntryMessageCount(groupSummary) > 1 ? entryCountWithHeader : entryCount;
      case FLATTEN -> entryCount;
      case HIDDEN -> 0;
    };
  }


  /** {@inheritDoc} */
  @Override
  public int getVisibleEntryCount(@NotNull MessageMatcher matcher) {
    return getVisibleEntryCount0(levelLimit, matcher);
  }


  /** {@inheritDoc} */
  @Override
  public int getVisibleGroupEntryMessageCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    return getEffectiveVisibility().isShowEntries()
        ? getVisibleGroupEntryMessageCount(buildGroupSummary(levelLimit, matcher)) : 0;
  }


  /**
   * Returns the number of visible entries at the child level of this group, or {@code 0} if the effective visibility
   * hides the entries.
   *
   * @param groupSummary  summary of the entries of this group, not {@code null}
   *
   * @return  number of visible child level entries
   */
  private int getVisibleGroupEntryMessageCount(@NotNull GroupSummary groupSummary) {
    return getEffectiveVisibility().isShowEntries() ? groupSummary.childLevelEntryCount() : 0;
  }


  /** {@inheritDoc} */
  @Override
  public int getParentLevelEntryCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    return switch(getEffectiveVisibility()) {
      case HIDDEN -> 0;
      case SHOW_HEADER_ONLY, SHOW_HEADER_ALWAYS -> 1;
      default -> getParentLevelEntryCount(buildGroupSummary(levelLimit, matcher));
    };
  }


  /**
   * Returns the number of entries this group contributes to the level of its parent, taking its effective visibility
   * into account. A visible header counts as one entry; a flattened group contributes its child level entries.
   *
   * @param groupSummary  summary of the entries of this group, not {@code null}
   *
   * @return  number of entries at the parent level
   */
  private int getParentLevelEntryCount(@NotNull GroupSummary groupSummary)
  {
    return switch(getEffectiveVisibility()) {
      case HIDDEN -> 0;
      case SHOW_HEADER_ONLY, SHOW_HEADER_ALWAYS -> 1;
      case SHOW_HEADER_IF_NOT_EMPTY -> getVisibleGroupEntryMessageCount(groupSummary) > 0 ? 1 : 0;
      case FLATTEN -> getVisibleGroupEntryMessageCount(groupSummary);
      case FLATTEN_ON_SINGLE_ENTRY -> min(getVisibleGroupEntryMessageCount(groupSummary), 1);
    };
  }


  /**
   * Computes the visible entry count, the child level entry count and the header level of this group in a single
   * traversal of its entries. The values do not take the visibility of this group into account.
   *
   * @param levelLimit  maximum level to consider, not {@code null}
   * @param matcher     message matcher, not {@code null}
   *
   * @return  summary of the entries of this group, never {@code null}
   */
  private @NotNull GroupSummary buildGroupSummary(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    levelLimit = min(this.levelLimit, levelLimit);

    var entryCount = 0;
    var childLevelEntryCount = 0;
    Level headerLevel = LOWEST;

    for(var entry: entries)
    {
      if (entry instanceof ProtocolGroupImpl<M> group)
      {
        final var groupSummary = group.buildGroupSummary(levelLimit, matcher);
        final var visibleEntryCount = group.getVisibleEntryCount(groupSummary);

        entryCount += visibleEntryCount;
        childLevelEntryCount += group.getParentLevelEntryCount(groupSummary);

        if (visibleEntryCount > 0)
          headerLevel = max(headerLevel, groupSummary.headerLevel());
      }
      else if (entry.matches0(levelLimit, matcher, false))
      {
        entryCount++;
        childLevelEntryCount++;
        headerLevel = max(headerLevel, min(((InternalProtocolEntry.Message<M>)entry).getLevel(), levelLimit));
      }
    }

    return new GroupSummary(entryCount, childLevelEntryCount, min(levelLimit, headerLevel));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup.MessageParameterBuilder<M> setGroupMessage(@NotNull String message)
  {
    groupMessage = new GroupMessage(factory
        .getMessageProcessor()
        .processMessage(requireNonNull(message, "message must not be null")));

    return new ParameterBuilderImpl(groupMessage);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup<M> removeGroupMessage()
  {
    groupMessage = null;

    return this;
  }


  /**
   * {@inheritDoc}
   * <p>
   * The new name is registered before the old name is released, so if the new name is not unique, the group keeps its
   * current name.
   */
  @Override
  public @NotNull ProtocolGroup<M> setName(String name)
  {
    if (name == null || name.isEmpty())
    {
      if (this.name != null)
        groupsByName.remove(this.name, this);

      this.name = null;
    }
    else if (!name.equals(this.name))
    {
      if (groupsByName.putIfAbsent(name, this) != null)
        throw new ProtocolException("group name '" + name + "' must be unique");

      if (this.name != null)
        groupsByName.remove(this.name, this);

      this.name = name;
    }

    return this;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Optional<ProtocolGroup<M>> getGroupByName(@NotNull String name) {
    return name.equals(this.name) ? Optional.of(this) : super.getGroupByName(name);
  }


  /**
   * {@inheritDoc}
   * <p>
   * After the descendant groups, this group itself is passed to {@code action} if its name matches {@code regex}.
   */
  @Override
  void forEachGroupByRegex0(@NotNull Pattern regex, @NotNull Consumer<ProtocolGroup<M>> action)
  {
    super.forEachGroupByRegex0(regex, action);

    if (name != null && regex.matcher(name).matches())
      action.accept(this);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup.ProtocolMessageBuilder<M> add(@NotNull Level level) {
    return new MessageBuilder(requireNonNull(level, "level must not be null"));
  }


  /** {@inheritDoc} */
  @Override
  @SuppressWarnings("unchecked")
  public @NotNull Protocol<M> getRootProtocol() {
    return parent.isProtocolGroup() ? ((ProtocolGroup<M>)parent).getRootProtocol() : parent;
  }


  /** {@inheritDoc} */
  @Override
  public boolean matches0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher, boolean messageOnly)
  {
    final var effectiveVisibility = getEffectiveVisibility();

    if (!messageOnly && (effectiveVisibility == SHOW_HEADER_ONLY || effectiveVisibility == SHOW_HEADER_ALWAYS))
      return true;

    return effectiveVisibility.isShowEntries() && super.matches0(min(this.levelLimit, levelLimit), matcher, messageOnly);
  }


  /** {@inheritDoc} */
  @Override
  public boolean matches(@NotNull MessageMatcher matcher) {
    return matches0(levelLimit, matcher, true);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolIterator<M> iterator(@NotNull MessageMatcher matcher)
  {
    return new ProtocolStructureIterator.ForGroup<>(levelLimit, matcher, 0, this,
        false, false, true);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup.TargetTagBuilder<M> propagate(@NotNull TagSelector tagSelector) {
    return new PropagationBuilder(tagSelector);
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup.TargetTagBuilder<M> propagate(@NotNull String tagSelectorExpression) {
    return propagate(factory.parseTagSelector(tagSelectorExpression));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup<M> set(@NotNull String parameter, Object value)
  {
    parameterMap.put(parameter, value);
    return this;
  }


  /** {@inheritDoc} */
  @Override
  public String toString()
  {
    final var s = new StringBuilder("ProtocolGroup(id=").append(getId())
        .append(",visibility=").append(visibility);

    if (compare(levelLimit, HIGHEST) < 0)
      s.append(",levelLimit=").append(levelLimit);
    if (name != null)
      s.append(",name=").append(name);
    if (!parameterMap.isEmpty())
    {
      s.append(",params=").append(parameterMap.stream().map(Entry::toString)
          .collect(joining(",", "{", "}")));
    }

    return s.append(')').toString();
  }




  /**
   * Message builder for messages added to this protocol group.
   */
  private class MessageBuilder
      extends AbstractMessageBuilder<M,ProtocolGroup.ProtocolMessageBuilder<M>,ProtocolGroup.MessageParameterBuilder<M>>
      implements ProtocolGroup.ProtocolMessageBuilder<M>
  {
    /**
     * Creates a message builder for a message with the given level.
     *
     * @param level  level of the message, not {@code null}
     */
    private MessageBuilder(@NotNull Level level) {
      super(ProtocolGroupImpl.this, level);
    }


    /** {@inheritDoc} */
    @Override
    protected @NotNull ProtocolGroup.MessageParameterBuilder<M> createMessageParameterBuilder(
        @NotNull ProtocolMessageEntry<M> message) {
      return new ParameterBuilderImpl(message);
    }
  }




  /**
   * Visible entries of a group, computed in a single traversal.
   *
   * @param entryCount            number of visible entries
   * @param childLevelEntryCount  number of visible entries at the child level, with entries of flattened groups counted
   *                              as direct entries
   * @param headerLevel           highest level of the visible entries, limited by the level limit
   */
  private record GroupSummary(int entryCount, int childLevelEntryCount, @NotNull Level headerLevel) {
  }




  /**
   * Internal representation of the group header message.
   */
  private final class GroupMessage extends AbstractGenericMessage<M>
  {
    /**
     * Creates a group header message, inheriting the parameters of the enclosing group.
     *
     * @param messageWithId  internal message object together with its message id, not {@code null}
     */
    private GroupMessage(@NotNull MessageWithId<M> messageWithId) {
      super(messageWithId, ProtocolGroupImpl.this.parameterMap);
    }


    /** {@inheritDoc} */
    @Override
    public String toString()
    {
      final var s = new StringBuilder("GroupMessage(id=").append(getMessageId())
          .append(",message=").append(getMessage());

      if (!parameterMap.isEmpty())
      {
        s.append(",params=").append(parameterMap.stream().map(Entry::toString)
            .collect(joining(",", "{", "}")));
      }

      return s.append(')').toString();
    }
  }




  /**
   * Parameter builder for the group header message and messages added to this group. Group
   * configuration calls are delegated to the enclosing protocol group.
   */
  private class ParameterBuilderImpl
      extends AbstractParameterBuilder<M,ProtocolGroup.MessageParameterBuilder<M>,ProtocolGroup.ProtocolMessageBuilder<M>>
      implements ProtocolGroup.MessageParameterBuilder<M>
  {
    /**
     * Creates a parameter builder for the given message.
     *
     * @param message  group header message or message of this group to set parameters on, not {@code null}
     */
    private ParameterBuilderImpl(AbstractGenericMessage<M> message) {
      super(ProtocolGroupImpl.this, message);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Visibility getVisibility() {
      return ProtocolGroupImpl.this.getVisibility();
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Visibility getEffectiveVisibility() {
      return ProtocolGroupImpl.this.getEffectiveVisibility();
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> setVisibility(@NotNull Visibility visibility) {
      return ProtocolGroupImpl.this.setVisibility(visibility);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Level getLevelLimit() {
      return ProtocolGroupImpl.this.getLevelLimit();
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> setLevelLimit(@NotNull Level level) {
      return ProtocolGroupImpl.this.setLevelLimit(level);
    }


    /** {@inheritDoc} */
    @Override
    public boolean isHeaderVisible(@NotNull MessageMatcher matcher) {
      return ProtocolGroupImpl.this.isHeaderVisible(matcher);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup.MessageParameterBuilder<M> setGroupMessage(@NotNull String message) {
      return ProtocolGroupImpl.this.setGroupMessage(message);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> removeGroupMessage() {
      return ProtocolGroupImpl.this.removeGroupMessage();
    }


    /** {@inheritDoc} */
    @Override
    public String getName() {
      return ProtocolGroupImpl.this.getName();
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> setName(String uniqueId) {
      return ProtocolGroupImpl.this.setName(uniqueId);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull Protocol<M> getRootProtocol() {
      return ProtocolGroupImpl.this.getRootProtocol();
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolIterator<M> iterator(@NotNull MessageMatcher matcher) {
      return ProtocolGroupImpl.this.iterator(matcher);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup.TargetTagBuilder<M> propagate(@NotNull TagSelector tagSelector) {
      return (ProtocolGroup.TargetTagBuilder<M>)super.propagate(tagSelector);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup.TargetTagBuilder<M> propagate(@NotNull String tagSelectorExpression) {
      return (ProtocolGroup.TargetTagBuilder<M>)super.propagate(tagSelectorExpression);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> set(@NotNull String parameter, Object value)
    {
      parameterMap.put(parameter, value);
      return this;
    }


    /** {@inheritDoc} */
    @Override
    public <T> T get(@NotNull String parameter, @NotNull Class<T> type) {
      return ProtocolGroupImpl.this.get(parameter, type);
    }
  }




  /**
   * Tag propagation builder for propagation rules defined on this protocol group.
   */
  private class PropagationBuilder
      extends AbstractPropagationBuilder<M,ProtocolGroup.ProtocolMessageBuilder<M>>
      implements ProtocolGroup.TargetTagBuilder<M>
  {
    /**
     * Creates a propagation builder for the given source tag selector.
     *
     * @param tagSelector  tag selector identifying the messages to propagate tags to, not {@code null}
     */
    PropagationBuilder(@NotNull TagSelector tagSelector) {
      super(ProtocolGroupImpl.this, tagSelector);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> to(@NotNull String targetTagName) {
      return (ProtocolGroup<M>)super.to(targetTagName);
    }


    /** {@inheritDoc} */
    @Override
    public @NotNull ProtocolGroup<M> to(@NotNull String ... targetTagNames) {
      return (ProtocolGroup<M>)super.to(targetTagNames);
    }
  }
}
