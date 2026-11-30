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
package de.sayayi.lib.protocol.message.format;

import de.sayayi.lib.protocol.Protocol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.jetbrains.annotations.NotNull;

import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Exports;
import java.lang.module.ModuleDescriptor.Requires;
import java.lang.module.ModuleFinder;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Set;

import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Verifies that the message-format integration lives in its own module, and that the protocol core module does not
 * depend on the message-format library.
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Module structure of the message format integration")
class ModuleStructureTest
{
  private static final String MODULE_NAME = "de.sayayi.lib.protocol.message.format";
  private static final String CORE_MODULE_NAME = "de.sayayi.lib.protocol";
  private static final String MESSAGE_FORMAT_MODULE_NAME = "de.sayayi.lib.message";


  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = { CORE_MODULE_NAME, MESSAGE_FORMAT_MODULE_NAME })
  @DisplayName("module-info requires the modules used in its API transitively")
  void requiresTransitively(String requiredModule) throws URISyntaxException
  {
    final var requires = moduleDescriptor(MessageFormatFormatter.class, MODULE_NAME).requires();

    assertTrue(requires.stream().anyMatch(r ->
            r.name().equals(requiredModule) && r.modifiers().contains(Requires.Modifier.TRANSITIVE)),
        "missing 'requires transitive " + requiredModule + "' in module " + MODULE_NAME + ", found " + requires);
  }


  @Test
  @DisplayName("module-info exports only the message format package")
  void exportsMessageFormatPackage() throws URISyntaxException
  {
    final var exports = moduleDescriptor(MessageFormatFormatter.class, MODULE_NAME).exports();

    assertEquals(Set.of(MessageFormatFormatter.class.getPackageName()),
        exports.stream().map(Exports::source).collect(toSet()));
  }


  @Test
  @DisplayName("The protocol core module does not depend on the message-format library")
  void coreDoesNotRequireMessageFormat() throws URISyntaxException
  {
    final var requires = moduleDescriptor(Protocol.class, CORE_MODULE_NAME).requires();

    assertTrue(requires.stream().noneMatch(r -> r.name().equals(MESSAGE_FORMAT_MODULE_NAME)),
        "module " + CORE_MODULE_NAME + " must not require " + MESSAGE_FORMAT_MODULE_NAME + ", found " + requires);
  }


  private static @NotNull ModuleDescriptor moduleDescriptor(@NotNull Class<?> moduleClass, @NotNull String moduleName)
      throws URISyntaxException
  {
    final var classes = Path.of(moduleClass.getProtectionDomain().getCodeSource().getLocation().toURI());
    final var module = ModuleFinder.of(classes).find(moduleName);

    assertTrue(module.isPresent(), "module " + moduleName + " not found in " + classes);

    return module.get().descriptor();
  }
}
