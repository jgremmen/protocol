# Thread Safety

Protocols are designed for a single operation running on a single thread, while the configuration around them is
shared by the whole application. This page states which objects may be shared between threads and how several threads
can contribute to one protocol.


## Shared Objects

The following objects are thread safe and are meant to be created once and shared.

Factories, such as `StringProtocolFactory` and `GenericProtocolFactory`, are thread safe after they have been
configured, provided that their message processor and message formatter are thread safe. Their only mutable setting is
the message matcher, set with `setMessageMatcher(...)`. This method is not synchronized, so it must be called before the
factory is passed to other threads, for example during application startup. A message matcher found as a service
provider is shared by the factories created for the same class loader, so a custom `ProtocolMessageMatcher` provider
must be thread safe as well.

All message processors and message formatters of the library are thread safe. The cache of
`JavaMessageFormatFormatter` can be used by many threads at the same time without blocking. The message-format
integration is thread safe if the `MessageSupport` and `MessageAccessor` it uses are.

Matchers and tag selectors created by `MessageMatchers` or by the parser are immutable and can be shared, as can the
parser `MessageMatcherParser` itself and the predefined levels of `Level.Shared`.

`HtmlEncoder.getInstance()` may be called from any thread, and the encoders are shared between threads. Custom
encoders must therefore be thread safe.


## Objects Bound to One Thread

The following objects are not thread safe. They must not be used by several threads at the same time, and they must
be handed from one thread to another only with a proper happens-before relationship, for example through
`ExecutorService.submit(...)` and `Future.get()`.

Protocols and groups are not thread safe. Adding messages, setting parameters, defining propagation rules, creating
groups, querying, iterating and formatting all read or change the state of a protocol. Formatting the same protocol
from several threads at the same time is not supported either.

The builders returned by `info()`, `message(...)` and the other builder methods belong to the protocol they were
obtained from and share its restrictions.

Protocol formatters collect their output in fields. A formatter instance must not be used by several threads at the
same time. Creating a formatter is cheap, so the simplest approach is a new instance for each formatting run.
`Protocol.toStringTree()` creates its formatter itself and needs no precautions beyond those for the protocol.


## One Group per Thread

A single protocol can still collect the results of parallel work, under these conditions:

1. One thread creates the protocol and a separate group for each worker before the workers start.
2. Each worker uses only its own group: it adds messages, sets parameters, defines propagation rules and creates
   subgroups there. It does not touch any other group, the root protocol or other ancestors of its group.
3. The thread that created the protocol does not use the protocol until all workers have finished. It waits for them
   in a way that establishes a happens-before relationship, such as `Future.get()` or `Thread.join()`.

Group names may be assigned by the workers. Names are unique across the whole protocol, and their registration is
safe when several workers name their groups at the same time. When two workers try to use the same name, exactly one
of them succeeds and the other receives a `ProtocolException`.

```java title="ParallelImport.java"
import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.ProtocolGroup;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static de.sayayi.lib.protocol.matcher.MessageMatchers.isWarn;

public class ParallelImport
{
  private static final StringProtocolFactory FACTORY =
      StringProtocolFactory.createJavaMessageFormatFactory();

  public static void main(String[] args) throws Exception
  {
    List<String> files = List.of("north.csv", "south.csv");
    Protocol<String> protocol = FACTORY.createProtocol();

    // 1. groups are created before the workers start
    List<ProtocolGroup<String>> groups = new ArrayList<>();
    for(String file: files)
      groups.add(protocol.createGroup());

    try(ExecutorService executor = Executors.newFixedThreadPool(2)) {
      List<Future<?>> results = new ArrayList<>();

      for(int n = 0; n < files.size(); n++)
      {
        String file = files.get(n);
        ProtocolGroup<String> group = groups.get(n);

        // 2. each worker uses its own group only
        results.add(executor.submit(() -> {
          group.setName(file).setGroupMessage("File {0}").with("0", file);
          group.info().message("Orders read");
          if (file.startsWith("south"))
            group.warn().message("2 orders without address");
        }));
      }

      // 3. wait for all workers before using the protocol
      for(Future<?> result: results)
        result.get();
    }

    System.out.println(protocol.matches(isWarn()));
    // prints: true

    System.out.print(protocol.toStringTree());
    // prints:
    // ■──File north.csv  {level=INFO}
    // │  │
    // │  └──Orders read  {level=INFO,tags=[default]}
    // │
    // └──File south.csv  {level=WARN}
    //    │
    //    ├──Orders read  {level=INFO,tags=[default]}
    //    │
    //    └──2 orders without address  {level=WARN,tags=[default]}
  }
}
```

The groups appear in the order in which they were created, not in the order in which the workers finished, so the
output is deterministic.

/// warning | Shared ancestors
Changing the root protocol or an enclosing group while workers are running is a data race, even if the change seems
unrelated to the workers. The propagation rules of all ancestors are read whenever a worker adds a message, and their
parameters whenever a worker reads a parameter with `get(...)`. Such changes must wait until all workers have
finished.
///

