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

/**
 * This module integrates the <a href="https://github.com/jgremmen/message-format">message-format</a> library with the
 * Protocol library.
 * <p>
 * {@link de.sayayi.lib.protocol.message.format.MessageAccessorMessageProcessor MessageAccessorMessageProcessor}
 * resolves protocol messages by code through a message-format {@code MessageAccessor}, and
 * {@link de.sayayi.lib.protocol.message.format.MessageFormatFormatter MessageFormatFormatter} formats them with their
 * named parameters. Both are typically used together in a
 * {@link de.sayayi.lib.protocol.factory.GenericProtocolFactory GenericProtocolFactory}.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
module de.sayayi.lib.protocol.message.format
{
  requires transitive de.sayayi.lib.message;
  requires transitive de.sayayi.lib.protocol;

  requires static org.jetbrains.annotations;

  exports de.sayayi.lib.protocol.message.format;
}
