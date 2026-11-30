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

import de.sayayi.lib.protocol.Protocol.ProtocolMessageBuilder;

import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;


/**
 * Generic abstract builder class with a reference to the protocol instance that created the builder. This is the
 * common base for all internal builder types such as message builders, parameter builders, and propagation builders.
 *
 * @param <M>  internal message object type
 * @param <B>  protocol message builder type
 *
 * @author Jeroen Gremmen
 * @since 0.5.0
 */
@Internal
abstract class AbstractBuilder<M,B extends ProtocolMessageBuilder<M>>
{
  /**
   * Reference of the protocol this builder is associated with.
   */
  protected final @NotNull AbstractProtocol<M,B> protocol;


  /**
   * Creates a new builder associated with the given protocol.
   *
   * @param protocol  protocol instance this builder is associated with, not {@code null}
   */
  protected AbstractBuilder(@NotNull AbstractProtocol<M,B> protocol) {
    this.protocol = protocol;
  }
}
