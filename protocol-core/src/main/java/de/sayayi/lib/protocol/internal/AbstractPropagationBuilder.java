/*
 * Copyright 2020 Jeroen Gremmen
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

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.Protocol.ProtocolMessageBuilder;
import de.sayayi.lib.protocol.Protocol.TargetTagBuilder;
import de.sayayi.lib.protocol.TagSelector;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.TreeSet;

import static java.util.Objects.requireNonNull;


/**
 * Base implementation of {@link TargetTagBuilder} that registers tag propagation rules on a protocol. When
 * {@link #to(String)} or {@link #to(String...)} is called, the target tags are associated with the given
 * {@link TagSelector} in the protocol's tag propagation map.
 *
 * @param <M>  internal message object type
 * @param <B>  protocol message builder type
 *
 * @author Jeroen Gremmen
 * @since 0.5.0
 */
@Internal
abstract class AbstractPropagationBuilder<M,B extends ProtocolMessageBuilder<M>>
    extends AbstractBuilder<M,B>
    implements TargetTagBuilder<M>
{
  /** Tag selector identifying the messages the target tags are propagated to. */
  private final @NotNull TagSelector tagSelector;


  /**
   * Creates a new propagation builder for the given protocol and tag selector.
   *
   * @param protocol     protocol to register the propagation rule on, not {@code null}
   * @param tagSelector  source tag selector for the propagation rule, not {@code null}
   */
  protected AbstractPropagationBuilder(@NotNull AbstractProtocol<M,B> protocol, @NotNull TagSelector tagSelector)
  {
    super(protocol);

    this.tagSelector = requireNonNull(tagSelector, "tagSelector must not be null");
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Protocol<M> to(@NotNull String targetTagName)
  {
    validateTargetTagName(targetTagName);

    protocol
        .tagPropagationMap
        .computeIfAbsent(tagSelector, k -> new TreeSet<>())
        .add(targetTagName);

    return protocol;
  }


  /** {@inheritDoc} */
  @Override
  public @NotNull Protocol<M> to(@NotNull String... targetTagNames)
  {
    if (requireNonNull(targetTagNames, "targetTagNames must not be null").length == 0)
      throw new IllegalArgumentException("targetTagNames must not be empty");

    // validate all tag names first, so an invalid tag name does not leave a partially registered rule
    for(var targetTagName: targetTagNames)
      validateTargetTagName(targetTagName);

    protocol
        .tagPropagationMap
        .computeIfAbsent(tagSelector, k -> new TreeSet<>())
        .addAll(Arrays.asList(targetTagNames));

    return protocol;
  }


  /**
   * Validates a target tag name.
   *
   * @param targetTagName  target tag name to validate
   *
   * @throws NullPointerException      if {@code targetTagName} is {@code null}
   * @throws IllegalArgumentException  if {@code targetTagName} is empty
   */
  private static void validateTargetTagName(String targetTagName)
  {
    if (requireNonNull(targetTagName, "targetTagName must not be null").isEmpty())
      throw new IllegalArgumentException("targetTagName must not be empty");
  }
}
