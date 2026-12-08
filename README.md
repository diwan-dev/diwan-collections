# Diwan Collections

Diwan Collections is a port of Laravel's `illuminate/collections` to Java. It provides read-only
sequences that turn into plain JDK collections when you need them. It depends on the JDK only.

Version 0.1.0 has three types, all in package `org.aristonis.diwan.collection`:

- `Enumerable<T>`: a read-only sequence with `stream`, `toList`, `toSet`, `toMap`, `groupBy`,
  `count`, `isEmpty` and `findFirst`.
- `EnumerableList<T>`: a read-only `List` that is also an `Enumerable`.
- `AbstractEnumerableList<T>`: a base class for `EnumerableList`. A subclass supplies `get(int)`
  and `size()`, and every change method is final and throws `UnsupportedOperationException`.

These types moved here from the `diwan-database` core package with no change. `diwan-database`
depends on this artifact.

## Install

Diwan Collections is not published yet. Until it is, run `./gradlew publishToMavenLocal` in this
repository, add `mavenLocal()` to your repositories, and depend on `0.1.0-SNAPSHOT`. The `0.1.0`
snippets below apply after the release.

Gradle (Kotlin DSL):

```kotlin
implementation("org.aristonis:diwan-collections:0.1.0")
```

Maven:

```xml
<dependency>
  <groupId>org.aristonis</groupId>
  <artifactId>diwan-collections</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Types

### EnumerableList

`EnumerableList.of(list)` makes a read-only copy of any `List`. The result works as a `List` and
as an `Enumerable`.

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableList;

EnumerableList<String> names = EnumerableList.of(List.of("Ada", "Grace", "Alan"));
Map<Integer, List<String>> byLength = names.groupBy(String::length);
```

Rules for `Enumerable`:

- No method changes the sequence.
- `toList`, `toSet`, `toMap` and `groupBy` return unmodifiable copies. Callers must not expect
  them to be live views.
- `findFirst` returns an `Optional`, and it is empty for an empty sequence.

## Requirements

- Java 17 or later at run time. The JAR is plain Java 17 bytecode.
- Desktop and server applications on Java 17 or later, including Spring applications.
- Android 9 (API 28) or later.
- Kotlin code can use the types.

## Build

Run the build with the Gradle wrapper. Gradle 9.8.2 runs on JDK 21.

```sh
./gradlew testOn17
```

## License

MIT. See [LICENSE](LICENSE).
