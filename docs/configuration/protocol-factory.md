# Factories

A `ProtocolFactory` creates protocols and holds the configuration they share. It combines three strategies. The
`MessageProcessor` turns the text passed to `message(...)` into the internal message representation. The
`MessageFormatter` turns that representation and its parameters into the final text. The `ProtocolMessageMatcher`
parses matcher expressions. Because all protocols of a factory share these strategies, an application usually creates
its factory once during startup and keeps it for its whole lifetime.


## The Message Type

`ProtocolFactory<M>` is generic in `M`, the internal message representation. The type flows through the whole
pipeline. The factory creates `Protocol<M>` instances, the message processor produces `M` objects, and the message
formatter formats them.

With the factories of `StringProtocolFactory`, `M` is `String`: the text passed to `message(...)` is the message. With
the message-format integration, `M` is the library's `Message` type, a parsed template looked up by its code. Code that
records messages passes strings in both cases and never handles `M` directly. Only code that implements processors or
formatters, or that adds messages with `withMessage(M)`, works with the concrete type.


## StringProtocolFactory

`StringProtocolFactory` is a `GenericProtocolFactory<String>` that uses `StringMessageProcessor`: the message text is
stored as it is and also serves as message id. Three static methods create factories with different message formatters.

`createPlainTextFactory()` uses `ToStringMessageFormatter.IDENTITY`, which returns the text unchanged.
`createJavaMessageFormatFactory()` uses `JavaMessageFormatFormatter.INSTANCE` with `java.text.MessageFormat` patterns,
and `createJavaStringFormatFactory()` uses `JavaStringFormatFormatter.INSTANCE` with `String.format` patterns. The
constructor `StringProtocolFactory(MessageFormatter<String>)` accepts any other formatter, for example one with a fixed
locale.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;

import java.util.Locale;

Protocol<String> plain = StringProtocolFactory
    .createPlainTextFactory()
    .createProtocol();
plain.info().message("Imported {0} orders").with("0", 1500);

Protocol<String> pattern = StringProtocolFactory
    .createJavaMessageFormatFactory()
    .createProtocol();
pattern.info().message("Imported {0} orders").with("0", 1500);

Protocol<String> printf = StringProtocolFactory
    .createJavaStringFormatFactory()
    .createProtocol();
printf.info().message("Imported %d orders").with("0", 1500);

Protocol<String> german = new StringProtocolFactory(
    new JavaMessageFormatFormatter(Locale.GERMANY))
    .createProtocol();
german.info().message("Imported {0} orders").with("0", 1500);

String texts = plain.toStringTree() + pattern.toStringTree()
    + printf.toStringTree() + german.toStringTree();
// with an English default locale, texts contains these four lines:
// ■──Imported {0} orders  {level=INFO,tags=[default]}
// ■──Imported 1,500 orders  {level=INFO,tags=[default]}
// ■──Imported 1500 orders  {level=INFO,tags=[default]}
// ■──Imported 1.500 orders  {level=INFO,tags=[default]}
```

The predefined `INSTANCE` formatters use the default locale of the JVM at the time their class is loaded. Applications
that format for a specific locale, or that run on servers with an unpredictable default locale, create a formatter with
an explicit locale.


## GenericProtocolFactory

`GenericProtocolFactory<M>` combines any message processor with any message formatter of the same type `M`. The
following factory looks up message texts by key in a resource bundle and formats them with `MessageFormat`. The message
id is the key, so the messages can be recognized regardless of the language.

```java title="BundleFactoryExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.ResourceBundleMessageProcessor;

import java.util.ListResourceBundle;
import java.util.Locale;
import java.util.ResourceBundle;

public class BundleFactoryExample
{
  // stands in for a messages.properties file
  public static class Messages extends ListResourceBundle
  {
    @Override
    protected Object[][] getContents()
    {
      return new Object[][] {
          { "import.started", "Import of {0} started" },
          { "order.no.address", "Order {0} has no delivery address" }
      };
    }
  }

  public static void main(String[] args)
  {
    ResourceBundle bundle = new Messages();

    ProtocolFactory<String> factory = new GenericProtocolFactory<>(
        new ResourceBundleMessageProcessor(bundle),
        new JavaMessageFormatFormatter(Locale.US));

    Protocol<String> protocol = factory.createProtocol();
    protocol.info().message("import.started").with("0", "orders.csv");
    protocol.warn().message("order.no.address").with("0", "1002");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Import of orders.csv started  {level=INFO,tags=[default]}
    // │
    // └──Order 1002 has no delivery address  {level=WARN,tags=[default]}
  }
}
```

In a real application, the bundle is loaded with `ResourceBundle.getBundle(...)` from properties files. The
[Resource Bundle](processor/resource-bundle.md) page describes the processor, and the
[Message Processor](processor/index.md) pages list the alternatives.


## The Message Matcher

A factory also parses [matcher expressions](../matcher/expression-language/index.md): it implements
`ProtocolMessageMatcher` with the methods `parseMessageMatcher(String)` and `parseTagSelector(String)`. All methods of
`Protocol` that accept expressions use the factory of the protocol.

`GenericProtocolFactory` delegates parsing to a `ProtocolMessageMatcher` service. The constructors that take no matcher
look for a service provider with `ServiceLoader`. The two-argument constructor uses the context class loader of the
calling thread, and the constructor with a `ClassLoader` argument uses that class loader. The `protocol-message-matcher`
module provides such a service. If no provider is found, the factory uses a placeholder that throws a
`MessageMatcherException` for every expression. The detected matcher is cached per class loader and shared by the
factories created for it. As long as one of these factories is in use, further factories for the same class loader reuse
the matcher without scanning again.

The constructor with a `ProtocolMessageMatcher` argument and the method `setMessageMatcher(ProtocolMessageMatcher)` set
the matcher explicitly, for example to use a parser with a
[level resolver](../matcher/expression-language/level-resolver.md).
`setMessageMatcher(...)` is not synchronized; it should be called while the factory is being configured, before other
threads use it.

```java
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.matcher.MessageMatcher;

StringProtocolFactory factory =
    StringProtocolFactory.createPlainTextFactory();

// with protocol-message-matcher on the class path
MessageMatcher matcher = factory.parseMessageMatcher("warn and ui");
// matcher.toString() == "(level(WARN) and tag(ui))"
```


## Custom Factories

`MessageProcessor` and `MessageFormatter` each have a single abstract method, so small adaptations need no classes of
their own. The following factory stores the text unchanged and appends the message parameters to the formatted text,
which is handy while developing message texts. The processor is `StringMessageProcessor.INSTANCE`, and the formatter
is a lambda.

```java
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolFactory;
import de.sayayi.lib.protocol.ProtocolFactory.MessageFormatter;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.processor.StringMessageProcessor;

// appends the parameters to the message text
MessageFormatter<String> formatter = message ->
    message.getMessage() + " " + message.getParameterValues();

ProtocolFactory<String> factory = new GenericProtocolFactory<>(
    StringMessageProcessor.INSTANCE, formatter);

Protocol<String> protocol = factory.createProtocol();
protocol
    .warn()
    .message("Order rejected")
    .with("order", "1002")
    .with("reason", "no address");

String tree = protocol.toStringTree();
// ■──Order rejected {order=1002, reason=no address}
//      {level=WARN,tags=[default]}
// (a single line; wrapped here)
```

The [Custom Message Processors](processor/custom-processor.md) and
[Custom Message Formatters](formatter/custom-formatter.md) pages show complete implementations.


## The Default Tag Name

`ProtocolFactory.DEFAULT_TAG_NAME` holds the name of the tag that every message carries, `"default"`. Code that refers
to this tag, for example in a [tag selector](../core/tags.md#the-default-tag), uses the constant instead of the literal.


## Sharing a Factory

A factory is meant to be shared. `GenericProtocolFactory` keeps no mutable state apart from the message matcher, so
it can be used by several threads once it is configured, provided that its message processor and message formatter
are thread safe. All processors and formatters of the library are. The [Thread Safety](../reference/thread-safety.md)
page covers the details.
