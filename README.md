# ISBN core ![Main CI](https://github.com/ladutsko/isbn-core/actions/workflows/main.yml/badge.svg) [![Maven Central](https://maven-badges.herokuapp.com/maven-central/com.github.ladutsko/isbn-core/badge.svg)](https://maven-badges.herokuapp.com/maven-central/com.github.ladutsko/isbn-core) [![javadoc](https://javadoc.io/badge2/com.github.ladutsko/isbn-core/javadoc.svg)](https://javadoc.io/doc/com.github.ladutsko/isbn-core)

`ISBN core` is a small library that contains a representation object of ISBN-10 and ISBN-13 and
tools to parse, validate and format one.

## Features

* Parse, validate and format ISBN-10 and ISBN-13
* Convert ISBN-10 to ISBN-13 and 978-prefixed ISBN-13 to ISBN-10
* Generate `urn:isbn:` URIs via `ISBN.toURI()`
* Java 8+
* OSGi bundle
* JPMS automatic module name: `com.github.ladutsko.isbn`
* GraalVM native-image compatible

## Installation

Maven:

```xml
<dependency>
    <groupId>com.github.ladutsko</groupId>
    <artifactId>isbn-core</artifactId>
    <version>3.0.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'com.github.ladutsko:isbn-core:3.0.0'
```

## Quick start

```java
import com.github.ladutsko.isbn.ISBN;
import com.github.ladutsko.isbn.ISBNException;
import com.github.ladutsko.isbn.ISBNFormat;

public class HelloWorld {
    public static void main(String[] args) {
        try {
            ISBN isbn = ISBN.parseIsbn("0131872486");
            System.out.println(isbn.getIsbn13()); // output: 9780131872486
            System.out.println(isbn.getIsbn10()); // output: 0131872486

            ISBNFormat format = new ISBNFormat();
            System.out.println(format.format(isbn.getIsbn10())); // output: 0-13-187248-6
            System.out.println(format.format(isbn.getIsbn13())); // output: 978-0-13-187248-6
        } catch (ISBNException e) {
            // Malformed input or invalid check digit
            e.printStackTrace();
        }
    }
}
```

## API overview

* `ISBN.parseIsbn(CharSequence)` — parses a complete ISBN-10 or ISBN-13 into an immutable `ISBN`.
* `ISBN.isValid(CharSequence)` — returns `true` only for a complete, valid ISBN-10 or ISBN-13 with a correct check digit.
* `ISBN.isIsbn10(CharSequence)` / `ISBN.isIsbn13(CharSequence)` — check whether the input has the shape of an ISBN-10 or ISBN-13; the checksum is not verified.
* `ISBN.calculateCheckDigit(CharSequence)` — returns the check digit for an ISBN-10 or ISBN-13 input (the input may include or omit the check digit).
* `ISBN.normalize(CharSequence)` — removes every character except digits and `X`/`x`; no validation is performed.
* `ISBN` getters and utilities: `getIsbn13()`, `getIsbn10()`, `toURI()` (returns `urn:isbn:<isbn13>`), `equals()`, `hashCode()`, `toString()`.
* `ISBNFormat.format(CharSequence)` — formats an ISBN using the formatter's separator, which defaults to `-`.
* `ISBNFormat.format(CharSequence, String)` — formats an ISBN using the given separator (for example `" "`, or any custom string; `null` falls back to `-`).
* `ISBNFormat.getGroupSeparator()` / `setGroupSeparator(String)` — read or change the instance's separator; `new ISBNFormat(separator)` sets it at construction time.

Validation and formatting example:

```java
ISBN.isValid("978-0-13-187248-6");          // true
ISBN.isValid("978-0-13-187248-7");          // false (bad check digit)
ISBN.normalize("978-0-13-187248-6");        // "9780131872486"
ISBN.calculateCheckDigit("978013187248");   // "6"

ISBNFormat hyphen = new ISBNFormat();
ISBNFormat space = new ISBNFormat(ISBNFormat.SPACE_GROUP_SEPARATOR);

hyphen.format("9780131872486");             // "978-0-13-187248-6"
space.format("9780131872486");              // "978 0 13 187248 6"
hyphen.format("0131872486", ".");           // "0.13.187248.6"
```

## Behavior notes

* **Complete ISBN input only.** `parseIsbn`, `isValid`, `isIsbn10`, `isIsbn13`, `calculateCheckDigit` and `ISBNFormat.format` require the entire input to be an ISBN; an ISBN embedded in surrounding text is not extracted (for example, `"ISBN 978-0-13-187248-6"` is rejected).
* **Separators and case.** Spaces, hyphens and other single separator characters between digits are accepted when parsing, validating and formatting. A lowercase check digit `x` is normalized and formatted as uppercase `X`.
* **Exceptions.**
  * `ISBN.parseIsbn(null)` and `ISBN.parseIsbn("")` throw `IllegalArgumentException`.
  * `ISBN.parseIsbn` throws `ISBNException` for malformed input or a wrong check digit.
  * `ISBNFormat.format(null)` returns `null`; `ISBNFormat.format` throws `ISBNException` for malformed input and does not verify the check digit.
* **Validation.** `ISBN.isValid` returns `false` for `null`, malformed, incomplete or bad-checksum input, and `true` only for a complete valid ISBN-10 or ISBN-13. `isIsbn10` and `isIsbn13` check only syntax/shape, not the checksum.
* **Normalization.** `ISBN.normalize` strips everything except digits and `X`/`x` and does not validate its input; it returns `null` for `null`.
* **ISBN-10 availability.** `getIsbn10()` returns `null` for ISBN-13 values that do not start with `978` (that is, `979`-prefixed ISBN-13 values).
* **Thread safety.** `ISBN` is immutable and thread-safe, and it implements `Serializable`. `ISBNFormat` has a mutable group separator, so do not mutate a shared instance concurrently. Formatting with a fixed separator (using `format(input, separator)` or a non-shared formatter) is safe; the ISBN range data is loaded lazily and shared.
* **Logging.** The library uses the SLF4J API. Applications should provide an SLF4J binding to avoid SLF4J's "No providers were found" warning.

## ISBN ranges

Formatting uses the bundled `RangeMessage.xml` from the International ISBN Agency. See [CHANGELOG.md](CHANGELOG.md) for the date/version of the bundled range data.

## Building and testing

Requires Java 8+ (Maven Wrapper included; on Windows use `mvnw.cmd` instead of `./mvnw`).

```bash
./mvnw verify             # build and run tests
./mvnw -Pnative verify    # run native-image tests
./mvnw -Pupdates compile  # generate outdated dependency/plugin reports in target/reports/versions/
```

## License

MIT License. See [LICENSE](LICENSE).
