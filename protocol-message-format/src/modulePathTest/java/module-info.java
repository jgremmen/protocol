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
 * Test module running the message format integration tests on the module path. It requires only the integration module,
 * so the protocol core and message format modules are resolved through its transitive requirements.
 *
 * @since 1.7.0
 */
module de.sayayi.lib.protocol.message.format.modulepath
{
  // the protocol core and message format modules are only required transitively by the integration module
  requires de.sayayi.lib.protocol.message.format;
  requires org.junit.jupiter.api;

  opens de.sayayi.lib.protocol.message.format.modulepath to org.junit.platform.commons;
}
