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
package de.sayayi.lib.protocol.matcher.internal;

import de.sayayi.lib.protocol.Level;
import de.sayayi.lib.protocol.ProtocolEntry.Message;
import de.sayayi.lib.protocol.exception.MessageMatcherException;
import de.sayayi.lib.protocol.matcher.MessageMatcher;
import de.sayayi.lib.protocol.matcher.MessageMatcher.Junction;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static de.sayayi.lib.protocol.matcher.internal.BooleanMatcher.ANY;
import static de.sayayi.lib.protocol.matcher.internal.BooleanMatcher.NONE;
import static java.util.stream.Collectors.joining;


/**
 * A {@link Junction} that matches only when <em>all</em> of its component matchers match (logical AND). Nested
 * conjunctions are automatically flattened.
 *
 * @author Jeroen Gremmen
 * @since 1.0.0  (refactored in 1.6.0)
 *
 * @see Disjunction
 */
@Internal
public final class Conjunction implements Junction
{
  /** Matchers which must all match, in their original order. */
  private final Set<MessageMatcher> matchers;


  /**
   * Creates a conjunction from the given set of matchers.
   *
   * @param matchers  component matchers, not {@code null}
   */
  private Conjunction(@NotNull Set<MessageMatcher> matchers) {
    this.matchers = matchers;
  }


  /** {@inheritDoc} */
  public <M> boolean matches(@NotNull Level levelLimit, @NotNull Message<M> target)
  {
    for(var matcher: matchers)
      if (!matcher.matches(levelLimit, target))
        return false;

    return true;
  }


  /** {@inheritDoc} */
  @Override
  public boolean isTagSelector() {
    return matchers.stream().allMatch(MessageMatcher::isTagSelector);
  }


  /** {@inheritDoc} */
  @Override
  public boolean equals(Object o) {
    return this == o || o instanceof Conjunction conjunction && matchers.equals(conjunction.matchers);
  }


  /** {@inheritDoc} */
  @Override
  public int hashCode() {
    return matchers.hashCode();
  }


  /** {@inheritDoc} */
  @Override
  public String toString()
  {
    return matchers
        .stream()
        .map(MessageMatcher::toString)
        .collect(joining(" and ", "(", ")"));
  }


  /**
   * Creates a conjunction of the given matchers, simplifying it where possible. Duplicate matchers are removed and
   * nested conjunctions are flattened. If any matcher is {@code NONE}, {@code NONE} is returned; {@code ANY} is
   * removed unless it is the only matcher. If a single matcher remains, it is returned as a junction instead of a
   * conjunction.
   *
   * @param matcher  matchers to combine with {@code and}, not {@code null} and not containing {@code null}
   *
   * @return  conjunction or simplified matcher, never {@code null}
   *
   * @throws MessageMatcherException  if no matcher is given
   */
  @Contract(pure = true)
  public static @NotNull Junction of(@NotNull MessageMatcher... matcher)
  {
    if (matcher.length == 0)
      throw new MessageMatcherException("matcher must not be empty");

    var matchers = new LinkedHashSet<>(List.of(matcher));
    if (matchers.contains(NONE))
      return NONE;

    boolean matchersChanged;
    do {
      matchersChanged = false;

      for(var matcherIterator = matchers.iterator(); matcherIterator.hasNext();)
      {
        var m = matcherIterator.next();
        if (m instanceof Conjunction conjunction)
        {
          matcherIterator.remove();
          matchers.addAll(conjunction.matchers);
          matchersChanged = true;
          break;
        }
      }
    } while(matchersChanged);

    if (matchers.size() > 1)
      matchers.remove(ANY);

    return matchers.size() == 1 ? matchers.getFirst().asJunction() : new Conjunction(matchers);
  }
}
