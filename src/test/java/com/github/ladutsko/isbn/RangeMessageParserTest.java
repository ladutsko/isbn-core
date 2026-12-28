/*
 * The MIT License (MIT)
 *
 * Copyright (c) 2013-2025 George Ladutsko
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
 * the Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
 * IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
 * CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.github.ladutsko.isbn;

import static org.hamcrest.CoreMatchers.*;
import static org.hamcrest.MatcherAssert.assertThat;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import javax.xml.stream.XMLStreamException;

import com.github.ladutsko.isbn.impl.RangeMessageParser;
import com.github.ladutsko.isbn.impl.model.ISBNRangeMessage;

import org.junit.Test;

/**
 * @author <a href="mailto:ladutsko@gmail.com">George Ladutsko</a>
 */
public class RangeMessageParserTest {

  @Test
  public void parseBundledRangeMessage() throws Exception {
    InputStream in = RangeMessageParserTest.class.getResourceAsStream("/com/github/ladutsko/isbn/RangeMessage.xml");
    assertThat(in, notNullValue());

    ISBNRangeMessage message;
    try {
      message = new RangeMessageParser().parse(in);
    } finally {
      in.close();
    }

    assertThat(message, notNullValue());
    assertThat(message.messageSource, notNullValue());
    assertThat(message.messageSerialNumber, notNullValue());
    assertThat(message.messageDate, notNullValue());
    assertThat(message.eanuccPrefixes, notNullValue());
    assertThat(message.eanuccPrefixes.isEmpty(), is(false));
    assertThat(message.registrationGroups, notNullValue());
    assertThat(message.registrationGroups.size() > 0, is(true));
  }

  @Test
  public void parseDoesNotResolveExternalEntity() throws Exception {
    String xml =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
        + "<!DOCTYPE ISBNRangeMessage [\n"
        + "<!ENTITY xxe SYSTEM \"file:///etc/passwd\">\n"
        + "]>\n"
        + "<ISBNRangeMessage>\n"
        + "  <MessageSource>&xxe;</MessageSource>\n"
        + "  <MessageSerialNumber>1</MessageSerialNumber>\n"
        + "  <MessageDate>2026-01-01</MessageDate>\n"
        + "  <EAN.UCCPrefixes/>\n"
        + "  <RegistrationGroups/>\n"
        + "</ISBNRangeMessage>\n";

    ISBNRangeMessage message = null;
    boolean failed = false;
    InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    try {
      message = new RangeMessageParser().parse(in);
    } catch (XMLStreamException e) {
      failed = true;
    } finally {
      in.close();
    }

    if (!failed) {
      assertThat(message, notNullValue());
      String source = message.messageSource;
      assertThat(source == null || (!source.contains("root:") && !source.contains("/etc/passwd")), is(true));
    }
  }

  @Test
  public void parseDoesNotResolveExternalDtd() throws Exception {
    String xml =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
        + "<!DOCTYPE ISBNRangeMessage SYSTEM \"file:///etc/passwd\">\n"
        + "<ISBNRangeMessage>\n"
        + "  <MessageSource>Internal</MessageSource>\n"
        + "  <MessageSerialNumber>1</MessageSerialNumber>\n"
        + "  <MessageDate>2026-01-01</MessageDate>\n"
        + "  <EAN.UCCPrefixes/>\n"
        + "  <RegistrationGroups/>\n"
        + "</ISBNRangeMessage>\n";

    ISBNRangeMessage message = null;
    boolean failed = false;
    InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    try {
      message = new RangeMessageParser().parse(in);
    } catch (XMLStreamException e) {
      failed = true;
    } finally {
      in.close();
    }

    if (!failed) {
      assertThat(message, notNullValue());
      String source = message.messageSource;
      assertThat(source == null || (!source.contains("root:") && !source.contains("/etc/passwd")), is(true));
    }
  }
}
