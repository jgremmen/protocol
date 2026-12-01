# Resource Bundle Message Processor

`ResourceBundleMessageProcessor` looks up messages in a `java.util.ResourceBundle`, the standard Java mechanism for
translated texts. The string passed to `message(...)` is the bundle key, the value is the message, and the key becomes
the message id. Messages in different languages therefore share their id.

The processor uses `ResourceBundle.getString(...)`. A key that is missing, or whose value is not a string, causes a
`ProtocolException` whose cause is the original `MissingResourceException` or `ClassCastException`.

```java title="ResourceBundleExample.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.GenericProtocolFactory;
import de.sayayi.lib.protocol.message.formatter.JavaMessageFormatFormatter;
import de.sayayi.lib.protocol.message.processor.ResourceBundleMessageProcessor;

import java.util.ListResourceBundle;
import java.util.Locale;
import java.util.ResourceBundle;

public class ResourceBundleExample
{
  // stands in for messages_de.properties
  public static class GermanMessages extends ListResourceBundle
  {
    @Override
    protected Object[][] getContents()
    {
      return new Object[][] {
          { "order.no.address", "Auftrag {0} hat keine Lieferadresse" }
      };
    }
  }

  public static void main(String[] args)
  {
    ResourceBundle bundle = new GermanMessages();

    Protocol<String> protocol = new GenericProtocolFactory<>(
        new ResourceBundleMessageProcessor(bundle),
        new JavaMessageFormatFormatter(Locale.GERMANY))
        .createProtocol();

    protocol.warn().message("order.no.address").with("0", "1002");

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──Auftrag 1002 hat keine Lieferadresse  {level=WARN,tags=[default]}
  }
}
```

In an application, the bundle comes from `ResourceBundle.getBundle("messages", locale)`, which loads
`messages_de.properties` or another file for the locale.

The bundle is fixed when the processor is created, and the processor resolves the text when the message is added. A
protocol therefore contains texts of a single language. An application that serves users in several languages creates
one factory per locale and selects the factory for the user when it creates a protocol.
