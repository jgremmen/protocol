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
package de.sayayi.lib.protocol.support;

import de.sayayi.lib.protocol.Protocol;
import de.sayayi.lib.protocol.factory.StringProtocolFactory;
import de.sayayi.lib.protocol.formatter.JsonProtocolFormatter;
import de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter.WithFontAwesome;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.FLATTEN_ON_SINGLE_ENTRY;
import static de.sayayi.lib.protocol.ProtocolGroup.Visibility.SHOW_HEADER_ONLY;
import static de.sayayi.lib.protocol.formatter.html.HtmlProtocolFormatter.WithFontAwesome.FA4_LEVEL_ICON_CLASSES;
import static de.sayayi.lib.protocol.matcher.MessageMatchers.any;


/**
 * Generates the example protocols in {@code support/examples}: each example is formatted by
 * {@link WithFontAwesome HtmlProtocolFormatter.WithFontAwesome} with Font Awesome 4 icons ({@code .html}) and by
 * {@link JsonProtocolFormatter} ({@code .json}).
 * <p>
 * Usage: {@code ./gradlew :support:generateExamples}
 */
public final class GenerateExamples
{
  private static final StringProtocolFactory FACTORY = StringProtocolFactory.createPlainTextFactory();

  private GenerateExamples() {
  }


  /**
   * Writes the example files.
   *
   * @param args  output directory
   *
   * @throws IOException  if a file cannot be written
   */
  public static void main(String[] args) throws IOException
  {
    final Map<String,Supplier<Protocol<String>>> examples = new LinkedHashMap<>();
    examples.put("01-single-message", GenerateExamples::singleMessage);
    examples.put("02-messages", GenerateExamples::messages);
    examples.put("03-group", GenerateExamples::group);
    examples.put("04-groups-with-and-without-header", GenerateExamples::groupsWithAndWithoutHeader);
    examples.put("05-nested-groups", GenerateExamples::nestedGroups);

    final var outDir = Path.of(args[0]);
    Files.createDirectories(outDir);

    for(var example: examples.entrySet())
    {
      final var protocol = example.getValue().get();

      // the html formatter output ends with a line break already
      Files.writeString(outDir.resolve(example.getKey() + ".html"),
          protocol.format(new WithFontAwesome<>(FA4_LEVEL_ICON_CLASSES), any()));
      Files.writeString(outDir.resolve(example.getKey() + ".json"),
          protocol.format(new JsonProtocolFormatter<>(), any()) + "\n");
    }
  }


  private static Protocol<String> singleMessage()
  {
    final var protocol = FACTORY.createProtocol();
    protocol.info().message("All 42 orders have been imported successfully.");
    return protocol;
  }


  private static Protocol<String> messages()
  {
    final var protocol = FACTORY.createProtocol();
    protocol.debug().message("Reading import file orders-2026-11.csv");
    protocol.info().message("42 orders found in import file");
    protocol.warn().message("Order 4712 has no delivery date, the default of 5 working days is used");
    protocol.error().message("Order 4715 references the unknown customer K-0815");
    protocol.info().message("41 of 42 orders have been imported");
    return protocol;
  }


  private static Protocol<String> group()
  {
    final var protocol = FACTORY.createProtocol();
    protocol.info().message("Import of orders-2026-11.csv started");

    final var order = protocol.createGroup("order-4712");
    order.setGroupMessage("Order 4712");
    order.info().message("3 positions checked");
    order.warn().message("No delivery date given, the default of 5 working days is used");
    order.warn().message("Shipping address differs from billing address");

    protocol.info().message("Import finished");
    return protocol;
  }


  private static Protocol<String> groupsWithAndWithoutHeader()
  {
    final var protocol = FACTORY.createProtocol();
    protocol.info().message("Validation of 4 orders started");

    final var order4711 = protocol.createGroup("order-4711");
    order4711.setGroupMessage("Order 4711");
    order4711.info().message("Customer K-1001 verified");
    order4711.info().message("2 positions checked");

    // group without header: its messages are merged into the protocol
    final var masterData = protocol.createGroup("master-data");
    masterData.debug().message("Price list 2026-Q4 loaded from cache");
    masterData.debug().message("Tax rates loaded for 3 countries");

    // header-only group
    final var order4712 = protocol.createGroup("order-4712");
    order4712.setGroupMessage("Order 4712: 12 positions, all valid");
    order4712.setVisibility(SHOW_HEADER_ONLY);
    order4712.info().message("12 positions checked");

    final var order4713 = protocol.createGroup("order-4713");
    order4713.setGroupMessage("Order 4713");
    order4713.setVisibility(FLATTEN_ON_SINGLE_ENTRY);
    order4713.error().message("Order 4713 has no positions");

    final var order4714 = protocol.createGroup("order-4714");
    order4714.setGroupMessage("Order 4714");
    order4714.setVisibility(FLATTEN_ON_SINGLE_ENTRY);
    order4714.warn().message("Discount of 25% exceeds the customer limit of 20%");
    order4714.error().message("Payment method 'invoice' is blocked for customer K-1004");

    protocol.info().message("Validation finished: 2 orders with errors");
    return protocol;
  }


  private static Protocol<String> nestedGroups()
  {
    final var protocol = FACTORY.createProtocol();
    protocol.info().message("Import of orders-2026-11.csv started");

    final var customer1 = protocol.createGroup("customer-K-1001");
    customer1.setGroupMessage("Customer K-1001 (Miller Ltd.)");
    customer1.info().message("Customer data verified");

    final var order4711 = customer1.createGroup("order-4711");
    order4711.setGroupMessage("Order 4711");
    order4711.info().message("Order header verified");

    final var position1 = order4711.createGroup();
    position1.setGroupMessage("Position 1: article A-100, 5 pieces");
    position1.info().message("Article available");
    position1.warn().message("Only 3 of 5 pieces are in stock at the central warehouse in Hamburg. The remaining 2 " +
        "pieces have been ordered from the supplier with an expected delivery date of 2026-12-10. A partial delivery " +
        "of 3 pieces is planned for 2026-12-03, the remaining pieces will be shipped separately without additional " +
        "shipping costs for the customer.");

    final var position2 = order4711.createGroup();
    position2.setGroupMessage("Position 2: article A-200, 1 piece");
    position2.info().message("Article available");

    final var serialNumbers = position2.createGroup();
    serialNumbers.setGroupMessage("Serial numbers");
    serialNumbers.info().message("SN-0001 reserved");
    serialNumbers.error().message("SN-0002 is already assigned to order 4655");

    // group without header: its messages are merged into the order
    final var pricing = order4711.createGroup();
    pricing.debug().message("Price calculated with price list 2026-Q4");
    pricing.info().message("Order total 1,284.50 EUR");

    // header-only group
    final var order4712 = customer1.createGroup("order-4712");
    order4712.setGroupMessage("Order 4712: 8 positions, all valid");
    order4712.setVisibility(SHOW_HEADER_ONLY);
    order4712.info().message("8 positions checked");

    final var customer2 = protocol.createGroup("customer-K-1002");
    customer2.setGroupMessage("Customer K-1002 (Smith & Sons)");
    customer2.error().message("Order 4720 was rejected: credit limit exceeded");

    final var order4721 = customer2.createGroup("order-4721");
    order4721.setGroupMessage("Order 4721");
    order4721.info().message("Order header verified");

    final var position = order4721.createGroup();
    position.setGroupMessage("Position 1: article B-300, 2 pieces");
    position.info().message("Article available");
    position.info().message("Delivery date 2026-12-03 confirmed");

    protocol.info().message("Import finished: 2 customers, 4 orders");
    return protocol;
  }
}
