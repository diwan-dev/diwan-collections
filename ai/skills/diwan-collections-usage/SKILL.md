---
name: diwan-collections-usage
description: Use Diwan Collections in a Java, Kotlin or Android project. Use when adding the diwan-collections dependency, making a read-only EnumerableList, finding one or many items, handling DiwanCollectionsException (ItemNotFoundException, MultipleItemsFoundException) and its error codes, shaping results with the newList and sameness hooks, writing a custom Enumerable, or calling the library from Kotlin.
---

# Diwan Collections usage

## Steps

1. Add the dependency `org.aristonis:diwan-collections`. Its only runtime dependency is `org.aristonis:diwan-contracts`, which Gradle and Maven bring in. If it is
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
   - Sort: `sortBy(key)`, `sortBy(key, SortDirection.DESC)` and `sortUsing(comparator)`.
   - Sets: `unique()`, `unique(key)`, `duplicates()`, `duplicates(value)`, `diff(others)`,
     `intersection(others)`.
   - Split and shape: `partition(test)` (a `Partition` with `passed()` and `failed()`),
     `pluck(property)`.
   - Text: `implode(glue)`, `implode(text, glue)`, `join(glue, finalGlue)`.
   - Filter and map: `filter(test)`, `reject(test)`, `map(function)`, `flatMap(function)`.
   - Loop and chain: `each(action)`, `eachWhile(test)`, `tap(action)`, `pipe(function)`,
     `applyWhen(condition, callback)`, `applyUnless(condition, callback)` (each also takes an
     `otherwise` callback).
   - Combine: `concat(items)`, `zip(other, combiner)`.
   - Reverse and pad: `reverse()`, `pad(size, value)`.
5. Handle errors: catch `DiwanCollectionsException`, or `DiwanException` for every Diwan package,
   and read `errorCode()` and `context()`. `ItemNotFoundException` and
   `MultipleItemsFoundException` are subtypes.
6. Need your own type? Implement `Enumerable<T>` (give it `iterator()`), or extend
   `AbstractEnumerableList<T>` and supply `get(int)` and `size()`. To change what its operations
   return or how they compare elements, override `newList` and `sameness` (see the hook example).

## Error codes

The enum is `DiwanCollectionsErrorCode`; the full name reads `diwan.collections.<CODE>`.

| Code | Thrown when | Context keys |
|---|---|---|
| `ITEM_NOT_FOUND` | `firstOrFail` or `sole` finds nothing | none |
| `MULTIPLE_ITEMS_FOUND` | `sole` finds more than one | `count` |
| `RANGE_TOO_LARGE` | `range` has more than `Integer.MAX_VALUE` values | `from`, `to` |
| `PAD_SIZE_TOO_LARGE` | `pad` size cannot be reached | `size` |
| `NULL_SORT_KEY` | a `sortBy` key is null | `index` |
| `NULL_FLAT_MAP_RESULT` | a `flatMap` function returns null | `index` |
| `NULL_CALLBACK_RESULT` | an `applyWhen`/`applyUnless` callback or a `newList` hook returns null | `member`, `argument` |

Match on the code, not the message text.

## Example

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.ItemNotFoundException;
import org.aristonis.diwan.collection.MultipleItemsFoundException;
import org.aristonis.diwan.collection.Partition;
import org.aristonis.diwan.collection.SortDirection;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");

Map<Integer, List<String>> byLength = names.groupBy(String::length);
String grace = names.sole(n -> n.startsWith("G"));              // "Grace"
boolean hasAlan = names.containsWhere(n -> n.equals("Alan"));   // true
EnumerableList<Integer> down = EnumerableList.range(3, 1);      // [3, 2, 1]
EnumerableList<String> longestFirst = names.sortBy(String::length, SortDirection.DESC);
Partition<String> split = names.partition(n -> n.startsWith("A"));  // passed: Ada, Alan
String text = names.join(", ", " and ");                         // "Ada, Grace and Alan"
EnumerableList<String> upper = names.filter(n -> n.length() > 3).map(String::toUpperCase);  // [GRACE, ALAN]
EnumerableList<String> more = names.applyWhen(true, l -> l.concat(List.of("Linus")));
EnumerableList<String> tagged = names.zip(List.of(1, 2, 3), (n, i) -> i + ":" + n);
EnumerableList<String> padded = names.pad(5, "-");              // Ada, Grace, Alan, -, -

try {
    names.sole(n -> n.startsWith("A"));                          // Ada and Alan
} catch (MultipleItemsFoundException e) {
    int found = e.getCount();                                    // 2
} catch (ItemNotFoundException e) {
    // nothing matched
}

try {
    EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE);
} catch (DiwanCollectionsException e) {
    e.errorCode().code();                                        // "diwan.collections.RANGE_TOO_LARGE"
    e.context();                                                 // {from=-2147483648, to=2147483647}
}
```

Kotlin:

```kotlin
import org.aristonis.diwan.collection.DiwanCollectionsException
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.ItemNotFoundException
import org.aristonis.diwan.collection.MultipleItemsFoundException
import org.aristonis.diwan.collection.SortDirection

val names = EnumerableList.make("Ada", "Grace", "Alan")

val byLength: Map<Int, List<String>> = names.groupBy { it.length }
val grace = names.sole { it.startsWith("G") }              // "Grace"
val hasAlan = names.containsWhere { it == "Alan" }         // true
val down = EnumerableList.range(3, 1)                      // [3, 2, 1]
val longestFirst = names.sortBy({ it.length }, SortDirection.DESC)
val (startsWithA, others) = names.partition { it.startsWith("A") }  // Partition destructures
val text = names.join(", ", " and ")                       // "Ada, Grace and Alan"
val upper = names.filter { it.length > 3 }.map { it.uppercase() }  // [GRACE, ALAN]
val tagged = names.zip(listOf(1, 2, 3)) { n, i -> "$i:$n" }
val padded = names.pad(5, "-")

try {
    names.sole { it.startsWith("A") }                      // Ada and Alan
} catch (e: MultipleItemsFoundException) {
    val found = e.count                                    // 2
} catch (e: ItemNotFoundException) {
    // nothing matched
}

try {
    EnumerableList.range(Int.MIN_VALUE, Int.MAX_VALUE)
} catch (e: DiwanCollectionsException) {
    val code = e.errorCode().code()                        // "diwan.collections.RANGE_TOO_LARGE"
}
```

## Hooks

`AbstractEnumerableList` has two protected hooks. `newList(List<T>)` builds the result of `sortBy`,
`sortUsing`, `unique`, `duplicates()`, `diff`, `intersection`, `filter`, `reject`, `concat`,
`reverse` and `partition`; return a read-only list with exactly those elements, not `this`.
`sameness(Object)` returns the key that `unique()`, `duplicates()`, `diff` and `intersection`
compare; it must be pure and accept null. Defaults: a plain read-only list, and the element itself.

```java
import java.util.List;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.EnumerableList;

final class Names extends AbstractEnumerableList<String> {
    private final List<String> items;

    Names(List<String> items) { this.items = List.copyOf(items); }

    @Override public String get(int index) { return items.get(index); }
    @Override public int size() { return items.size(); }

    @Override
    protected EnumerableList<String> newList(List<String> elements) {
        return new Names(elements);          // filter, sortBy ... keep the Names type
    }

    @Override
    protected Object sameness(Object element) {
        return element instanceof String s ? s.toLowerCase() : element;   // case-insensitive
    }
}

Names names = new Names(List.of("Ada", "ada", "Grace"));
names.unique();                  // [Ada, Grace], a Names
names.filter(n -> n.length() > 3);   // [Grace], a Names
```

Kotlin:

```kotlin
import org.aristonis.diwan.collection.AbstractEnumerableList
import org.aristonis.diwan.collection.EnumerableList

class Names(items: List<String>) : AbstractEnumerableList<String>() {
    private val items = items.toList()

    override fun get(index: Int): String = items[index]
    override val size: Int get() = items.size

    override fun newList(elements: List<String>): EnumerableList<String> = Names(elements)

    override fun sameness(element: Any?): Any? =
        if (element is String) element.lowercase() else element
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
- Library errors are `DiwanCollectionsException`: catch it and switch on `errorCode()`, not on the
  message text. The context holds numbers and names, never an element of the list.
- `Optional` results are empty for a null element. `firstOrFail` and `sole` return a null element
  as `null`.
- A null predicate, function or list argument throws `NullPointerException`, and so does a null
  comparator, direction, `others`, glue or final glue.
- `sortBy`, `sortUsing`, `unique`, `duplicates`, `diff`, `intersection` and `pluck` return new
  read-only lists, and the two parts of a `Partition` are read-only lists. On a subtype of
  `EnumerableList`: the result is a plain `EnumerableList` and keeps none of the subtype's extra
  members.
- `filter`, `reject`, `map`, `flatMap`, `concat`, `reverse`, `zip` and `pad` return new read-only
  lists; `each`, `eachWhile` and `tap` return the receiver itself, not a copy. A null `concat`
  argument, `zip` list or combiner, callback or `otherwise` throws `NullPointerException`.
- `applyWhen` and `applyUnless` callbacks must not return null; it throws
  `DiwanCollectionsException` with `NULL_CALLBACK_RESULT`. Use `tap` for side
  effects. The names let Kotlin call them. `flatMap` throws `DiwanCollectionsException` with
  `NULL_FLAT_MAP_RESULT` and the index when the function returns null.
- `zip` is as long as the longer side and passes null for the missing side. `pad` adds at the end
  for a positive size and at the start for a negative size; a size that is too large throws
  `DiwanCollectionsException` with `PAD_SIZE_TOO_LARGE`.
- `sortBy` is stable, also for `SortDirection.DESC` (equal keys keep their order). A null sort key
  throws `DiwanCollectionsException` with `NULL_SORT_KEY` and the index of the element. For nulls-first, multi-key or
  other orders use `sortUsing` with a `Comparator`.
- `unique`, `duplicates`, `diff` and `intersection` compare with `equals` and `hashCode`: `1` and
  `1L` differ and arrays compare by identity. `diff` and `intersection` keep order and repeats.
  `duplicates(value)` returns the mapped values, not the original elements; `unique(key)` returns
  the original elements.
- `join(glue, finalGlue)` uses the final glue literally, even when it is empty. A null element is
  written as `null` in `implode` and `join`; an empty list gives an empty string.
- `times` and `range`: `times(0, f)` is an empty list; `range` throws `DiwanCollectionsException`
  with `RANGE_TOO_LARGE` when the range has more than `Integer.MAX_VALUE` values.
- `count()` returns `long`; `size()` returns `int`.
- `of` on a list the library made returns the same list, with no new copy.
- Kotlin: the stdlib extensions `first()`, `last()`, `single()`, `firstOrNull` and `find` do not
  call the library. `first()` on an empty list throws `NoSuchElementException`, not
  `ItemNotFoundException`. Use `firstOrFail()`, `sole`, `findFirst` and `lastWhere` to get the
  library behavior. The lambda forms `count { ... }` and `findLast { ... }` also resolve to the
  stdlib. The library's `findFirst`, `findLast()` and `lastWhere` return `Optional`, not a nullable.
- Kotlin: `sortBy { }` and `partition { }` resolve to the library members, and a `Partition`
  destructures with `val (passed, failed) = ...` (`component1`, `component2`). `intersect` and
  `distinct` stay the stdlib extensions: call `intersection` and `unique` for the library.
- Kotlin: `filter { }`, `map { }`, `flatMap { }`, `zip` and `reverse()` resolve to the library
  members and return an `EnumerableList`; `reverse()` returns a new list, not `Unit`.
- Member calls win over Kotlin extensions: `names.toList()`, `names.groupBy { }` and `names.count()`
  reach the library and return unmodifiable results. `size` is a property in Kotlin.
- A custom `AbstractEnumerableList` subclass cannot override the change methods (they are `final`).
  Add `RandomAccess` only if `get(int)` is constant time. On Java 21 and later, `reversed()` returns
  a plain read-only `List`, not an `EnumerableList`.
- On Android, API 28 and later is supported. Nothing else is needed: the library has no
  dependencies besides diwan-contracts and no reflection.

Docs: pages under `docs/en/collections/` in https://github.com/diwan-dev/diwan-docs
