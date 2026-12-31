# Diwan Collections

Diwan Collections is a port of Laravel's `illuminate/collections` to Java. It provides read-only
sequences that turn into plain JDK collections when you need them. It depends on the JDK and
diwan-contracts.

The public types sit in five packages:

- `org.aristonis.diwan.collection`: `Enumerable<T>`, a read-only sequence; `EnumerableList<T>`, a
  read-only `List` that is also an `Enumerable`; `EnumerableMap<K, V>`; `LazyEnumerable<T>`, a lazy
  view of an `Enumerable`; `SortDirection`; and `DiwanCollectionsException`, the abstract base of the library's errors, with its code enum
  `DiwanCollectionsErrorCode`.
- `org.aristonis.diwan.collection.exception`: one exception class for each error code, such as
  `DiwanCollectionsItemNotFoundException` and `DiwanCollectionsRangeTooLargeException`.
- `org.aristonis.diwan.collection.list`: `AbstractEnumerableList<T>`, a base class for
  `EnumerableList`, and `Partition<T>`, the result of `partition`.
- `org.aristonis.diwan.collection.path`: `Arr`, which reads and writes nested maps and lists by dot path.
- `org.aristonis.diwan.collection.json`: `StrictJsonEncoder`, a strict JSON writer.

`diwan-database` depends on this artifact, so applications that use it already have these types.

## Install

Gradle (Kotlin DSL):

```kotlin
implementation("org.aristonis:diwan-collections:0.2.0")
```

Maven:

```xml
<dependency>
  <groupId>org.aristonis</groupId>
  <artifactId>diwan-collections</artifactId>
  <version>0.2.0</version>
</dependency>
```

## Types

### EnumerableList

`EnumerableList.of(list)` makes a read-only copy of any `List`. The result works as a `List` and
as an `Enumerable`.

```java
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;

EnumerableList<String> names = EnumerableList.of(List.of("Ada", "Grace", "Alan"));
EnumerableMap<Integer, EnumerableList<String>> byLength = names.groupBy(String::length);
```

To read a list you have just built without a second copy, hand it over with `adopt`: `EnumerableList<String> view = EnumerableList.adopt(builtList);`. Do not change the list afterwards; use `of` when you keep it.

Rules for `Enumerable`:

- No method changes the sequence.
- `toList`, `toSet` and `toMap` return unmodifiable copies, and `groupBy` returns a read-only
  `EnumerableMap`. Callers must not expect them to be live views.
- `findFirst` returns an `Optional`, and it is empty for an empty sequence.

### EnumerableMap

`EnumerableMap<K, V>` is a read-only `Map` that keeps the order of its entries. `groupBy` and
`mapWithKeys` return one, and its keys keep the order in which they were first seen.

```java
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;

EnumerableList<String> names = EnumerableList.of(List.of("Ada", "Grace", "Alan"));
EnumerableMap<Integer, EnumerableList<String>> byLength = names.groupBy(String::length);
EnumerableList<String> fiveLetters = byLength.get(5); // [Grace]
```

Factories: `EnumerableMap.of(map)` copies a map, `EnumerableMap.adopt(map)` reads from a map you hand
over without copying it, and `EnumerableMap.empty()` makes an empty map. `values()` returns a new
`EnumerableList` snapshot on each call, not a live view.

Operations, each returning a new read-only map: `flip`, `sortKeys()`, `sortKeys(SortDirection)` and
`sortKeys(Comparator)`, `only(keys)`, `except(keys)`, `filter(test)`, `mapWithKeys`, `keyBy`,
`countBy`, `groupBy`, `mergeWith(other)` and `union(other)`. On an `EnumerableMap`, a
function that takes a key and its value gets the key first.

```java
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableMap;

EnumerableMap<String, Integer> a = EnumerableMap.of(Map.of("x", 1));
EnumerableMap<String, Integer> b = EnumerableMap.of(Map.of("x", 2, "y", 3));
EnumerableMap<String, Integer> other = a.mergeWith(b); // x=2, y=3: the other map wins
EnumerableMap<String, Integer> mine = a.union(b);      // x=1, y=3: this map wins
EnumerableMap<String, Integer> large = b.filter((key, value) -> value > 2); // y=3
```

- `mergeWith`: on a shared key the other map's value wins. It is not called `merge`, because
  `Map.merge` is the JDK method that changes a map in place and throws on a read-only map.
- `union`: on a shared key this map's value wins, and a stored `null` stays.
- `sortKeys()` and `sortKeys(SortDirection)` throw `NULL_SORT_KEY` for a null key; with a
  `Comparator` the comparator decides how a null key sorts.
- A bare `sortKeys(null)` does not compile, because two overloads match; cast to the intended type.

### Lazy

`lazy()` on any `Enumerable` returns a `LazyEnumerable`, a view that reads its source one element
at a time. Each step is recorded when you call it and runs only while a terminal operation reads
the sequence. `eager()` reads the view into an `EnumerableList`.

- Factories: `LazyEnumerable.from(Iterable)`, `range(from, to)`, `times(count, factory)` and
  `empty()`.
- Steps: `filter`, `reject`, `map`, `flatMap`, `tapEach`, `concat`, `take`, `takeLast`, `skip`, `takeWhile`,
  `takeUntil`, `skipWhile`, `skipUntil`, `zip`, `zipAll`, `chunk`, `sliding`, `chunkWhile` and `chunkBy`, and
  the `where` filters of the list. `takeLast` reads the whole source first.
- Terminals that stop early, at the element that decides the answer: `findFirst(test)`,
  `firstOrFail`, `sole` (stops at the second match), `containsWhere`, `every` and `search`.
- Terminals that read to the end: `sum`, `sumDouble`, `sumDecimal`, `avg`, `min`, `max`, `reduce`,
  `implode` and `join`.

```java
import java.util.List;
import org.aristonis.diwan.collection.LazyEnumerable;

List<Integer> source = List.of(1, 2, 3, 4, 5, 6);
List<Integer> firstTwoEven = LazyEnumerable.from(source)
        .filter(n -> n % 2 == 0)
        .map(n -> n * 10)
        .take(2)
        .eager();                                  // [20, 40]
boolean found = LazyEnumerable.from(source).containsWhere(n -> n > 3); // true, stops at 4
```

- When the source is an `AutoCloseable` (a cursor, for example), the chain closes it once, when
  the pass ends: at the end of the source, at an early stop, or when the source or a callback
  throws. `keepOpen()` turns the automatic closing off for that chain.
- A checked exception from `close()` becomes `SOURCE_CLOSE_FAILED`
  (`DiwanCollectionsSourceCloseFailedException`) with the checked exception as its cause. When
  another error is already in flight, the close failure is added to it as a suppressed exception.
- The source is closed when the last needed element is pulled, so an element must not be a live
  view over the source, such as a row object that reads from an open cursor. Copy what you need
  inside a `map` step.
- A view is not thread safe. It is as re-iterable as its source: each pass starts again over the
  source, so a one-shot source fails on a second pass. A closed source needs `keepOpen()` or an
  `eager()` copy for a second pass.
- Building a view and adding steps read nothing. A null argument fails at once with
  `NullPointerException`.

### Factories and access

Factories: `empty`, `make`, `times`, `range`, `of`, `adopt` and `wrap`. `of(list)` copies a list,
`adopt(list)` reads from a list you hand over, and `wrap(value)` makes a one-element list, or an
empty list for null.

Access methods: `findFirst(Predicate)`, `findLast`, `lastWhere`, `firstOrFail`, `sole`,
`containsWhere`, `doesntContainWhere`, `isNotEmpty`, `search`.

```java
import org.aristonis.diwan.collection.EnumerableList;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");
String grace = names.sole(n -> n.startsWith("G"));          // "Grace"
String first = names.firstOrFail(n -> n.length() > 3);      // "Grace"
boolean hasAlan = names.containsWhere(n -> n.equals("Alan")); // true
EnumerableList<Integer> down = EnumerableList.range(3, 1);    // [3, 2, 1]
```

- Optional results are empty for a null element.
- `firstOrFail` and `sole` return a null element as null.
- `firstOrFail` throws `DiwanCollectionsItemNotFoundException` when nothing matches.
- `sole` throws `DiwanCollectionsItemNotFoundException` for no match, and `DiwanCollectionsMultipleItemsFoundException` (with
  `getCount()`) for more than one match.
- A null predicate throws `NullPointerException`.
- Every list is read-only.

### Sort, sets and text

Sorting: `sortedBy` (with or without a `SortDirection`) and `sortUsing`. Sets: `unique`,
`duplicates`, `diff` and `intersection`. Reshaping: `partition` and `pluck`. Text: `implode` and
`join`.

```java
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.SortDirection;
import org.aristonis.diwan.collection.list.Partition;

EnumerableList<String> names = EnumerableList.make("Grace", "Ada", "Alan", "Ada");
EnumerableList<String> byLength = names.sortedBy(String::length, SortDirection.DESC); // [Grace, Alan, Ada, Ada]
EnumerableList<String> distinct = names.unique();                                   // [Grace, Ada, Alan]
Partition<String> parts = names.partition(n -> n.startsWith("A"));                 // passed: [Ada, Alan, Ada]
String text = names.implode(", ");                                                  // "Grace, Ada, Alan, Ada"
String sentence = distinct.join(", ", " and ");                                     // "Grace, Ada and Alan"
```

- Every result is a new read-only list.
- A null argument throws `NullPointerException`.
- A null sort key throws `NullPointerException` that names the index of the item.
- Equality is `equals` and `hashCode`.
- Ties keep their original order.

### Transform and combine

Transforming: `filter`, `reject`, `map` and `flatMap`. Side effects: `each`, `eachWhile` and
`tap`. Pipelines: `pipe`, `applyWhen`, `applyUnless` and `applyWhenEmpty`. Combining: `concat`, `zip`, `zipAll` and `pad`.
Keyed results: `groupBy(key, value)`, `combine(values)` and `crossJoin(lists)`.
`reverse` returns the items in reverse order. `shuffled()` and `shuffled(Random)` return them in random order. Where filters: `where(key, value)`, `whereNull(key)`,
`whereNotNull()`, `whereNotNull(key)`, `whereIn(key, values)`, `whereNotIn(key, values)`,
`whereBetween(key, from, to)`, `whereNotBetween(key, from, to)`, `whereInstanceOf(Class<R>)` and
`whereInstanceOf(Class<?>...)`.

```java
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");
// [Grace, Alan]
EnumerableList<String> longNames = names.filter(n -> n.length() > 3);
// [3, 5, 4]
EnumerableList<Integer> lengths = names.map(String::length);
// [Alan, Grace, Ada]
EnumerableList<String> reversed = names.applyWhen(true, l -> l.reverse());
// [Ada, Grace, Alan, Linus]
EnumerableList<String> extended = names.concat(List.of("Linus"));
// [Ada:36, Grace:85, Alan:54]
EnumerableList<String> pairs = names.zip(List.of(36, 85, 54), (n, age) -> n + ":" + age);
// [-, -, Ada, Grace, Alan]
EnumerableList<String> padded = names.pad(-5, "-");
```

- Every list result is a new read-only list.
- `each`, `eachWhile` and `tap` return the same list.
- A null argument throws `NullPointerException`.
- A null result of a `flatMap` callback throws `DiwanCollectionsNullFlatMapResultException`
  (`NULL_FLAT_MAP_RESULT`); a null result of an `applyWhen`, `applyUnless` or `applyWhenEmpty`
  callback throws `DiwanCollectionsNullCallbackResultException` (`NULL_CALLBACK_RESULT`).
- `zip` stops at the end of the shorter side. `zipAll` uses the length of the longer side, and
  `null` stands in for each missing item on the shorter side.
- `pad` takes a positive size to pad at the end and a negative size to pad at the start.
- `map` and `pluck` are the same operation.
- `groupBy(key, value)` groups the values that the `value` function gives by the `key` function.
  Keys keep their first-seen order, and each group is a read-only list.
- `combine(List<? extends V> values)` pairs each item of the list, as a key, with the value at the
  same position, into a read-only map. A different size throws `SIZE_MISMATCH`. A later duplicate
  key keeps its first position and takes the later value.
- `crossJoin(List<? extends List<? extends T>> lists)` returns every combination as a read-only
  row, with this list varying slowest. If any input is empty, the result is empty. A result of more
  rows than a list can hold throws `PRODUCT_TOO_LARGE`. The rows are built in memory, so a few lists
  of a few thousand items already need gigabytes.

### Slice, page and chunk

Slicing: `take`, `takeLast`, `skip`, `slice`, `nth` and `forPage`. Conditional slicing: `takeUntil`,
`takeWhile`, `skipUntil` and `skipWhile`. Chunks and windows: `chunk`, `chunkWhile`, `chunkBy`, `split`,
`splitIn` and `sliding`.

- Every flat result is a new read-only list. A result is never the receiver.
- `take`, `takeLast` and `skip` take a count. A count below 0 throws `COUNT_TOO_SMALL`. `slice` does
  not throw for any offset or length.
- `nth` takes a step and an offset. A step below 1 throws `STEP_TOO_SMALL`.
- `forPage` takes a page size. A size below 1 throws `SIZE_TOO_SMALL`. A page of 0 or less is the
  first page.
- `chunk` and `sliding` take a size. A size below 1 throws `SIZE_TOO_SMALL`. `sliding` also
  checks its step, and a step below 1 throws `STEP_TOO_SMALL`.
- `split` and `splitIn` take a group count. A count below 1 throws `GROUP_COUNT_TOO_SMALL`.
- Each chunk, window or group is a separate read-only list. Windows from `sliding` overlap.
- `chunkBy(key)` makes a run of adjacent items with equal keys, compared with `equals`, so null keys are equal. The key is called once per item.
- A null test in `takeUntil`, `takeWhile`, `skipUntil`, `skipWhile` or `chunkWhile` throws
  `NullPointerException`.

### Totals and summaries

Totals and averages: `sum`, `sumDouble`, `sumDecimal`, `avg` and `median`. Extremes and most common
values: `min`, `max` and `mode`. Shares of the list: `percentage` and `percentageDecimal`. Folds and
tests: `reduce` and `every`.

- `sum` adds exact `long` values. A total outside the `long` range throws `SUM_OVERFLOW`. Empty gives `0`.
- `sumDouble` adds with plain IEEE `double` arithmetic. `Infinity` and `NaN` are results. Empty gives `0.0`.
- `sumDecimal` adds exact `BigDecimal` values and rounds once at the end. Use it for money. The
  two-argument form rounds `HALF_UP`. A scale below 0 throws `SCALE_TOO_SMALL`.
- `avg` and `median` always return an `OptionalDouble`. Empty gives an empty result.
- `min` and `max` return an `Optional` of the extreme key. Null keys are skipped. All-null or empty gives empty.
- `mode()` returns the first-seen element of every group with the top count, in first-seen order.
  Null elements are skipped. `mode(value)` does the same on the mapped values.
- `percentage` returns the share of matching elements as an `OptionalDouble`. It needs a scale, and a
  scale below 0 throws `SCALE_TOO_SMALL`. Empty gives empty.
- `percentageDecimal` is the exact `BigDecimal` form of `percentage`, returned as an `Optional`.
- `reduce` needs an initial value. It returns the initial value unchanged for an empty list.
- `every` is `true` when all elements pass, and `true` for an empty list.

## JSON

`EnumerableList` and `EnumerableMap` implement `Jsonable` from diwan-contracts. Each has
`toJson()`, `toJson(JsonEncoder)`, `toPrettyJson()` and `toPrettyJson(JsonEncoder)`; a subclass of
`AbstractEnumerableList` gets the same methods.

```java
import org.aristonis.diwan.collection.EnumerableList;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace");
String compact = names.toJson();        // ["Ada","Grace"]
String pretty = names.toPrettyJson();   // two-space indentation
```

- `StrictJsonEncoder`, in `org.aristonis.diwan.collection.json`, is the encoder used when you pass
  none. It writes only a closed set of values: `null`, `Jsonable`, `Arrayable`, a `Map` with
  `String` keys, a `List`, `String`, `Boolean` and the number types `Byte`, `Short`, `Integer`,
  `Long`, `BigInteger`, `BigDecimal`, `Float` and `Double`. Any other type fails.
- It limits nesting depth to 512, and one instance is thread-safe and can be shared.
- The slash is not escaped, so the text is not safe to place inside HTML or a script block without
  more escaping.

## Path helpers

`Arr` reads, writes and removes values in nested maps and lists by dot path. `Arr.get(root, path,
fallback)` returns the value at the path, or the fallback when a segment is missing, and `Arr.set`
returns a new tree with the value changed. `Arr.dataGet` reads with a `*` wildcard, which collects
the value of the path from every item of a list. `Arr.dataFill` writes a value only where the path
is missing, and `Arr.dataForget` removes the value at the path. `Arr.has` tells whether a path (or
every path of an `Iterable`) exists, `Arr.forget` returns a new tree without the value at a path,
`Arr.dot` flattens a nested map into one level of dot-path keys, and `Arr.undot` does the reverse.
`Arr.deepCopy` copies a whole tree of maps and lists into changeable ones, and `Arr.deepUnmodifiable`
puts a read-only cover over a tree without copying it; `Arr.deepUnmodifiable(Arr.deepCopy(data))` gives
a read-only snapshot.

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.path.Arr;

Map<String, Object> config = Map.of("app", Map.of("name", "Diwan", "port", 8080));
Object name = Arr.get(config, "app.name", null);           // "Diwan"
Object host = Arr.get(config, "app.host", "localhost");   // "localhost"
EnumerableMap<String, Object> updated = Arr.set(config, "app.port", 9090);
Object port = Arr.get(config, "app.port", null);          // 8080: the input is unchanged

List<Map<String, Object>> users = List.of(Map.of("name", "Ada"), Map.of("name", "Grace"));
Object names = Arr.dataGet(users, "*.name", null);        // [Ada, Grace]
```

- A string path is always split on every dot. An empty path or an empty segment (such as `a..b`)
  throws `PATH_MALFORMED`. A key that holds a dot is reached only with a segment list, such as
  `List.of("a.b")` in `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or `Arr.dataForget`.
- A stored `null` is a present value, so the fallback is not used for it.
- A fallback is returned as it is. A `Supplier` given as the fallback is never called.
- `Arr.set` copies only the nodes on the path and shares the rest with the input, so do not change
  the input afterwards. A caller map stays a map and a caller list stays a list. Writing through a
  scalar or a stored `null` throws `PATH_SET_CONFLICT` and changes nothing.
- `Arr.getAs` checks the type of the value. A value of another type throws
  `PATH_VALUE_TYPE_MISMATCH`.

## Errors

Every error the package throws on purpose, except the JSON errors, is a
`DiwanCollectionsException`, so one catch covers them all. The JSON writer throws the classes of
diwan-contracts (`DiwanContractsJsonUnsupportedTypeException`, `DiwanContractsJsonKeyNotStringException`,
`DiwanContractsJsonTooDeepException` and the like), all extending
`DiwanContractsJsonEncodingException`; catch that class for them. The message of a package error starts with the code, for example
`diwan.collections.ITEM_NOT_FOUND: No item was found.`

A null argument throws `NullPointerException`, a change to a read-only list or map throws
`UnsupportedOperationException`, and an index out of range throws `IndexOutOfBoundsException`.
These stay plain JDK exceptions with no Diwan code.

The twenty-two codes are in `DiwanCollectionsErrorCode`:

- `ITEM_NOT_FOUND`: a lookup that expects one item found none.
- `MULTIPLE_ITEMS_FOUND`: a lookup that expects one item found several (context key `count`).
- `RANGE_TOO_LARGE`: a range is too large to build (context keys `from` and `to`).
- `PAD_SIZE_TOO_LARGE`: a pad size is too large to build (context key `size`).
- `NULL_SORT_KEY`: a sort key callback in `sortedBy` returned null, or `sortKeys()` or
  `sortKeys(direction)` met a null key (`sortKeys(Comparator)` leaves null keys to the
  comparator) (context key `index`).
- `NULL_FLAT_MAP_RESULT`: a flat-map callback returned null (context key `index`).
- `NULL_CALLBACK_RESULT`: a callback or hook returned null, such as the mapper of `mapWithKeys`
  (context keys `member` and `argument`).
- `GROUP_COUNT_TOO_SMALL`: a group count is below 1 (context key `groups`).
- `STEP_TOO_SMALL`: a step is below 1 (context key `step`).
- `COUNT_TOO_SMALL`: a count of `take`, `takeLast` or `skip` is below 0 (context key `count`).
- `SIZE_TOO_SMALL`: a size is below 1 (context key `size`).
- `SUM_OVERFLOW`: the exact total of a `sum` does not fit a `long`.
- `SCALE_TOO_SMALL`: a scale of `percentage`, `percentageDecimal` or `sumDecimal` is below 0 (context key `scale`).
- `PATH_VALUE_TYPE_MISMATCH`: a value at a path is not the type `getAs` expects (context keys
  `member`, `expected` and `actual`).
- `EMPTY_PATH`: the segment list passed to `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or
  `Arr.dataForget` is empty (context key `member`).
- `PATH_MALFORMED`: a path is empty or has an empty segment (context keys `member` and
  `position`, the segment index).
- `PATH_SET_CONFLICT`: a write meets a scalar or a stored `null` before its last segment, or a list
  index is above the size or not an index (context keys `member`, `position` and `actual`, the
  class name of the value found).
- `PATH_KEY_NOT_SEGMENT`: `Arr.dot` or `Arr.undot` meets a map key that is null, not a String, empty or holds a dot (context keys
  `member` and `depth`, the nesting level).
- `PATH_CYCLE`: `Arr.dot` finds a cycle in the tree (context keys `member` and `depth`).
- `SOURCE_CLOSE_FAILED`: a source that a lazy chain owns fails to close with a checked exception
  (kind `ENVIRONMENT`; no context keys, the checked exception is the cause).
- `SIZE_MISMATCH`: `combine` got a values list whose size differs from the key list (context keys
  `keyCount` and `valueCount`).
- `PRODUCT_TOO_LARGE`: `crossJoin` would produce more rows than a list can hold (context key
  `sizes`, the size of every input list, this list first).

Every `Arr` error carries only the member name, positions or depths and class names. It never
carries a key, path text or a value.

```java
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");
try {
    names.sole(n -> n.startsWith("A"));
} catch (DiwanCollectionsException e) {
    System.out.println(e.getMessage());
}
```

## Subclass hooks

`AbstractEnumerableList` has two protected hooks. Both have defaults, so a subclass that overrides
neither behaves as a plain list.

- `newList(List<T>)` builds the result of an operation that keeps elements of the list, such as
  `sortedBy`, `unique`, `filter` and `reverse`. Return a read-only list with exactly those elements.
- `sameness(Object)` returns the key that decides whether two elements count as the same, for
  `unique`, `duplicates`, `diff` and `intersection`. It must be a pure function of the element.

```java
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;

public final class Words extends AbstractEnumerableList<String> {

    private final List<String> words;

    public Words(List<String> words) {
        this.words = new ArrayList<>(words);
    }

    @Override
    public String get(int index) {
        return words.get(index);
    }

    @Override
    public int size() {
        return words.size();
    }

    @Override
    protected EnumerableList<String> newList(List<String> elements) {
        return new Words(elements);
    }

    @Override
    protected Object sameness(Object element) {
        return element instanceof String ? ((String) element).toLowerCase(Locale.ROOT) : element;
    }
}
```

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

## AI agents

The [`ai/`](ai/README.md) folder has an `AGENTS.md` rules file and one skill per task (usage,
reporting an issue). Copy them into your project so an agent writes correct Diwan Collections
code.

## License

MIT. See [LICENSE](LICENSE).
