# Lazy views (LazyEnumerable)

Read this when the task names `lazy()`, `LazyEnumerable`, `eager()`, `keepOpen()`, a database
cursor, a very large or slow source, or `SOURCE_CLOSE_FAILED`.

## Contents

- Steps
- The real API
- Example
- Re-reading
- Closing rules
- New steps and terminals: read rules
- The last elements
- Throwable ends the pass
- Not thread safe
- Error codes
- Pitfalls

## Steps

1. Decide if you need a lazy view. Use one when the source is large, slow or endless, or when it
   is a cursor you must close, and you want only a few items (`take`, `findFirst`, `isEmpty`).
   Do not use one for a small list you read fully: `EnumerableList` is simpler.
2. Enter with `lazy()` on any `Enumerable`, or with a factory (below). Nothing is read yet.
3. Add steps. Each step returns a new `LazyEnumerable` and reads nothing.
4. End with a terminal call (`eager()`, `toList()`, `findFirst()`, a loop and so on). The source
   is read only now.
5. Close the source by the closing rules below.

## The real API

```java
// org.aristonis.diwan.collection.LazyEnumerable<T> extends Enumerable<T>
static <T> LazyEnumerable<T> from(Iterable<? extends T> source)
static LazyEnumerable<Integer> range(int from, int to)                 // both ends included
static <T> LazyEnumerable<T> times(int count, IntFunction<? extends T> factory) // positions 1..count
static <T> LazyEnumerable<T> empty()

// Enumerable<T>: default LazyEnumerable<T> lazy()   (reads nothing)

// the steps (each returns LazyEnumerable): the 13 below, the where filters, then zip, zipAll,
// chunk, sliding, chunkWhile, chunkBy
filter(Predicate)  reject(Predicate)  map(Function)  flatMap(Function)
tapEach(Consumer)  concat(Iterable)   take(int)      takeLast(int)      skip(int)
takeWhile(Predicate)  takeUntil(Predicate)  skipWhile(Predicate)  skipUntil(Predicate)
// where filters, the same rules as on EnumerableList
where(Function key, Object value)   whereNull(Function key)   whereNotNull()   whereNotNull(Function key)
whereIn(Function key, Collection<?> values)   whereNotIn(Function key, Collection<?> values)
whereBetween(Function key, C from, C to)   whereNotBetween(Function key, C from, C to)
<R> LazyEnumerable<R> whereInstanceOf(Class<R> type)   whereInstanceOf(Class<?>... types)
<U, R> LazyEnumerable<R> zip(Iterable<? extends U> other,
        BiFunction<? super T, ? super U, ? extends R> combiner)      // stops at the shorter side
<U, R> LazyEnumerable<R> zipAll(Iterable<? extends U> other,
        BiFunction<? super T, ? super U, ? extends R> combiner)      // pads the short side with null
LazyEnumerable<EnumerableList<T>> chunk(int size)
LazyEnumerable<EnumerableList<T>> sliding(int size)                  // step 1
LazyEnumerable<EnumerableList<T>> sliding(int size, int step)
LazyEnumerable<EnumerableList<T>> chunkWhile(BiPredicate<? super T, ? super List<T>> test)
LazyEnumerable<EnumerableList<T>> chunkBy(Function<? super T, ?> key)

LazyEnumerable<T> keepOpen()
EnumerableList<T> eager()      // one pass to the end, read-only list, keeps null
// terminals: toList, toSet, toMap, groupBy, count, isEmpty, stream, iterator, and the ones below

// early-stop terminals (stop at the decisive element, close the source once)
Optional<T> findFirst()                      Optional<T> findFirst(Predicate<? super T> test)
T firstOrFail()                              T firstOrFail(Predicate<? super T> test)
T sole()                                     T sole(Predicate<? super T> test)
boolean containsWhere(Predicate<? super T> test)
boolean every(Predicate<? super T> test)
OptionalLong search(Predicate<? super T> test)

// one-pass terminals (read to the end, close the source once)
long sum(ToLongFunction<? super T>)          double sumDouble(ToDoubleFunction<? super T>)
BigDecimal sumDecimal(Function<? super T, ? extends BigDecimal> value, int scale)
BigDecimal sumDecimal(Function<? super T, ? extends BigDecimal> value, int scale, RoundingMode mode)
OptionalDouble avg(ToDoubleFunction<? super T>)
<K extends Comparable<? super K>> Optional<K> min(Function<? super T, ? extends K> key)
<K extends Comparable<? super K>> Optional<K> max(Function<? super T, ? extends K> key)
<R> R reduce(R initial, BiFunction<? super R, ? super T, ? extends R> step)
String implode(CharSequence glue)
String implode(Function<? super T, ? extends CharSequence> text, CharSequence glue)
String join(CharSequence glue, CharSequence finalGlue)
```

`times` is 1-based: `times(3, i -> i * 10)` gives 10, 20, 30. A count below 1 gives an empty
view. `from` returns its argument as is when it already is a `LazyEnumerable`.

## Example

```java
import org.aristonis.diwan.collection.LazyEnumerable;
import java.util.List;

List<Integer> firstThree = LazyEnumerable.range(1, 1_000_000)
        .filter(n -> n % 2 == 0)
        .map(n -> n * 10)
        .take(3)
        .toList();                       // [20, 40, 60]; reads only the numbers it needs
```

A source that is `AutoCloseable` (a cursor wrapper that is also an `Iterable`):

```java
try (CursorRows rows = openRows()) {     // your Iterable + AutoCloseable
    var names = rows.lazy().map(Row::name).take(10).eager();   // closed once the pass ends
}
```

Kotlin: `list.filter { }` stays eager on a list. Write `list.lazy().filter { }.take(2)` for the
lazy view. On a lazy view, `a.lazy().zip(b) { x, y -> ... }` binds to the Diwan member, which
stops at the shorter side like Kotlin's own `zip`. `sum`, `min`, `max` and `reduce`
share names with Kotlin but take a different number of arguments: `view.sum()`, `view.min()`,
`view.max()` and `view.reduce { a, b -> }` stay Kotlin's; `view.sum { }`, `view.min { }`,
`view.max { }` and `view.reduce(initial) { }` are the Diwan members. `first`, `contains(Object)`,
`chunked` and `windowed` stay Kotlin's.

## Re-reading

A view is as re-iterable as its source. Each `iterator()` call starts a new pass over the
source, and two passes are independent. A one-shot source fails on its second pass as it would
in a plain loop.

## Closing rules

- When the source is an `AutoCloseable`, the pass closes it once, when the pass ends: at the end
  of the items, at an early stop (`take`, `takeWhile`, `takeUntil`), and when the source or a
  callback throws.
- `findFirst()`, `firstOrFail()`, `sole()` (each with or without a test), `containsWhere`,
  `every`, `search` and `isEmpty()` stop at the decisive item and close the source once. With no
  decisive item they read to the end, so an endless source never returns.
- `sum`, `sumDouble`, `sumDecimal`, `avg`, `min`, `max`, `reduce`, `implode` and `join` read one
  pass to the end and close the source once. A close failure in the middle does not stop the
  pass; it surfaces at the end.
- A coded error (`ITEM_NOT_FOUND`, `MULTIPLE_ITEMS_FOUND`, `SUM_OVERFLOW`) wins: a close failure
  is added to it as suppressed. `keepOpen()` turns the close off for all of these.
- `take(0)` never opens the source.
- A loop you leave with `break` before the pass ends does not close the source. Put the
  iteration in try-with-resources on the source and build the chain with `keepOpen()` inside the
  try block, so one owner closes the source (otherwise the chain and the try close it twice), or
  read with `toList()` or `eager()`.
- A failure thrown by a stream lambda (`map`, `forEach`) does not pass through the chain: close
  the stream with try-with-resources.
- `stream()` opens the pass at the terminal call. Closing the stream ends the pass and closes
  the source. A short-circuit call on a stream you never close leaves the source open: use
  try-with-resources on the stream.
- `keepOpen()` turns the auto-close off for the chain. You then close the source yourself after
  the last pass.
- Only the source of the chain is closed. An `AutoCloseable` given to `concat` or returned by
  the `flatMap` mapper is not closed by the chain (an inner `LazyEnumerable` ends with the outer
  pass).
- The source closes when the last needed item is pulled, so the n-th item of `take(n)` reaches
  you after the close. An element must not be a live view over the source (a row object that
  reads from an open cursor): copy what you need inside a `map` step.

## New steps and terminals: read rules

- `zip(other, combiner)` ends when either side is used up, so one side may be endless.
  `zipAll(other, combiner)` runs until both sides are used up and gives the combiner a `null` for the
  shorter side. Building either reads nothing; `other` is opened at the first pull, read once per
  pass and not closed by the chain. Do not zip two passes of one closeable source (the first pass
  to end closes it): use `sliding(2)` for neighbours, or `keepOpen()`.
- `chunk(size)`, `sliding(size)` and `sliding(size, step)` throw
  `DiwanCollectionsSizeTooSmallException` (code `SIZE_TOO_SMALL`) when the step is built if the
  size is below 1. `sliding(size, step)` throws `DiwanCollectionsStepTooSmallException` (code
  `STEP_TOO_SMALL`) when the step is built if the step is below 1. `chunk(5).take(3)` pulls 15
  items. Each window is a copy.
- `chunkWhile(test)`: the test gets the next item and the run so far (a live view; do not keep
  it) and returns true to keep the item in the run. An always-true test on an endless source
  never gives a run.
- `chunkBy(key)`: a run holds adjacent items whose keys are equal by `equals` (two `null` keys
  are equal); each key is compared with the previous item's key. The key function is called once
  per element per pass, the step reads one item ahead, and every pass keeps its own state.
- `findFirst(test)` and `firstOrFail(test)` return a matching `null` as empty and as `null`
  (the `Optional` form cannot hold `null`).
- `sole()` and `sole(test)` stop at the second match, so the count in
  `DiwanCollectionsMultipleItemsFoundException` is 2.
- `search(test)` gives the position in the view after earlier steps, from 0, as an
  `OptionalLong`. Use `isPresent()`, `orElse(long)` or `getAsLong()` only.
- `min(key)` and `max(key)` return the key value, skip null keys, and give the first of equal
  keys. `sum` is exact and throws `SUM_OVERFLOW` when the total leaves the long range.

## The last elements

`takeLast(n)` reads the whole source before the first item is given. A database source pulls every
row, and an endless source never returns. A count below 0 in `take`, `takeLast` or `skip` throws
`COUNT_TOO_SMALL` when the step is built.

## Throwable ends the pass

A `Throwable` (an `Error` too) from a callback or the source ends the pass: the source is
closed and the exception is rethrown. Catching it and calling the same iterator again gives
`hasNext() == false` and a shortened sequence. Catch-and-continue is not supported; start a new
pass instead.

## Not thread safe

A view, its chain and its iterators must not be shared between threads.

## Error codes

| Code | Thrown when | Context keys |
|---|---|---|
| `SOURCE_CLOSE_FAILED` | `close()` of the source throws a checked exception; the exception is `DiwanCollectionsSourceCloseFailedException` and keeps it as its cause | none |

An unchecked exception or an `Error` from `close()` passes unchanged. When another `Throwable`
is already in flight, the close failure is added to it as suppressed.

## Pitfalls

- Never call `filter`, `map` or `take` on a plain `Enumerable` or `EnumerableList` and expect
  laziness: they are eager. Call `lazy()` first.
- Never rely on Kotlin `first()`, `any()` or `find { }` on a view to close a cursor: they stop
  early without ending the pass. Use `findFirst()`, `isEmpty()`, `take(n).toList()` or
  try-with-resources.
- Never keep a row or an element that points into an open source past the close.
- Never share a view between threads.
