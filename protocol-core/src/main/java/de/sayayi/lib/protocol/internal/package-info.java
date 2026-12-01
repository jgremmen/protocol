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

/**
 * Internal implementation classes for the protocol API. Classes in this package are not part of the public API and may
 * change without notice between releases. The package is not exported by the module.
 * <p>
 * The main classes are:
 * <ul>
 *   <li>{@code ProtocolImpl} and {@code ProtocolGroupImpl}: root protocol and protocol group, sharing their common
 *       implementation in {@code AbstractProtocol}</li>
 *   <li>{@code ProtocolMessageEntry}: a message added to a protocol, based on {@code AbstractGenericMessage}</li>
 *   <li>{@code AbstractBuilder}, {@code AbstractMessageBuilder}, {@code AbstractParameterBuilder} and
 *       {@code AbstractPropagationBuilder}: base classes of the fluent builders for messages, parameters and tag
 *       propagation</li>
 *   <li>{@code InternalProtocolEntry} and {@code InternalProtocolQueryable}: internal entry and query contracts with
 *       an explicit level limit</li>
 *   <li>{@code ProtocolGroupEntryAdapter} and {@code ProtocolMessageEntryAdapter}: entry views that apply the level
 *       limit of an enclosing group</li>
 *   <li>{@code ProtocolStructureIterator} and {@code ProtocolSpliterator}: iteration over the visible protocol
 *       structure</li>
 *   <li>{@code RandomMessageId}: generation of random message identifiers</li>
 * </ul>
 * <p>
 * The entry types of {@link de.sayayi.lib.protocol.ProtocolIterator} are sealed interfaces whose permitted
 * implementations are the nested classes of
 * {@link de.sayayi.lib.protocol.internal.ProtocolStructureIterator ProtocolStructureIterator}. As a {@code permits}
 * clause can only name accessible classes, these implementations are {@code public}, which makes the public API depend
 * on this package. They are {@code final} or {@code sealed} and have private constructors, so they can neither be
 * extended nor instantiated outside this package.
 *
 * @since 0.1.0
 */
package de.sayayi.lib.protocol.internal;
