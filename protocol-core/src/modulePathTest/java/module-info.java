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
 * Test module running the protocol core tests on the module path. They verify that the core is loaded as named module
 * and that protocols can be created and queried, while matcher expressions are not supported without a message matcher
 * service provider.
 *
 * @since 1.7.0
 */
module de.sayayi.lib.protocol.modulepath
{
  requires de.sayayi.lib.protocol;
  requires org.junit.jupiter.api;

  opens de.sayayi.lib.protocol.modulepath to org.junit.platform.commons;
}
