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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;

import com.github.ladutsko.isbn.impl.model.Group;
import com.github.ladutsko.isbn.impl.model.ISBNRangeMessage;
import com.github.ladutsko.isbn.impl.model.Rule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.ladutsko.isbn.util.RangeMessageLoader;

/**
 * Formats ISBN-10 and ISBN-13 strings according to the International ISBN Agency registration
 * ranges from the bundled {@code RangeMessage.xml}. Range data is loaded lazily once and shared.
 * Each instance holds a mutable group separator, so mutating a shared instance is not thread-safe
 * (formatting with a fixed separator is).
 *
 * @author <a href="mailto:ladutsko@gmail.com">George Ladutsko</a>
 */
public class ISBNFormat {

  private static final Logger LOGGER = LoggerFactory.getLogger(ISBNFormat.class);

  public static final String HYPHEN_GROUP_SEPARATOR = "-";
  public static final String SPACE_GROUP_SEPARATOR = " ";

  private static final String RANGE_MESSAGE_RESOURCE_NAME = "RangeMessage.xml";

  private String groupSeparator;

  public ISBNFormat() {
    this(HYPHEN_GROUP_SEPARATOR);
  }

  public ISBNFormat(final String groupSeparator) {
    this.groupSeparator = groupSeparator;
  }

  /**
   * @return groupSeparator
   */
  public String getGroupSeparator() {
    return groupSeparator;
  }

  /**
   * @param groupSeparator groupSeparator
   */
  public void setGroupSeparator(final String groupSeparator) {
    this.groupSeparator = groupSeparator;
  }

  /**
   * Formats the given ISBN using this instance's group separator. A lowercase {@code x} is formatted
   * as uppercase {@code X}. The check digit is not validated.
   *
   * @param input character sequence representing a well-formed ISBN
   * @return formatted ISBN, or {@code null} if input is {@code null}
   * @throws ISBNException if input is not a well-formed ISBN shape
   */
  public String format(final CharSequence input) throws ISBNException {
    return format(input, getGroupSeparator());
  }

  /**
   * Formats the given ISBN using the specified group separator, such as
   * {@link #HYPHEN_GROUP_SEPARATOR} or {@link #SPACE_GROUP_SEPARATOR}. If {@code groupSeparator}
   * is {@code null}, {@link #HYPHEN_GROUP_SEPARATOR} is used. A lowercase {@code x} is formatted as
   * uppercase {@code X}. The check digit is not validated.
   *
   * @param input character sequence representing a well-formed ISBN
   * @param groupSeparator group separator, or {@code null} to use {@code "-"}
   * @return formatted ISBN, or {@code null} if input is {@code null}
   * @throws ISBNException if input is not a well-formed ISBN shape
   */
  public String format(final CharSequence input, final String groupSeparator) throws ISBNException {
    if (null == input)
      return null;

    Matcher m = ISBN.matcher(input);
    LOGGER.debug("Matcher: {}", m);

    assert 2 == m.groupCount() : "Unexpected groups count: " + m.groupCount();

    String normalized = ISBN.normalize(input).toUpperCase(Locale.ROOT);

    if (null != m.group(1)) {
      return format(normalized, (null == groupSeparator ? HYPHEN_GROUP_SEPARATOR : groupSeparator), 3);
    } else {
      return format(normalized, (null == groupSeparator ? HYPHEN_GROUP_SEPARATOR : groupSeparator), 0);
    }
  }

  protected String format(final String input, final String groupSeparator, final int beginIndex) {
    Map<String, List<Range>> rangeMap = getRangeMap();
    StringBuilder sb = new StringBuilder(17);
    if (0 < beginIndex)
      sb.append(input, 0, 3).append(groupSeparator);
    int start = beginIndex + 1;
    int end = beginIndex + 7;
    for (int i = start; end >= i; ++i) {
      String prefix = (0 == beginIndex ? ISBN.DEFAULT_PREFIX + input.substring(0, i) : input.substring(0, i));
      List<Range> rangeList = rangeMap.get(prefix);
      LOGGER.debug("Prefix {} contains {} range(s)", prefix, (null == rangeList ? 0 : rangeList.size()));
      if (null == rangeList) {
        continue;
      }
      sb.append(input, beginIndex, i).append(groupSeparator);
      if (rangeList.isEmpty()) {
        return sb.append(input, i, beginIndex + 9).append(groupSeparator).append(input.substring(beginIndex + 9)).toString();
      } else {
        for (Range range : rangeList) {
          String pubIdStr = input.substring(i, i + range.length);
          int pubId = Integer.parseInt(pubIdStr);
          if (range.min <= pubId && range.max >= pubId) {
            LOGGER.debug("Found publisher range {}-{}. Return formatted isbn.", range.min, range.max);
            return sb.append(pubIdStr).append(groupSeparator).append(input, i + range.length, beginIndex + 9).append(groupSeparator).append(input.substring(beginIndex + 9)).toString();
          }
        }
        break;
      }
    }

    LOGGER.debug("Not matched. Return simple formatted isbn.");

    sb.setLength(0);
    if (0 < beginIndex)
      sb.append(input, 0, 3).append(groupSeparator);
    return sb.append(input, beginIndex, beginIndex + 9).append(groupSeparator).append(input.substring(beginIndex + 9)).toString();
  }

  protected Map<String, List<Range>> getRangeMap() {
    return RangeMapHolder.RANGE_MAP;
  }

  private static Map<String, List<Range>> initialize() {
    LOGGER.trace("Start initialize ...");
    try {
      ISBNRangeMessage isbnRangeMessage = new RangeMessageLoader()
        .load(ISBNFormat.class.getResource(RANGE_MESSAGE_RESOURCE_NAME).toString());
      Map<String, List<Range>> rangeMap = new TreeMap<String, List<Range>>();
      for (Group group : isbnRangeMessage.registrationGroups) {
        List<Rule> ruleList = group.rules;
        List<Range> rangeList = new ArrayList<Range>(ruleList.size());
        for (Rule rule : ruleList) {
          int length = Integer.parseInt(rule.length);
          if (0 == length)
            continue;

          String rangeStr = rule.range;
          int p = rangeStr.indexOf('-');

          Range range = new Range();
          range.length = length;
          range.min = Integer.parseInt(rangeStr.substring(0, length));
          range.max = Integer.parseInt(rangeStr.substring(p+1, p+1+length));

          rangeList.add(range);
        }

        String prefix = group.prefix.replace("-", "");
        LOGGER.debug("Put {} range(s) for prefix {}", rangeList.size(), prefix);
        rangeMap.put(prefix, rangeList);
      }
      return Collections.unmodifiableMap(rangeMap);
    } catch (Exception e) {
      throw new RuntimeException(e.getMessage(), e);
    }
  }

  private static final class RangeMapHolder {
    private static final Map<String, List<Range>> RANGE_MAP = initialize();
  }

  protected static class Range {
    protected int length;
    protected int min;
    protected int max;
  }
}
