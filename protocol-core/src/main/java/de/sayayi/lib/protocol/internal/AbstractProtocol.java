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
import de.sayayi.lib.protocol.Protocol.ProtocolMessageBuilder;
import de.sayayi.lib.protocol.ProtocolEntry;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFormatter;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupEndEntry;
import de.sayayi.lib.protocol.ProtocolIterator.GroupStartEntry;
import de.sayayi.lib.protocol.ProtocolIterator.MessageEntry;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolEnd;
import de.sayayi.lib.protocol.ProtocolIterator.ProtocolStart;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.exception.ProtocolException;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static java.util.Objects.requireNonNull;
import static java.util.Spliterator.DISTINCT;
import static java.util.Spliterator.NONNULL;
import static java.util.Spliterator.ORDERED;


/**
 * Base implementation for {@link Protocol} that provides common functionality shared by root protocols and protocol
 * groups. It manages the protocol's entry list, parameter map, tag propagation, and provides the core implementation
 * for querying, iterating, and formatting protocol entries.
 *
 * @param <M>  internal message object type
 * @param <B>  protocol message builder type
 *
 * @author Jeroen Gremmen
 * @since 0.1.0
 */
@Internal
abstract class AbstractProtocol<M,B extends ProtocolMessageBuilder<M>>
    implements Protocol<M>, InternalProtocolQueryable
{
  /** Source of the unique ids assigned to protocol instances. */
  private static final AtomicLong PROTOCOL_ID = new AtomicLong(0);

  /** Wrapper types for primitive types, used to match primitive types against (boxed) parameter values. */
  private static final Map<Class<?>,Class<?>> PRIMITIVE_WRAPPER_TYPES = Map.of(
      boolean.class, Boolean.class,
      byte.class, Byte.class,
      char.class, Character.class,
      short.class, Short.class,
      int.class, Integer.class,
      long.class, Long.class,
      float.class, Float.class,
      double.class, Double.class);

  /** Unique id of this protocol. */
  private final long id;

  /** Factory this protocol was created by. */
  final @NotNull ProtocolFactory<M> factory;

  /** Parameters of this protocol, inheriting the parameters of the parent protocol, if any. */
  final @NotNull ParameterMap parameterMap;

  /** Messages and groups of this protocol, in the order they were added. */
  final @NotNull List<InternalProtocolEntry<M>> entries;

  /** Tag propagation rules of this protocol: target tag names by source tag selector, in definition order. */
  final @NotNull Map<TagSelector,Set<String>> tagPropagationMap;

  /**
   * Named groups by name, shared by the root protocol and all of its groups. Registering a name is atomic, so group
   * names remain unique even if separate groups are used by different threads.
   */
  final @NotNull ConcurrentMap<String,ProtocolGroup<M>> groupsByName;


  /**
   * Creates a new protocol with a unique id using the given factory. A protocol group inherits the parameters and
   * shares the group name registry of its parent protocol.
   *
   * @param factory  protocol factory, not {@code null}
   * @param parent   parent protocol, or {@code null} for a root protocol
   */
  protected AbstractProtocol(@NotNull ProtocolFactory<M> factory, AbstractProtocol<M,?> parent)
  {
    id = PROTOCOL_ID.incrementAndGet();

    this.factory = factory;

    parameterMap = new ParameterMap(parent == null ? null : parent.parameterMap);
    groupsByName = parent == null ? new ConcurrentHashMap<>() : parent.groupsByName;
    entries = new ArrayList<>(8);
    tagPropagationMap = new LinkedHashMap<>(8);
  }


  /** {@inheritDoc} */
  @Contract(pure = true)
  public long getId() {
    return id;
  }


  /** {@inheritDoc} */
  @Contract(pure = true)
  public @NotNull ProtocolFactory<M> getFactory() {
    return factory;
  }


  /**
   * Returns the set of tag names extended with any propagated tags that apply based on the configured tag propagation
   * rules of this protocol and its parent protocols.
   * <p>
   * All propagation rules are evaluated independently against the original {@code tags}. Target tags added by one rule
   * are not considered when evaluating other rules, so the result does not depend on the order in which rules were
   * defined.
   *
   * @param tags  original tag names, not {@code null}
   *
   * @return  tag names including propagated tags, never {@code null}
   */
  @Contract(pure = true)
  protected final @NotNull Set<String> getPropagatedTags(@NotNull Set<String> tags)
  {
    final var propagatedTags = new TreeSet<>(tags);

    collectPropagatedTags(tags, propagatedTags);

    return propagatedTags;
  }


  /**
   * Adds the target tags of all propagation rules of this protocol whose tag selector matches {@code tags} to
   * {@code propagatedTags}.
   *
   * @param tags            original tag names to match the propagation rules against, not {@code null}
   * @param propagatedTags  set receiving the target tags of matching rules, not {@code null}
   */
  @Contract(mutates = "param2")
  void collectPropagatedTags(@NotNull Set<String> tags, @NotNull Set<String> propagatedTags)
  {
    for(var tagPropagation: tagPropagationMap.entrySet())
      if (tagPropagation.getKey().match(tags))
        propagatedTags.addAll(tagPropagation.getValue());
  }


  /**
   * Creates a new message builder for the given severity level.
   *
   * @param level  message level, not {@code null}
   *
   * @return  message builder, never {@code null}
   */
  public abstract @NotNull B add(@NotNull Level level);


  /** {@inheritDoc} */
  @Override
  public boolean matches(@NotNull String matcher) {
    return matches(factory.parseMessageMatcher(matcher));
  }


  /**
   * Tells whether any entry of this protocol matches the given matcher, constrained by the given level limit.
   *
   * @param levelLimit   maximum level to consider, not {@code null}
   * @param matcher      message matcher, not {@code null}
   * @param messageOnly  {@code true} to match only message entries, {@code false} to include group structure
   *
   * @return  {@code true} if at least one matching entry exists, {@code false} otherwise
   */
  @Override
  public boolean matches0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher, boolean messageOnly)
  {
    for(var entry: entries)
      if (entry.matches0(levelLimit, matcher, messageOnly))
        return true;

    return false;
  }


  /**
   * Returns the protocol entries matching the given level limit and matcher. Group entries are always wrapped in an
   * adapter applying the level limit; message entries are wrapped only if their level exceeds the limit.
   *
   * @param levelLimit  maximum level to consider, not {@code null}
   * @param matcher     message matcher for filtering, not {@code null}
   *
   * @return  list of matching protocol entries, never {@code null}
   */
  @NotNull List<ProtocolEntry<M>> getEntries(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    final var filteredEntries = new ArrayList<ProtocolEntry<M>>();

    for(var entry: entries)
      if (entry.matches0(levelLimit, matcher, false))
      {
        filteredEntries.add(entry instanceof InternalProtocolEntry.Group
            ? ProtocolGroupEntryAdapter.from(levelLimit, (InternalProtocolEntry.Group<M>)entry)
            : ProtocolMessageEntryAdapter.from(levelLimit, (InternalProtocolEntry.Message<M>)entry));
      }

    return filteredEntries;
  }


  /**
   * Returns the number of visible entries of this protocol matching the given matcher, constrained by the given level
   * limit.
   *
   * @param levelLimit  maximum level to consider, not {@code null}
   * @param matcher     message matcher, not {@code null}
   *
   * @return  number of visible entries &gt;= 0
   */
  @Override
  public int getVisibleEntryCount0(@NotNull Level levelLimit, @NotNull MessageMatcher matcher)
  {
    var count = 0;

    for(var entry: entries)
      count += entry.getVisibleEntryCount0(levelLimit, matcher);

    return count;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Optional<ProtocolGroup<M>> getGroupByName(@NotNull String name)
  {
    final var group = groupsByName.get(requireNonNull(name, "name must not be null"));

    if (group != null)
      for(Protocol<M> protocol = group; protocol != null; protocol = protocol.getParent())
        if (protocol == this)
          return Optional.of(group);

    return Optional.empty();
  }


  /** {@inheritDoc} */
  @Override
  public final void forEachGroupByRegex(@NotNull String regex, @NotNull Consumer<ProtocolGroup<M>> action)
  {
    if (requireNonNull(regex, "regex must not be null").isEmpty())
      throw new ProtocolException("regex must not be empty");

    forEachGroupByRegex0(Pattern.compile(regex), requireNonNull(action, "action must not be null"));
  }


  /**
   * Performs {@code action} on all descendant groups with names matching {@code regex}.
   *
   * @param regex   compiled regular expression for matching group names, not {@code null}
   * @param action  action to perform on matching groups, not {@code null}
   *
   * @since 1.7.0
   */
  void forEachGroupByRegex0(@NotNull Pattern regex, @NotNull Consumer<ProtocolGroup<M>> action) {
    groupIterator().forEachRemaining(group -> ((ProtocolGroupImpl<M>)group).forEachGroupByRegex0(regex, action));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull ProtocolGroup<M> createGroup()
  {
    @SuppressWarnings("unchecked")
    final var group = new ProtocolGroupImpl<>((AbstractProtocol<M,ProtocolMessageBuilder<M>>)this);

    entries.add(group);

    return group;
  }


  /**
   * {@inheritDoc}
   * <p>
   * The uniqueness of {@code name} is checked before the group is created, so if the name is not unique, no group is
   * added to this protocol.
   */
  @Override
  public @NotNull ProtocolGroup<M> createGroup(String name)
  {
    @SuppressWarnings("unchecked")
    final var group = new ProtocolGroupImpl<>((AbstractProtocol<M,ProtocolMessageBuilder<M>>)this);

    // registers the name atomically and throws before the group is attached if the name is not unique
    group.setName(name);
    entries.add(group);

    return group;
  }


  /** {@inheritDoc} */
  @Override
  @SuppressWarnings("unchecked")
  public <T> T get(@NotNull String parameter, @NotNull Class<T> type)
  {
    if (type == void.class || type == Void.class)
      throw new IllegalArgumentException("type must not be void");

    final var valueType = type.isPrimitive() ? PRIMITIVE_WRAPPER_TYPES.get(type) : type;
    final var value = parameterMap.get(parameter);

    return valueType.isInstance(value) ? (T)value : null;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Spliterator<DepthEntry<M>> spliterator(@NotNull MessageMatcher matcher) {
    return new ProtocolSpliterator<>(iterator(matcher));
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Iterator<ProtocolGroup<M>> groupIterator() {
    return new GroupIterator();
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Spliterator<ProtocolGroup<M>> groupSpliterator() {
    return Spliterators.spliterator(groupIterator(), entries.size(), DISTINCT | ORDERED | NONNULL);
  }


  /** {@inheritDoc} */
  @Override
  public <R> R format(@NotNull ProtocolFormatter<M,R> formatter, @NotNull MessageMatcher matcher)
  {
    // initialize formatter
    formatter.init(factory, matcher, countGroupDepth() + (isProtocolGroup() ? 1 : 0));

    iterator(matcher).forEachRemaining(entry -> {
      if (entry instanceof MessageEntry)
        formatter.message((MessageEntry<M>)entry);
      else if (entry instanceof GroupStartEntry)
        formatter.groupStart((GroupStartEntry<M>)entry);
      else if (entry instanceof GroupEndEntry)
        formatter.groupEnd((GroupEndEntry<M>)entry);
      else if (entry instanceof ProtocolStart)
        formatter.protocolStart();
      else if (entry instanceof ProtocolEnd)
        formatter.protocolEnd();
    });

    return formatter.getResult();
  }


  /**
   * Returns the maximum nesting depth of groups contained in this protocol.
   *
   * @return  maximum group depth (&gt;= 0)
   */
  @Contract(pure = true)
  int countGroupDepth()
  {
    var depth = 0;

    for(var entry: entries)
      if (entry instanceof ProtocolGroupImpl)
        depth = Math.max(depth, 1 + ((ProtocolGroupImpl<M>)entry).countGroupDepth());

    return depth;
  }


  /**
   * Two protocols are considered equal if they share the same unique protocol id.
   *
   * @param o  object to compare with
   *
   * @return  {@code true} if {@code o} is a protocol with the same id, {@code false} otherwise
   */
  @Override
  public boolean equals(Object o) {
    return this == o || o instanceof AbstractProtocol && id == ((AbstractProtocol<?,?>)o).id;
  }


  /**
   * Returns a hash code derived from the unique protocol id.
   *
   * @return  hash code for this protocol
   */
  @Override
  public int hashCode() {
    return Long.hashCode(id);
  }




  /**
   * Iterator over the direct child groups of this protocol, skipping non-group entries.
   *
   * @since 0.7.0
   */
  protected final class GroupIterator implements Iterator<ProtocolGroup<M>>
  {
    /** Iterator over all entries of the enclosing protocol. */
    private final Iterator<InternalProtocolEntry<M>> iterator;

    /** Next group to be returned, or {@code null} if there are no more groups. */
    private ProtocolGroup<M> next;


    /**
     * Creates a new group iterator over the entries of the enclosing protocol.
     */
    private GroupIterator()
    {
      iterator = entries.iterator();
      findNext();
    }


    /**
     * Advances {@link #next} to the next group entry, or sets it to {@code null} if there is none.
     */
    @SuppressWarnings("unchecked")
    private void findNext()
    {
      while(iterator.hasNext())
      {
        var entry = iterator.next();
        if (entry instanceof ProtocolGroup)
        {
          next = (ProtocolGroup<M>)entry;
          return;
        }
      }

      next = null;
    }


    /** {@inheritDoc} */
    @Override
    public boolean hasNext() {
      return next != null;
    }


    /** {@inheritDoc} */
    @Override
    public ProtocolGroup<M> next()
    {
      if (!hasNext())
        throw new NoSuchElementException();

      var nextGroup = next;
      findNext();

      return nextGroup;
    }
  }
}
