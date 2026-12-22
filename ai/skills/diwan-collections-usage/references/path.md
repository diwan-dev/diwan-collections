# Path helpers (Arr)

Read this when the task reads or writes nested maps and lists by dot path, or copies or guards a whole tree: `Arr.get`, `getAs`, `has`, `set`, `forget`, `dot`, `undot`, `dataGet`, `dataSet`, `dataFill`, `dataForget`, `deepCopy`, `deepUnmodifiable` and `EnumerableList.wrap`.

## Contents

- The real API
- Example
- Errors
- Pitfalls

## The real API

`Arr` reads and writes nested maps and lists by dot path. A path like `app.port` walks one segment
at a time: a `Map` is read by the exact `String` key, a `List` by a canonical index (digits only,
no sign, no leading zero, below the size). Nothing else is a node, so a path that reaches an
object, an array or a `Set` is missing. A path is always split on every dot. An empty path or an
empty segment (`a..b`, `.a`, `a.`) throws `PATH_MALFORMED`.

- Read: `Arr.get(root, path, fallback)`, `Arr.getAs(root, path, Type.class)` (an `Optional`),
  `Arr.has(root, path)` and `Arr.has(root, paths)` (true only when every path is present).
  A key that holds a dot cannot be reached with `get` or `has`; use the segment-list form of
  `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or `Arr.dataForget`.
- Write: `Arr.set(root, path, value)` and `Arr.forget(root, path)` return a new read-only map or
  list of the same kind as the root; the input is not changed. Only the nodes on the path are
  copied, so do not change the input afterwards. A caller map stays a map and a caller list stays a
  list. `set` creates missing nodes. A write through a scalar or a stored `null` on the path (also
  `0`, `""` or `false`) throws `PATH_SET_CONFLICT` and changes nothing; a write at the last segment
  still replaces any value. On a list, an index equal to the size appends, and a larger index or a
  non-index segment throws `PATH_SET_CONFLICT`. `forget` on a list removes the element and shifts
  the rest; `forget` on a missing path changes nothing. A node that Arr creates is a list only when
  its keys are `0` to `n-1` in order, otherwise a map.
- Flatten and expand: `Arr.dot(root)` gives one level of dot keys, `Arr.undot(map)` the reverse.
  `dot` throws `PATH_KEY_NOT_SEGMENT` for a key that is null, not a String, empty or holds a dot, and `PATH_CYCLE` for
  a cycle in the tree; it handles deep nesting.
- Wildcard and segment forms: `Arr.dataGet(root, path, fallback)` and
  `Arr.dataSet(root, path, value)` take any node as the root, accept `*` as a segment (every
  element of a map or list) and never try the whole path as one key. `dataGet` with `*` returns a
  new read-only `EnumerableList` with `null` where the rest of the path is missing. Both also take
  a `List<String>` of segments, so a segment may hold a dot; an empty list throws `EMPTY_PATH`.
  A literal key named `*` cannot be named. `dataSet` with a null root starts a new map; a scalar
  root throws `PATH_SET_CONFLICT`.
- Fill and remove: `Arr.dataFill(root, path, value)` writes the value only where the last segment
  is missing; a stored `null`, `0`, `""` and `false` count as present and are kept. A scalar or a
  stored `null` in the way throws `PATH_SET_CONFLICT`. `Arr.dataForget(root, path)` removes the
  value at the last segment; on a list the later elements shift down by one. Both take a
  `List<String>` of segments and accept `*` (every element), and both return a new read-only map or
  list without changing the input. A bare `*` at the end does nothing in `dataFill` and
  `dataForget`. When nothing is filled or removed, the result is the root itself for a node the
  library copied, or a read-only copy for a plain JDK map or list; a `null` root with nothing to write stays `null`.
- `EnumerableList.wrap(value)` gives a one-element list, an empty list for `null`, and holds a
  `List` argument as one element (call `of` to spread it).
- Whole tree: `Arr.deepCopy(map)` and `Arr.deepCopy(list)` return a new changeable tree (every map a `LinkedHashMap`, every list an `ArrayList`); `Arr.deepUnmodifiable(map)` and `Arr.deepUnmodifiable(list)` return a read-only cover over the source and copy nothing, so a later change to the source shows through. A read-only snapshot is `Arr.deepUnmodifiable(Arr.deepCopy(data))`.
- Not offered: reading by getter, by array or by `Set`.

Null versus missing: a stored `null` is a present value. `get` returns it (not the fallback) and
`has` is true. Only a path with no node to read is missing. A fallback is a plain value: a
`Supplier` or Kotlin lambda is returned as it is and never called.

`getAs` throws `PATH_VALUE_TYPE_MISMATCH` (context `member`, `expected`, `actual`) when the value is
of another type; a missing path or a stored `null` gives an empty `Optional`.

## Example

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.path.Arr;

Map<String, Object> config = Map.of(
        "app", Map.of("name", "Diwan", "port", 8080),
        "tags", List.of("a", "b"));
Arr.get(config, "app.name", null);                  // Diwan
Arr.get(config, "app.host", "localhost");           // localhost
Arr.getAs(config, "app.port", Integer.class);       // Optional[8080]
Arr.has(config, List.of("app.name", "tags.0"));     // true
EnumerableMap<String, Object> updated = Arr.set(config, "app.port", 9090);
Arr.get(config, "app.port", null);                  // 8080, the input is unchanged
Arr.dataGet(users, "*.name", null);                 // [Ada, Grace]
```

Whole tree, with `config` from the example above:

```java
Map<String, Object> draft = Arr.deepCopy(config);     // changeable at every level
draft.put("title", "Edited");
Map<String, Object> snapshot = Arr.deepUnmodifiable(Arr.deepCopy(config));  // read-only
snapshot.put("title", "Edited");                      // throws UnsupportedOperationException
```

Kotlin (`get` returns `Any?`; pass the boxed class to `getAs`; do not pass a bare `null` as the
path of `dataGet`, which is ambiguous, pass a typed path):

```kotlin
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.path.Arr

val name = Arr.get(config, "app.name", null)                          // Diwan
val port = Arr.getAs(config, "app.port", Int::class.javaObjectType)   // Optional[8080]
val ok = Arr.has(config, listOf("app.name", "tags.0"))                // true
val updated = Arr.set(config, "app.port", 9090)
val names = Arr.dataGet(users, "*.name", null)                        // [Ada, Grace]
val one = EnumerableList.wrap(listOf("x"))                            // [[x]]
```

## Errors

| Code | When |
|---|---|
| `PATH_MALFORMED` | an `Arr` path is empty or has an empty segment |
| `EMPTY_PATH` | a segment-list form gets an empty list |
| `PATH_SET_CONFLICT` | a write meets a scalar or a stored `null` before its last segment, or a list index above the size or not an index |
| `PATH_VALUE_TYPE_MISMATCH` | `getAs` finds a value of another type |
| `PATH_KEY_NOT_SEGMENT` | `dot` or `undot` meets a map key that is null, not a String, empty or holds a dot |
| `PATH_CYCLE` | `dot` finds a cycle in the tree |

The full table, with context keys, is in SKILL.md.

## Pitfalls

- Paths: a stored `null` is present (`get` returns `null`, `has` is true); only a node that cannot
  be read is missing. `set`, `forget`, `dataSet`, `dataFill` and `dataForget` never change the
  input but share its untouched branches, so do not change the input afterwards. `getAs` with the wrong type throws
  `PATH_VALUE_TYPE_MISMATCH`; an empty path or empty segment throws `PATH_MALFORMED`; an empty
  segment list throws `EMPTY_PATH`; a write through a scalar or stored `null` throws
  `PATH_SET_CONFLICT`.
- Whole tree: `deepCopy` and `deepUnmodifiable` throw only `NullPointerException` for a null root. `Set`s
  and arrays inside the tree are neither copied nor guarded, so they stay changeable. Keys are the
  same objects and are not guarded either.
- `deepUnmodifiable` copies nothing: do not change the source afterwards. Take a `deepCopy` first
  when the snapshot must not follow later changes.
- `EnumerableMap.of` and `EnumerableList.of` copy one level only; use `deepCopy` for nested maps and lists.
- Nested reads of a cover give equal covers, not the same instance: compare them with `equals`, not `==`.
