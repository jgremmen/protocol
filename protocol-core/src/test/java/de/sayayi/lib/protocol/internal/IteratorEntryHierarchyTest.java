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
package de.sayayi.lib.protocol.internal;

import de.sayayi.lib.protocol.ProtocolIterator.DepthEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;

import static java.lang.reflect.Modifier.isFinal;
import static java.lang.reflect.Modifier.isPrivate;
import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Verifies that the implementations of the sealed {@link de.sayayi.lib.protocol.ProtocolIterator} entry types and the
 * protocol iterator itself cannot be extended or instantiated outside the internal package.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Protocol iterator entry hierarchy")
class IteratorEntryHierarchyTest
{
  static Stream<Class<?>> entryImplementations()
  {
    final var classes = new LinkedHashSet<Class<?>>();
    collectPermittedClasses(DepthEntry.class, classes);

    return classes.stream();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("entryImplementations")
  @DisplayName("Every entry implementation is final or sealed and has private constructors only")
  void entryImplementationIsClosed(Class<?> implementation) {
    assertClosed(implementation);
  }


  @Test
  @DisplayName("The entry hierarchy contains all 8 entry implementations")
  void allEntryImplementationsFound()
  {
    assertEquals(
        Set.of("DepthEntryImpl", "BoundedDepthEntryImpl", "MessageEntryImpl", "GroupMessageEntryImpl",
            "GroupStartEntryImpl", "GroupEndEntryImpl", "ProtocolStartImpl", "ProtocolEndImpl"),
        entryImplementations().map(Class::getSimpleName).collect(toSet()));
  }


  @Test
  @DisplayName("The protocol structure iterator is sealed and has private constructors only")
  void protocolStructureIteratorIsClosed()
  {
    assertClosed(ProtocolStructureIterator.class);

    for(var subclass: ProtocolStructureIterator.class.getPermittedSubclasses())
      assertTrue(isFinal(subclass.getModifiers()), subclass + " is final");
  }


  /** Collects all classes (not interfaces) of the sealed hierarchy starting at {@code type}. */
  private static void collectPermittedClasses(@NotNull Class<?> type, @NotNull Set<Class<?>> classes)
  {
    if (!type.isInterface())
      classes.add(type);

    if (type.isSealed())
      for(var permitted: type.getPermittedSubclasses())
        collectPermittedClasses(permitted, classes);
  }


  private static void assertClosed(@NotNull Class<?> type)
  {
    assertTrue(isFinal(type.getModifiers()) || type.isSealed(), type + " is final or sealed");

    for(var constructor: type.getDeclaredConstructors())
      assertTrue(isPrivate(constructor.getModifiers()), constructor + " is private");
  }
}
