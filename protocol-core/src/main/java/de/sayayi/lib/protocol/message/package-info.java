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
 * Provides the generic message types shared by message processors and the protocol implementation.
 * <p>
 * {@link de.sayayi.lib.protocol.message.GenericMessageWithId GenericMessageWithId} pairs an internal message object
 * with its message id. Message processors return it to identify the messages they resolve.
 * <p>
 * Implementations of message processors and formatters are located in the subpackages
 * {@link de.sayayi.lib.protocol.message.processor} and {@link de.sayayi.lib.protocol.message.formatter}.
 *
 * @since 1.6.0
 */
package de.sayayi.lib.protocol.message;
