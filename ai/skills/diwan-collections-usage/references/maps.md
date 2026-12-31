# Keyed maps (EnumerableMap)

Read this when the task makes or uses an `EnumerableMap<K, V>` (a read-only `Map`): `of`, `adopt`, `groupBy`, `keyBy`, `countBy`, `filter`, `flip`, `sortKeys`, `mergeWith`, `union`, `only`, `except`.

## Contents

- The real API
- Example
- Errors
- Pitfalls

## The real API

Make and use a keyed map, `EnumerableMap<K, V>` (a read-only `Map`):

- `EnumerableMap.of(map)` (read-only copy, keeps null keys and values and the order of the
  source), `EnumerableMap.adopt(map)` (a read-only view of a map you hand over, with no copy; do
  not change the map afterwards, and use `of` when you keep it) and `EnumerableMap.empty()`.
- `values()` returns an `EnumerableList` snapshot, new on each call.
- On an `EnumerableMap`, a function that takes a key and its value gets the key first, as in
  `Map.forEach`: `(key, value)`.
- Operations, each returning a new `EnumerableMap`: `flip()`, `sortKeys()`, `sortKeys(direction)`
  and `sortKeys(Comparator)` (every key is kept, ties keep this map's order, the comparator decides
  where a null key goes and must be consistent; a null comparator throws `NullPointerException`),
  `mergeWith(other)` (the other map wins on a shared key, its null too), `union(other)` (this map
  wins; a stored `null`, `0`, `""` or `false` stays), `only(keys)` and `except(keys)` (each takes
  an `Iterable` of keys), `mapWithKeys((key, value) -> map)`, `keyBy((key, value) -> newKey)`,
  `countBy((key, value) -> group)` and `groupBy((key, value) -> group)` (a map of
  `EnumerableList`). `mergeWith` and `union` read the other map once, at call time.
- `EnumerableMap<K, V> filter(BiPredicate<? super K, ? super V> test)`: a new read-only map of the
  entries the test accepts, in source order, with the same keys and value objects. Null keys and
  values reach the test, the source is not changed, and a null test throws
  `NullPointerException`.
- The same keyed forms on a list: `flip()` (element to index), `keyBy(key)`, `countBy()`,
  `countBy(key)`, `mapWithKeys(mapper)` and `groupBy(key)`.

## Example

```java
Map<String, Integer> source = new LinkedHashMap<>();   // an ordered source keeps its order
source.put("a", 1);
source.put("b", 2);
source.put("c", 3);
EnumerableMap<String, Integer> scores = EnumerableMap.of(source);
scores.sortKeys();                                  // {a=1, b=2, c=3}
scores.sortKeys(SortDirection.DESC);                // {c=3, b=2, a=1}
scores.only(List.of("a"));                          // {a=1}
scores.except(Set.of("b"));                         // {a=1, c=3}
scores.sortKeys(Comparator.nullsFirst(Comparator.reverseOrder()));  // {c=3, b=2, a=1}, a null key first
scores.mergeWith(Map.of("b", 20, "d", 4));          // {a=1, b=20, c=3, d=4}, the other map wins
scores.union(Map.of("a", 10, "d", 4));              // {a=1, b=2, c=3, d=4}, this map wins
scores.groupBy((key, value) -> value % 2);          // {1=[1, 3], 0=[2]}
scores.keyBy((key, value) -> key + value);          // {a1=1, b2=2, c3=3}
scores.filter((key, value) -> value > 1);           // {b=2, c=3}
```

Kotlin (two-parameter lambdas work and every call resolves to the library):

```kotlin
val m = EnumerableMap.of(linkedMapOf("b" to 2, "a" to 1, "c" to 3))
val flipped = m.flip() // {2=b, 1=a, 3=c}
val sorted = m.sortKeys() // {a=1, b=2, c=3}
val sortedDesc = m.sortKeys(SortDirection.DESC) // {c=3, b=2, a=1}
val picked = m.only(listOf("a")) // {a=1}
val rest = m.except(setOf("b")) // {a=1, c=3}

val n = EnumerableMap.of(linkedMapOf("a" to 1, "b" to 2, "c" to 3))
val rekeyed = n.keyBy { key, value -> key + value } // {a1=1, b2=2, c3=3}
val grouped = n.groupBy { key, value -> value % 2 } // {1=[1, 3], 0=[2]}
val counted = n.countBy { key, value -> value % 2 } // {1=2, 0=1}
val large = n.filter { key, value -> value > 1 } // {b=2, c=3}, an EnumerableMap
val values = n.values // [1, 2, 3], an EnumerableList snapshot
for ((k, v) in n) println("$k=$v") // destructuring over the map works
```

## Errors

| Code | When |
|---|---|
| `NULL_SORT_KEY` | `sortKeys()` or `sortKeys(direction)` meets a null key (`sortKeys(Comparator)` leaves null keys to the comparator) |
| `NULL_CALLBACK_RESULT` | a `mapWithKeys` mapper returns null |

The full table is in SKILL.md.

## Pitfalls

- An `EnumerableMap` is read-only: the change methods throw `UnsupportedOperationException` with
  `read-only`, also through the Kotlin `MutableMap` view. `values()` is a snapshot, not a live
  view. Keys are not coerced: `Integer` 1, `Long` 1 and `"1"` are three keys. `only` and `except`
  take an `Iterable`, not varargs. `sortKeys` on keys of mixed types throws `ClassCastException`,
  and a null key throws `NULL_SORT_KEY` (not with `sortKeys(Comparator)`, where the comparator decides).
  `mergeWith` and `union` return new read-only maps and leave both maps unchanged.
  The result order of `mapWithKeys` follows the `Map` the
  mapper returns.
- Use `mergeWith`, not `Map.merge`, to combine two maps: `Map.merge` is the JDK change method and
  throws `UnsupportedOperationException` on an `EnumerableMap`.
- `union` keeps this map's stored `null`, `0`, `""` and `false`; the other map only adds the keys
  this map lacks. Use `mergeWith` when the other map's values should win.
- Folding many maps with repeated `mergeWith` or `union` copies the whole map on each call. To combine many maps, fill one `LinkedHashMap` and call `EnumerableMap.adopt` once, and do not change that map afterwards.
- `mergeWith` and `union` read the other map once, but not at one instant: a plain map that another thread changes during the call may throw `ConcurrentModificationException`. Lock or copy it first.
