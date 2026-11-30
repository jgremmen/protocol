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
package de.sayayi.lib.protocol.formatter.html;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.jetbrains.annotations.NotNull;

import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Requires;
import java.lang.module.ModuleFinder;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static java.lang.reflect.Modifier.isProtected;
import static java.lang.reflect.Modifier.isPublic;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Verifies that the public API of the HTML module only exposes JDK and protocol core types (none of the optional HTML
 * encoding libraries), and that the protocol core module is passed on to consumers.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Public API of the HTML module")
class PublicApiTest
{
  private static final String MODULE_NAME = "de.sayayi.lib.protocol.html";
  private static final String CORE_MODULE_NAME = "de.sayayi.lib.protocol";


  @Test
  @DisplayName("module-info requires the protocol core module transitively")
  void requiresCoreTransitively() throws URISyntaxException
  {
    final var requires = moduleDescriptor().requires();

    assertTrue(requires.stream().anyMatch(r ->
            r.name().equals(CORE_MODULE_NAME) && r.modifiers().contains(Requires.Modifier.TRANSITIVE)),
        "missing 'requires transitive " + CORE_MODULE_NAME + "' in module " + MODULE_NAME + ", found " + requires);
  }


  static Stream<Class<?>> exportedClasses()
  {
    return Stream.of(
        HtmlEncoder.class,
        CommonsTextHtmlEncoder.class,
        GuavaHtmlEncoder.class,
        OwaspHtmlEncoder.class,
        SpringWebHtmlEncoder.class,
        UnbescapeHtmlEncoder.class,
        HtmlProtocolFormatter.class,
        HtmlProtocolFormatter.WithFontAwesome.class);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("exportedClasses")
  @DisplayName("Public and protected signatures only use JDK and protocol core types")
  void signaturesOnlyUseJdkAndCoreTypes(Class<?> exportedClass)
  {
    final var foreignTypes = foreignApiTypes(exportedClass);

    assertTrue(foreignTypes.isEmpty(), "foreign types in the API of " + exportedClass.getName() + ": " + foreignTypes);
  }


  private static @NotNull ModuleDescriptor moduleDescriptor() throws URISyntaxException
  {
    final var mainClasses =
        Path.of(HtmlEncoder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    final var module = ModuleFinder.of(mainClasses).find(MODULE_NAME);

    assertTrue(module.isPresent(), "module " + MODULE_NAME + " not found in " + mainClasses);

    return module.get().descriptor();
  }


  /**
   * Collects all types used by the supertypes and by public or protected constructors, methods and fields of
   * {@code type} which are neither JDK types nor types of the protocol library.
   */
  private static @NotNull Set<String> foreignApiTypes(@NotNull Class<?> type)
  {
    final var foreignTypes = new TreeSet<String>();

    collectForeign(type.getGenericSuperclass(), foreignTypes);
    for(var genericInterface: type.getGenericInterfaces())
      collectForeign(genericInterface, foreignTypes);

    for(var constructor: type.getDeclaredConstructors())
      if (isApi(constructor.getModifiers()))
        for(var parameterType: constructor.getGenericParameterTypes())
          collectForeign(parameterType, foreignTypes);

    for(var method: type.getMethods())
    {
      collectForeign(method.getGenericReturnType(), foreignTypes);
      for(var parameterType: method.getGenericParameterTypes())
        collectForeign(parameterType, foreignTypes);
    }

    for(var method: type.getDeclaredMethods())
      if (isProtected(method.getModifiers()))
      {
        collectForeign(method.getGenericReturnType(), foreignTypes);
        for(var parameterType: method.getGenericParameterTypes())
          collectForeign(parameterType, foreignTypes);
      }

    for(var field: type.getDeclaredFields())
      if (isApi(field.getModifiers()))
        collectForeign(field.getGenericType(), foreignTypes);

    return foreignTypes;
  }


  private static boolean isApi(int modifiers) {
    return isPublic(modifiers) || isProtected(modifiers);
  }


  private static void collectForeign(Type type, @NotNull Set<String> foreignTypes) {
    collectForeign(type, foreignTypes, new HashSet<>());
  }


  private static void collectForeign(Type type, @NotNull Set<String> foreignTypes,
                                     @NotNull Set<TypeVariable<?>> visitedTypeVariables)
  {
    switch(type)
    {
      case null -> {}

      case Class<?> clazz -> {
        if (clazz.isArray())
          collectForeign(clazz.getComponentType(), foreignTypes, visitedTypeVariables);
        else if (!clazz.isPrimitive() && !isAllowed(clazz.getName()))
          foreignTypes.add(clazz.getName());
      }

      case ParameterizedType parameterizedType -> {
        collectForeign(parameterizedType.getRawType(), foreignTypes, visitedTypeVariables);
        for(var typeArgument: parameterizedType.getActualTypeArguments())
          collectForeign(typeArgument, foreignTypes, visitedTypeVariables);
      }

      case WildcardType wildcardType -> {
        for(var bound: wildcardType.getUpperBounds())
          collectForeign(bound, foreignTypes, visitedTypeVariables);
        for(var bound: wildcardType.getLowerBounds())
          collectForeign(bound, foreignTypes, visitedTypeVariables);
      }

      case GenericArrayType arrayType ->
          collectForeign(arrayType.getGenericComponentType(), foreignTypes, visitedTypeVariables);

      case TypeVariable<?> typeVariable -> {
        // guard against recursive bounds like E extends Enum<E>
        if (visitedTypeVariables.add(typeVariable))
          for(var bound: typeVariable.getBounds())
            collectForeign(bound, foreignTypes, visitedTypeVariables);
      }

      default -> foreignTypes.add(type.getTypeName());
    }
  }


  private static boolean isAllowed(@NotNull String className) {
    return className.startsWith("java.") || className.startsWith("de.sayayi.lib.protocol.");
  }
}
