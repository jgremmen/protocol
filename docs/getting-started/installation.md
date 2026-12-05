# Installation


## Java Version

The Protocol library requires Java 21 or later. All modules are compiled for Java 21 and use language features of
that release, such as sealed interfaces, records and pattern matching for `switch`. Projects that target an earlier
Java version cannot use the library.


## Modules


The library is split into four artifacts. Only `protocol-core` is required. The other three add optional
capabilities and can be added when they are needed.

`protocol-core` contains the complete protocol API. It provides the fluent message builder, protocol groups, levels,
tags, parameters, programmatic message matchers and tag selectors, the message processors and message formatters for
plain strings, and the built-in protocol formatters for text trees and JSON. Every project that uses the library needs
this artifact.

`protocol-html` adds the `HtmlProtocolFormatter`, which renders a protocol as nested HTML lists. It needs an HTML
escaping library at runtime, as described in [Transitive Dependencies](#transitive-dependencies).

`protocol-message-format` integrates the [message-format](https://github.com/jgremmen/message-format) library. Its
message processor resolves messages by code from a message-format `MessageAccessor`, and its message formatter
formats them with named parameters.

`protocol-message-matcher` contains a parser for a small expression language. It turns text such as
`"warn and tag(ui)"` into the same matchers and tag selectors that the programmatic API creates. The artifact is only
needed when matchers or tag selectors are given as text, for example when they are read from a configuration file.


## Dependencies

The following declarations add all four artifacts. Optional artifacts that are not needed can be left out.

=== "Gradle (Groovy)"

    ```groovy title="build.gradle"
    dependencies {
      // required: the protocol API
      implementation 'de.sayayi.lib:protocol-core:1.7.0'

      // optional: HTML output, message-format integration and
      // matcher expressions
      implementation 'de.sayayi.lib:protocol-html:1.7.0'
      implementation 'de.sayayi.lib:protocol-message-format:1.7.0'
      implementation 'de.sayayi.lib:protocol-message-matcher:1.7.0'
    }
    ```

=== "Gradle (Kotlin)"

    ```kotlin title="build.gradle.kts"
    dependencies {
      // required: the protocol API
      implementation("de.sayayi.lib:protocol-core:1.7.0")

      // optional: HTML output, message-format integration and
      // matcher expressions
      implementation("de.sayayi.lib:protocol-html:1.7.0")
      implementation("de.sayayi.lib:protocol-message-format:1.7.0")
      implementation("de.sayayi.lib:protocol-message-matcher:1.7.0")
    }
    ```

=== "Maven"

    ```xml title="pom.xml"
    <dependencies>
      <!-- required: the protocol API -->
      <dependency>
        <groupId>de.sayayi.lib</groupId>
        <artifactId>protocol-core</artifactId>
        <version>1.7.0</version>
      </dependency>

      <!-- optional: HTML output -->
      <dependency>
        <groupId>de.sayayi.lib</groupId>
        <artifactId>protocol-html</artifactId>
        <version>1.7.0</version>
      </dependency>

      <!-- optional: message-format integration -->
      <dependency>
        <groupId>de.sayayi.lib</groupId>
        <artifactId>protocol-message-format</artifactId>
        <version>1.7.0</version>
      </dependency>

      <!-- optional: matcher expressions -->
      <dependency>
        <groupId>de.sayayi.lib</groupId>
        <artifactId>protocol-message-matcher</artifactId>
        <version>1.7.0</version>
      </dependency>
    </dependencies>
    ```

The optional artifacts depend on `protocol-core`, so declaring one of them also brings in the core. Declaring
`protocol-core` explicitly is still recommended when application code uses the core API directly.


## Transitive Dependencies

`protocol-core` has no runtime dependencies.

`protocol-message-format` depends on `de.sayayi.lib:message-format`, and `protocol-message-matcher` depends on the
ANTLR 4 runtime (`org.antlr:antlr4-runtime`) and on `de.sayayi.lib:antlr4-runtime-ext`. These dependencies are
resolved transitively and require no further configuration.

`protocol-html` escapes message texts with an existing HTML escaping library instead of shipping its own. The
supported libraries are Spring Web, Google Guava, Apache Commons Text, Unbescape and the OWASP Java Encoder. All of
them are declared as optional dependencies, so build tools do not add any of them automatically. At least one must be
declared by the application. If several are present, the first one in the order of the following table is used.

| Library             | Coordinates                       | Probed class                                 |
|---------------------|-----------------------------------|----------------------------------------------|
| Spring Web          | `org.springframework:spring-web`  | `org.springframework.web.util.HtmlUtils`     |
| Google Guava        | `com.google.guava:guava`          | `com.google.common.html.HtmlEscapers`        |
| Apache Commons Text | `org.apache.commons:commons-text` | `org.apache.commons.text.StringEscapeUtils`  |
| Unbescape           | `org.unbescape:unbescape`         | `org.unbescape.html.HtmlEscape`              |
| OWASP Java Encoder  | `org.owasp.encoder:encoder`       | `org.owasp.encoder.Encode`                   |

The following declarations add `protocol-html` together with Guava as the escaping library.

=== "Gradle (Groovy)"

    ```groovy title="build.gradle"
    dependencies {
      // HTML formatter with Guava as the HTML escaping library
      implementation 'de.sayayi.lib:protocol-html:1.7.0'
      runtimeOnly 'com.google.guava:guava:33.8.0-jre'
    }
    ```

=== "Gradle (Kotlin)"

    ```kotlin title="build.gradle.kts"
    dependencies {
      // HTML formatter with Guava as the HTML escaping library
      implementation("de.sayayi.lib:protocol-html:1.7.0")
      runtimeOnly("com.google.guava:guava:33.8.0-jre")
    }
    ```

=== "Maven"

    ```xml title="pom.xml"
    <!-- HTML formatter with Guava as the HTML escaping library -->
    <dependency>
      <groupId>de.sayayi.lib</groupId>
      <artifactId>protocol-html</artifactId>
      <version>1.7.0</version>
    </dependency>
    <dependency>
      <groupId>com.google.guava</groupId>
      <artifactId>guava</artifactId>
      <version>33.8.0-jre</version>
      <scope>runtime</scope>
    </dependency>
    ```

Instead of adding a library, an application can also provide its own escaping implementation. The
[HTML Formatter](../formatting/html/encoding.md) page describes both options in detail.

/// tip | Library versions
The version of the escaping library is chosen by the application, and versions with known vulnerabilities should be
avoided. The published POM of `protocol-html` declares the versions the library is built with: Spring Web `7.0.11`,
Guava `33.8.0-jre`, Commons Text `1.15.0`, Unbescape `1.1.6.RELEASE` and OWASP Java Encoder `1.4.1`. Spring Web is
supported and tested in both 6.2 (`6.2.19`) and 7.0.
///


## JPMS Module Names

All four artifacts contain module descriptors and can be used on the module path as well as on the class path.

| Artifact                   | Module name                              |
|----------------------------|------------------------------------------|
| `protocol-core`            | `de.sayayi.lib.protocol`                 |
| `protocol-html`            | `de.sayayi.lib.protocol.html`            |
| `protocol-message-format`  | `de.sayayi.lib.protocol.message.format`  |
| `protocol-message-matcher` | `de.sayayi.lib.protocol.message.matcher` |

An application module requires the core module and the optional modules it uses directly.

```java title="module-info.java"
// module descriptor of an application that uses the core API,
// HTML output with Guava and the message-format integration
module com.example.orders
{
  requires de.sayayi.lib.protocol;

  // HTML output; the escaping library must be required as well
  requires de.sayayi.lib.protocol.html;
  requires com.google.common;

  // message-format integration
  requires de.sayayi.lib.protocol.message.format;
}
```

Two details differ from a plain class path setup.

`protocol-html` declares the escaping libraries with `requires static`. Such a dependency is not resolved at runtime
unless another module requires it. The application module must therefore require the module of the chosen library.
The module names are `spring.web`, `com.google.common`, `org.apache.commons.text`, `unbescape` and `owasp.encoder`.
Without it, the library is not found even though its JAR is on the module path. Because a `requires` clause is checked
at compile time, the library must then be a compile dependency (`implementation` in Gradle, the default scope in
Maven) instead of the runtime-only dependency shown above. Alternatively, the module can be added at runtime with the
launcher option `--add-modules com.google.common`, without a `requires` clause.

`protocol-message-matcher` provides its parser as a service of the core module. The Java launcher resolves service
providers on the module path automatically, so matcher expressions work without a `requires` clause for this module.
The clause is only needed when application code uses the parser API in package `de.sayayi.lib.protocol.matcher.parser`
directly, for example to [register a level resolver](../matcher/expression-language/level-resolver.md).
