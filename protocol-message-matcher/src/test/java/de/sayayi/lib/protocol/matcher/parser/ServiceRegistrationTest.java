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
package de.sayayi.lib.protocol.matcher.parser;

import de.sayayi.lib.protocol.ProtocolMessageMatcher;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.jetbrains.annotations.NotNull;

import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Verifies that the message matcher parser is registered as {@link ProtocolMessageMatcher} service, both for class path
 * usage ({@code META-INF/services}) and for module path usage ({@code provides} in {@code module-info}).
 *
 * @author Jeroen Gremmen
 * @since 1.7.0
 */
@DisplayName("Message matcher service registration")
class ServiceRegistrationTest
{
  private static final String MODULE_NAME = "de.sayayi.lib.protocol.message.matcher";


  @Test
  @DisplayName("module-info provides MessageMatcherParser.Service as ProtocolMessageMatcher")
  void moduleDescriptorProvidesService() throws URISyntaxException
  {
    final var provides = moduleDescriptor().provides();

    assertTrue(provides.stream().anyMatch(p ->
            p.service().equals(ProtocolMessageMatcher.class.getName()) &&
            p.providers().contains(MessageMatcherParser.Service.class.getName())),
        "missing 'provides " + ProtocolMessageMatcher.class.getName() + " with " +
        MessageMatcherParser.Service.class.getName() + "' in module " + MODULE_NAME + ", found " + provides);
  }


  @Test
  @DisplayName("ServiceLoader finds MessageMatcherParser.Service on the class path")
  void serviceLoaderFindsServiceOnClassPath()
  {
    final var service = ServiceLoader.load(ProtocolMessageMatcher.class).findFirst();

    assertTrue(service.isPresent(), "no ProtocolMessageMatcher service found");
    assertInstanceOf(MessageMatcherParser.Service.class, service.get());
  }


  @Test
  @DisplayName("A protocol factory detects the parser and parses expressions")
  void protocolFactoryParsesExpressions()
  {
    final var protocol = StringProtocolFactory.createPlainTextFactory().createProtocol();

    assertDoesNotThrow(() -> protocol.matches("info and tag(ui)"));
  }


  /**
   * Reads the module descriptor from the compiled main classes of this module (an exploded module directory).
   */
  private static @NotNull ModuleDescriptor moduleDescriptor() throws URISyntaxException
  {
    final var mainClasses = Path.of(MessageMatcherParser.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    final var module = ModuleFinder.of(mainClasses).find(MODULE_NAME);

    assertTrue(module.isPresent(), "module " + MODULE_NAME + " not found in " + mainClasses);

    return module.get().descriptor();
  }
}
