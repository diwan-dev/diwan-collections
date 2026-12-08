---
name: diwan-collections-usage
description: Use Diwan Collections in a Java, Kotlin or Android project. Use when adding the diwan-collections dependency, making a read-only EnumerableList, finding one or many items, handling ItemNotFoundException or MultipleItemsFoundException, writing a custom Enumerable, or calling the library from Kotlin.
---

# Diwan Collections usage

## Steps

1. Add the dependency `org.aristonis:diwan-collections`. It has no runtime dependencies. If it is
   not on Maven Central yet, run `./gradlew publishToMavenLocal` in the library repository, add
   `mavenLocal()` to your repositories and use `0.1.0-SNAPSHOT`.
2. Import from `org.aristonis.diwan.collection` only.
3. Make a list: `EnumerableList.of(list)` (read-only copy), `make(a, b, c)`, `empty()`,
   `times(count, i -> ...)` (the index starts at 1) or `range(from, to)` (counts down when
   `from > to`).
4. Read it as a `List`, or use the added methods:
   - Optional results: `findFirst(predicate)`, `findLast()`, `lastWhere(predicate)`.
   - Throwing results: `firstOrFail()`, `firstOrFail(predicate)`, `sole()`, `sole(predicate)`.
   - Checks: `containsWhere`, `doesntContainWhere`, `isNotEmpty`, `search` (index or `-1`).
   - Conversions: `toList`, `toSet`, `toMap`, `groupBy`, `stream`, `count`.
5. Need your own type? Implement `Enumerable<T>` (give it `iterator()`), or extend
   `AbstractEnumerableList<T>` and supply `get(int)` and `size()`.

## Example

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.ItemNotFoundException;
import org.aristonis.diwan.collection.MultipleItemsFoundException;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");

Map<Integer, List<String>> byLength = names.groupBy(String::length);
String grace = names.sole(n -> n.startsWith("G"));              // "Grace"
boolean hasAlan = names.containsWhere(n -> n.equals("Alan"));   // true
EnumerableList<Integer> down = EnumerableList.range(3, 1);      // [3, 2, 1]

try {
    names.sole(n -> n.startsWith("A"));                          // Ada and Alan
} catch (MultipleItemsFoundException e) {
    int found = e.getCount();                                    // 2
} catch (ItemNotFoundException e) {
    // nothing matched
}
```

Kotlin:

```kotlin
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.ItemNotFoundException
import org.aristonis.diwan.collection.MultipleItemsFoundException

val names = EnumerableList.make("Ada", "Grace", "Alan")

val byLength: Map<Int, List<String>> = names.groupBy { it.length }
val grace = names.sole { it.startsWith("G") }              // "Grace"
val hasAlan = names.containsWhere { it == "Alan" }         // true
val down = EnumerableList.range(3, 1)                      // [3, 2, 1]

try {
    names.sole { it.startsWith("A") }                      // Ada and Alan
} catch (e: MultipleItemsFoundException) {
    val found = e.count                                    // 2
} catch (e: ItemNotFoundException) {
    // nothing matched
}
```

## Pitfalls

- A list is read-only. `add`, `remove`, `set`, `sort`, `clear`, `removeIf` and the other change
  methods throw `UnsupportedOperationException`, and so does `iterator().remove()`. `subList` is an
  unmodifiable view. To change data, copy into an `ArrayList`, change it, and call
  `EnumerableList.of` again.
- `toList`, `toSet`, `toMap` and `groupBy` return unmodifiable copies, not live views. They keep
  the order of the sequence.
- `firstOrFail()` throws `ItemNotFoundException` for an empty list. `sole()` throws it for an empty
  list and `MultipleItemsFoundException` for more than one item. `sole(predicate)` throws them for
  no match and for more than one match. `getCount()` is the number of items or matches found.
- `Optional` results are empty for a null element. `firstOrFail` and `sole` return a null element
  as `null`.
- A null predicate, function or list argument throws `NullPointerException`.
- `times` and `range`: `times(0, f)` is an empty list; `range` throws `IllegalArgumentException`
  when the range has more than `Integer.MAX_VALUE` values.
- `count()` returns `long`; `size()` returns `int`.
- `of` on a list the library made returns the same list, with no new copy.
- Kotlin: the stdlib extensions `first()`, `last()`, `single()`, `firstOrNull` and `find` do not
  call the library. `first()` on an empty list throws `NoSuchElementException`, not
  `ItemNotFoundException`. Use `firstOrFail()`, `sole`, `findFirst` and `lastWhere` to get the
  library behavior. The lambda forms `count { ... }` and `findLast { ... }` also resolve to the
  stdlib. The library's `findFirst`, `findLast()` and `lastWhere` return `Optional`, not a nullable.
- Member calls win over Kotlin extensions: `names.toList()`, `names.groupBy { }` and `names.count()`
  reach the library and return unmodifiable results. `size` is a property in Kotlin.
- Never import from `org.aristonis.diwan.collection.internal`. It is not public API and the module
  does not export it to your code.
- A custom `AbstractEnumerableList` subclass cannot override the change methods (they are `final`).
  Add `RandomAccess` only if `get(int)` is constant time. On Java 21 and later, `reversed()` returns
  a plain read-only `List`, not an `EnumerableList`.
- On Android, API 28 and later is supported. Nothing else is needed: the library has no
  dependencies and no reflection.

Docs: pages under `docs/en/collections/` in https://github.com/diwan-dev/diwan-docs
