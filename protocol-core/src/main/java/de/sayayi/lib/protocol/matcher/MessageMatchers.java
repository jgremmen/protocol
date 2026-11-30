/*
 * Copyright 2021 Jeroen Gremmen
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
package de.sayayi.lib.protocol.matcher;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolEntry.Message;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.TagSelector;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;
import de.sayayi.lib.protocol.matcher.internal.Conjunction;
import de.sayayi.lib.protocol.matcher.internal.Disjunction;
import de.sayayi.lib.protocol.matcher.internal.LevelMatcher;
import de.sayayi.lib.protocol.matcher.internal.Negation;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import static de.sayayi.lib.protocol.Level.Shared.HIGHEST;
import static de.sayayi.lib.protocol.Level.compare;
import static de.sayayi.lib.protocol.Level.min;
import static de.sayayi.lib.protocol.ProtocolFactory.DEFAULT_TAG_NAME;
import static de.sayayi.lib.protocol.matcher.internal.BooleanMatcher.ANY;
import static de.sayayi.lib.protocol.matcher.internal.BooleanMatcher.NONE;
import static java.util.Arrays.asList;
import static java.util.Objects.requireNonNull;


/**
 * A comprehensive collection of factory methods for creating {@link MessageMatcher} instances.
 * <p>
 * All methods return {@link Junction} instances, which support fluent logical composition via
 * {@link Junction#and(MessageMatcher) and} and {@link Junction#or(MessageMatcher) or}.
 * <p>
 * Matchers can filter messages by various criteria including:
 * <ul>
 *   <li>
 *     Message level – {@link #isDebug()}, {@link #isInfo()}, {@link #isWarn()}, {@link #isError()}, {@link #is(Level)},
 *     {@link #between(Level, Level)}
 *   </li>
 *   <li>
 *     Tag names – {@link #hasTag(String)}, {@link #hasAnyOf(String...)}, {@link #hasAllOf(String...)},
 *     {@link #hasNoneOf(String...)}
 *   </li>
 *   <li>
 *     Parameters – {@link #hasParam(String)}, {@link #hasParamValue(String)}, {@link #hasParamValue(String, Object)}
 *   </li>
 *   <li>
 *     Throwables – {@link #hasThrowable()}, {@link #hasThrowable(Class)}
 *   </li>
 *   <li>
 *     Message identity – {@link #hasMessage(String)}
 *   </li>
 *   <li>
 *     Protocol structure – {@link #inGroup()}, {@link #inGroup(String)}, {@link #inGroupRegex(String)},
 *     {@link #inRoot()}, {@link #inProtocol(Protocol)}
 *   </li>
 *   <li>
 *     Boolean – {@link #any()}, {@link #none()}, {@link #not(MessageMatcher)}
 *   </li>
 *   <li>
 *     Tag selector – {@link #is(TagSelector)}
 *   </li>
 * </ul>
 *
 * @author Jeroen Gremmen
 * @since 1.0.0
 *
 * @see MessageMatcher
 * @see Junction
 */
public final class MessageMatchers
{
  private MessageMatchers() {}


  /**
   * Return a message matcher which matches every message.
   *
   * @return  matcher instance which matches every message, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction any() {
    return ANY;
  }


  /**
   * Return a message matcher which matches no message.
   *
   * @return  matcher instance which matches no message, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction none() {
    return NONE;
  }


  /**
   * Return a message matcher which negates the given {@code matcher}.
   *
   * @param matcher  matcher to negate, not {@code null}
   *
   * @return  negated matcher, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction not(@NotNull MessageMatcher matcher) {
    return Negation.of(requireNonNull(matcher, "matcher must not be null"));
  }


  static final Junction HAS_THROWABLE_MATCHER = new Junction() {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getThrowable() != null;
    }


    @Override
    public String toString() {
      return "throwable";
    }
  };


  /**
   * Return a message matcher which matches every message having a throwable associated with it.
   *
   * @return  throwable message matcher, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction hasThrowable() {
    return HAS_THROWABLE_MATCHER;
  }


  /**
   * Return a message matcher which matches every message having a throwable of the given {@code type} associated with
   * it.
   *
   * @param type  throwable type to check for, not {@code null}
   *
   * @return  throwable message matcher, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction hasThrowable(@NotNull Class<? extends Throwable> type)
  {
    if (requireNonNull(type, "type must not be null") == Throwable.class)
      return HAS_THROWABLE_MATCHER;

    return new ThrowableTypeMatcher(type);
  }


  /**
   * Return a message matcher which matches every message having a specific tag associated with it.
   * <p>
   * If {@code tagName} is empty, the returned matcher matches no message. If {@code tagName} equals the
   * {@linkplain de.sayayi.lib.protocol.ProtocolFactory#DEFAULT_TAG_NAME default tag name}, the returned matcher matches
   * every message.
   *
   * @param tagName  tag name to check for, not {@code null}
   *
   * @return  tag message matcher, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction hasTag(@NotNull String tagName)
  {
    if (requireNonNull(tagName, "tagName must not be null").isEmpty())
      return NONE;
    else if (DEFAULT_TAG_NAME.equals(tagName))
      return ANY;

    return new TagMatcher(tagName);
  }


  /**
   * Return a message matcher which matches every message having at least one of the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  disjunctive tag matcher, never {@code null}
   *
   * @see #hasAnyOf(String...)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasAnyOf(@NotNull Collection<String> tagNames)
  {
    final var uniqueTagNames = new TreeSet<>(requireTagNames(tagNames));
    uniqueTagNames.remove("");

    if (uniqueTagNames.remove(DEFAULT_TAG_NAME))
      return ANY;
    else if (uniqueTagNames.isEmpty())
      return NONE;

    return Disjunction.of(uniqueTagNames
        .stream()
        .map(MessageMatchers::hasTag)
        .toArray(MessageMatcher[]::new));
  }


  /**
   * Return a message matcher which matches every message having at least one of the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  disjunctive tag matcher, never {@code null}
   *
   * @see #hasAnyOf(Collection)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasAnyOf(@NotNull String... tagNames) {
    return hasAnyOf(asList(requireNonNull(tagNames, "tagNames must not be null")));
  }


  /**
   * Return a message matcher which matches every message having all the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  conjunctive tag matcher, never {@code null}
   *
   * @see #hasAllOf(String...)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasAllOf(@NotNull Collection<String> tagNames)
  {
    final var uniqueTagNames = new TreeSet<>(requireTagNames(tagNames));
    final var hasDefaultTag = uniqueTagNames.remove(DEFAULT_TAG_NAME);

    if (uniqueTagNames.remove(""))
      return NONE;
    else if (uniqueTagNames.isEmpty())
      return hasDefaultTag ? ANY : NONE;

    return Conjunction.of(uniqueTagNames
        .stream()
        .map(MessageMatchers::hasTag)
        .toArray(MessageMatcher[]::new));
  }


  /**
   * Return a message matcher which matches every message having all the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  conjunctive tag matcher, never {@code null}
   *
   * @see #hasAllOf(Collection)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasAllOf(@NotNull String... tagNames) {
    return hasAllOf(asList(requireNonNull(tagNames, "tagNames must not be null")));
  }


  /**
   * Return a message matcher which matches every message having none of the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  negated disjunctive tag matcher, never {@code null}
   *
   * @see #hasNoneOf(String...)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasNoneOf(@NotNull Collection<String> tagNames) {
    return not(hasAnyOf(tagNames));
  }


  /**
   * Return a message matcher which matches every message having none of the given tag names associated with it.
   *
   * @param tagNames  tag names to check for, not {@code null}
   *
   * @return  negated disjunctive tag matcher, never {@code null}
   *
   * @see #hasNoneOf(Collection)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasNoneOf(@NotNull String... tagNames) {
    return hasNoneOf(asList(requireNonNull(tagNames, "tagNames must not be null")));
  }


  /**
   * Return a message matcher based on the given {@link TagSelector}.
   *
   * @param tagSelector  tag selector to convert, not {@code null}
   *
   * @return  matcher backed by the given tag selector, never {@code null}
   *
   * @see TagSelector#asMessageMatcher()
   */
  @Contract(pure = true)
  public static @NotNull Junction is(@NotNull TagSelector tagSelector) {
    return requireNonNull(tagSelector, "tagSelector must not be null").asMessageMatcher().asJunction();
  }


  /**
   * Return a message matcher which matches every message having a parameter with the given name, regardless of its
   * value.
   *
   * @param parameterName  parameter name to check for, not {@code null}
   *
   * @return  parameter matcher, never {@code null}
   *
   * @see #hasParamValue(String)
   * @see #hasParamValue(String, Object)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasParam(@NotNull String parameterName)
  {
    if (requireNonNull(parameterName, "parameterName must not be null").isEmpty())
      return NONE;

    return new ParamMatcher(parameterName);
  }


  /**
   * Return a message matcher which matches every message having a parameter with the given name and a non-{@code null}
   * value.
   *
   * @param parameterName  parameter name to check for, not {@code null}
   *
   * @return  parameter value matcher, never {@code null}
   *
   * @see #hasParam(String)
   * @see #hasParamValue(String, Object)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasParamValue(@NotNull String parameterName)
  {
    if (requireNonNull(parameterName, "parameterName must not be null").isEmpty())
      return NONE;

    return new ParamValueMatcher(parameterName);
  }


  /**
   * Return a message matcher which matches every message having a parameter with the given name and a value equal to
   * {@code value}.
   *
   * @param parameterName  parameter name to check for, not {@code null}
   * @param value          expected parameter value, may be {@code null}
   *
   * @return  parameter value matcher, never {@code null}
   *
   * @see #hasParam(String)
   * @see #hasParamValue(String)
   */
  @Contract(pure = true)
  public static @NotNull Junction hasParamValue(@NotNull String parameterName, Object value)
  {
    if (requireNonNull(parameterName, "parameterName must not be null").isEmpty())
      return NONE;

    return new ParamValueEqualsMatcher(parameterName, value);
  }


  /**
   * Create a matcher which checks for messages with a level which is at least {@code DEBUG}.
   *
   * @return  matcher instance which checks for messages with a level &gt;= {@code DEBUG}, never {@code null}
   *
   * @see #is(Level)
   * @see Level.Shared#DEBUG
   */
  @Contract(pure = true)
  public static @NotNull Junction isDebug() {
    return LevelMatcher.DEBUG;
  }


  /**
   * Create a matcher which checks for messages with a level which is at least {@code INFO}.
   *
   * @return  matcher instance which checks for messages with a level &gt;= {@code INFO}, never {@code null}
   *
   * @see #is(Level)
   * @see Level.Shared#INFO
   */
  @Contract(pure = true)
  public static @NotNull Junction isInfo() {
    return LevelMatcher.INFO;
  }


  /**
   * Create a matcher which checks for messages with a level which is at least {@code WARN}.
   *
   * @return  matcher instance which checks for messages with a level &gt;= {@code WARN}, never {@code null}
   *
   * @see #is(Level)
   * @see Level.Shared#WARN
   */
  @Contract(pure = true)
  public static @NotNull Junction isWarn() {
    return LevelMatcher.WARN;
  }


  /**
   * Create a matcher which checks for messages with a level which is at least {@code ERROR}.
   *
   * @return  matcher instance which checks for messages with a level &gt;= {@code ERROR}, never {@code null}
   *
   * @see #is(Level)
   * @see Level.Shared#ERROR
   */
  @Contract(pure = true)
  public static @NotNull Junction isError() {
    return LevelMatcher.ERROR;
  }


  /**
   * Create a matcher which checks for messages with a level which is at least {@code level}.
   *
   * @param level  lowest level to match, not {@code null}
   *
   * @return  matcher instance which checks for messages with level &gt;= {@code level}, never {@code null}
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Junction is(@NotNull Level level) {
    return LevelMatcher.of(requireNonNull(level, "level must not be null"));
  }


  /**
   * Create a matcher which checks for messages with a level between {@code levelLow} and {@code levelHigh}.
   *
   * @param levelLow   lowest level to match, not {@code null}
   * @param levelHigh  highest level to match, not {@code null}
   *
   * @return  matcher instance which checks for messages with level between {@code levelLow} and {@code levelHigh}
   *
   * @throws IllegalArgumentException  if {@code levelLow} is more severe than {@code levelHigh}
   */
  @Contract(pure = true)
  public static @NotNull Junction between(@NotNull Level levelLow, @NotNull Level levelHigh)
  {
    requireNonNull(levelLow, "levelLow must not be null");
    requireNonNull(levelHigh, "levelHigh must not be null");

    if (compare(levelLow, levelHigh) > 0)
    {
      throw new IllegalArgumentException("levelLow (" + levelLow + ") must not be more severe than levelHigh (" +
          levelHigh + ')');
    }

    if (Level.equals(levelHigh, HIGHEST))
      return is(levelLow);

    return new BetweenMatcher(levelLow, levelHigh);
  }


  /**
   * Create a matcher which checks for messages with the given {@code messageId}.
   *
   * @param messageId  message id to match, not {@code null}
   *
   * @return  matcher instance which checks for messages with the given {@code messageId}, never {@code null}
   */
  @Contract(pure = true)
  public static @NotNull Junction hasMessage(@NotNull String messageId)
  {
    if (requireNonNull(messageId, "messageId must not be null").isEmpty())
      return NONE;

    return new MessageIdMatcher(messageId);
  }


  private static final Junction IN_GROUP_MATCHER = new Junction() {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getProtocol().isProtocolGroup();
    }


    @Override
    public String toString() {
      return "in-group";
    }
  };


  /**
   * Create a matcher which checks for messages that are contained in a protocol group.
   *
   * @return  matcher instance which checks for messages that are contained in a protocol group, never {@code null}
   *
   * @see #inGroup(String)
   *
   * @since 1.1.0
   */
  @Contract(pure = true)
  public static @NotNull Junction inGroup() {
    return IN_GROUP_MATCHER;
  }


  /**
   * Create a matcher which checks for messages that are contained in a protocol group with name equal to
   * {@code groupName}.
   * <p>
   * If {@code groupName} is empty, any protocol group will match, regardless of its name.
   *
   * @param groupName  name of the protocol group name to match, not {@code null}
   *
   * @return  matcher instance which checks for messages that are contained in a named protocol group, never
   *          {@code null}
   *
   * @see #inGroup()
   *
   * @since 1.1.0
   */
  @Contract(pure = true)
  public static @NotNull Junction inGroup(@NotNull String groupName)
  {
    if (requireNonNull(groupName, "groupName must not be null").isEmpty())
      return IN_GROUP_MATCHER;

    return new InGroupMatcher(groupName);
  }


  /**
   * Create a matcher which checks for messages that are contained in a protocol group with a name that matches
   * {@code groupNameRegex}.
   *
   * @param groupNameRegex  regular expression for protocol group name to match, not {@code null}
   *
   * @return  matcher instance which checks for messages that are contained in a named protocol group, never
   *          {@code null}
   *
   * @throws PatternSyntaxException  if {@code groupNameRegex} is not a valid regular expression
   *
   * @since 1.1.0
   */
  @Contract(pure = true)
  public static @NotNull Junction inGroupRegex(@NotNull String groupNameRegex)
  {
    return new InGroupRegexMatcher(
        Pattern.compile(requireNonNull(groupNameRegex, "groupNameRegex must not be null")));
  }


  static final Junction IN_ROOT_MATCHER = new Junction() {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getProtocol().getParent() == null;
    }


    @Override
    public String toString() {
      return "in-root";
    }
  };


  /**
   * Create a matcher which checks for messages that are in the root protocol.
   *
   * @return  matcher instance which checks for messages that are in the root protocol, never {@code null}
   *
   * @since 1.1.0
   */
  @Contract(pure = true)
  public static @NotNull Junction inRoot() {
    return IN_ROOT_MATCHER;
  }


  /**
   * Create a matcher which checks for messages which are contained in a specific protocol instance.
   *
   * @param protocol  protocol instance to match, not {@code null}
   *
   * @return  matcher instance which checks for messages that are contained in a specific protocol instance, never
   *          {@code null}
   *
   * @since 1.1.0
   */
  @Contract(value = "_ -> new", pure = true)
  public static @NotNull Junction inProtocol(@NotNull Protocol<?> protocol)
  {
    return new InProtocolMatcher(
        requireNonNull(protocol, "protocol must not be null").getFactory(),
        protocol.getId());
  }


  @Contract("_ -> param1")
  private static @NotNull Collection<String> requireTagNames(Collection<String> tagNames)
  {
    for(var tagName: requireNonNull(tagNames, "tagNames must not be null"))
      requireNonNull(tagName, "tagNames must not contain null");

    return tagNames;
  }




  private record ThrowableTypeMatcher(@NotNull Class<? extends Throwable> type) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return type.isInstance(message.getThrowable());
    }


    @Override
    public @NotNull String toString() {
      return "throwable(" + type.getName() + ')';
    }
  }




  private record TagMatcher(@NotNull String tagName) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.hasTag(tagName);
    }


    @Override
    public boolean isTagSelector() {
      return true;
    }


    @Override
    public @NotNull String toString() {
      return "tag(" + tagName + ')';
    }
  }




  private record ParamMatcher(@NotNull String parameterName) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getParameterValues().containsKey(parameterName);
    }


    @Override
    public @NotNull String toString() {
      return "has-param(" + parameterName + ')';
    }
  }




  private record ParamValueMatcher(@NotNull String parameterName) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getParameterValues().get(parameterName) != null;
    }


    @Override
    public @NotNull String toString() {
      return "has-param-value(" + parameterName + ')';
    }
  }




  private record ParamValueEqualsMatcher(@NotNull String parameterName, Object value) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      final var parameterValues = message.getParameterValues();

      return value == null
          ? parameterValues.containsKey(parameterName) && parameterValues.get(parameterName) == null
          : Objects.equals(parameterValues.get(parameterName), value);
    }


    @Override
    public @NotNull String toString() {
      return "has-param-value(" + parameterName + ',' + value + ')';
    }
  }




  private record BetweenMatcher(@NotNull Level levelLow, @NotNull Level levelHigh) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      final var messageLevel = min(message.getLevel(), levelLimit);

      return
          compare(messageLevel, levelLow) >= 0 &&
          compare(messageLevel, levelHigh) <= 0;
    }


    /** Levels are compared by severity, as defined by {@link Level#equals(Level, Level)}. */
    @Override
    public boolean equals(Object o)
    {
      return this == o ||
             o instanceof BetweenMatcher(Level low, Level high) &&
             Level.equals(levelLow, low) &&
             Level.equals(levelHigh, high);
    }


    @Override
    public int hashCode() {
      return 31 * Integer.hashCode(levelLow.severity()) + Integer.hashCode(levelHigh.severity());
    }


    @Override
    public @NotNull String toString() {
      return "between(" + levelLow + "," + levelHigh + ')';
    }
  }




  private record MessageIdMatcher(@NotNull String messageId) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message) {
      return message.getMessageId().equals(messageId);
    }


    @Override
    public @NotNull String toString() {
      return "message(" + messageId + ')';
    }
  }




  private record InGroupMatcher(@NotNull String groupName) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      final var protocol = message.getProtocol();
      return protocol.isProtocolGroup() && groupName.equals(((ProtocolGroup<M>)protocol).getName());
    }


    @Override
    public @NotNull String toString() {
      return "in-group('" + groupName + "')";
    }
  }




  private record InGroupRegexMatcher(@NotNull Pattern pattern) implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      if (message.getProtocol() instanceof ProtocolGroup<M> protocolGroup)
      {
        final var groupName = protocolGroup.getName();
        return groupName != null && pattern.matcher(groupName).matches();
      }

      return false;
    }


    /**
     * {@link Pattern} has no value equality, so patterns are compared by their regular expression.
     */
    @Override
    public boolean equals(Object o)
    {
      return this == o ||
             o instanceof InGroupRegexMatcher(Pattern oPattern) && pattern.pattern().equals(oPattern.pattern());
    }


    @Override
    public int hashCode() {
      return pattern.pattern().hashCode();
    }


    @Override
    public @NotNull String toString() {
      return "in-group-regex('" + pattern.pattern() + "')";
    }
  }




  private record InProtocolMatcher(@NotNull ProtocolFactory<?> protocolFactory, long protocolId)
      implements Junction
  {
    @Override
    public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> message)
    {
      final var protocol = message.getProtocol();
      return protocol.getFactory() == protocolFactory && protocol.getId() == protocolId;
    }


    @Override
    public @NotNull String toString() {
      return "in-protocol(" + protocolId + ')';
    }
  }
}
