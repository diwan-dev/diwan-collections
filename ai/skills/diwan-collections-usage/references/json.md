# JSON (toJson, toPrettyJson, StrictJsonEncoder)

Read this when the task writes an `EnumerableList` or `EnumerableMap` as JSON text.

## The real API

`EnumerableList` and `EnumerableMap` implement `Jsonable` from diwan-contracts. Each has four
methods that write the collection as JSON text:

## Example

```java
EnumerableList<String> names = EnumerableList.make("Ada", "Grace");
String compact = names.toJson();                     // ["Ada","Grace"]
String indented = names.toPrettyJson();              // one item per line, 2 spaces per level

EnumerableMap<String, Integer> scores = EnumerableMap.of(source);
String text = scores.toJson(new StrictJsonEncoder());   // the encoder you pass, for this call only
String pretty = scores.toPrettyJson(new StrictJsonEncoder());
```

## Rules

- `toJson()` and `toPrettyJson()` use the built-in writer, `StrictJsonEncoder`.
- `toJson(JsonEncoder)` calls `encode` on the encoder you pass; `toPrettyJson(JsonEncoder)` calls
  `encodePretty`. A `null` encoder throws `NullPointerException`.
- `StrictJsonEncoder` is in `org.aristonis.diwan.collection.json`. It is public, final and
  thread-safe, so one shared instance can serve a whole application, and any Diwan package can
  use it, not only collections. `maxDepth()` returns 512.
- Compact text has no whitespace. Pretty text indents by 2 spaces per level, writes `"key": value`,
  puts each item on its own line and writes `[]` and `{}` for empty values. Only the maps, lists
  and `Arrayable` values the writer walks itself are indented. A nested `Jsonable`, such as a
  nested `EnumerableList` or `EnumerableMap`, is inserted as its compact `toJson()` text.
- The value model is closed. Each value is tested in this order, and the first match wins:
  `null`, `Jsonable` (its text is inserted as it is, never parsed again), `Arrayable` (written
  from `toMap()`), `Map` with `String` keys, `List`, then `String`, `Boolean`, `Byte`, `Short`,
  `Integer`, `Long`, `BigInteger`, `BigDecimal`, `Float` and `Double`. Any other type fails with
  `JSON_UNSUPPORTED_TYPE`, so convert it first:

  ```java
  Map<String, Object> row = new LinkedHashMap<>();
  row.put("status", status.name());        // enum to its name
  row.put("due", due.toString());          // date to its text
  String text = EnumerableMap.of(row).toJson();
  ```

- A `Float` stays a `Float`. `NaN` and infinity fail with `JSON_NOT_FINITE`. A map key that is not a
  `String` fails with `JSON_KEY_NOT_STRING`.
- Errors come from diwan-contracts, not `DiwanCollectionsException`: one class per code, all
  extending `DiwanContractsJsonEncodingException` (catch it for every JSON error). The classes are
  `DiwanContractsJsonUnsupportedTypeException`, `DiwanContractsJsonNotFiniteException`,
  `DiwanContractsJsonKeyNotStringException`, `DiwanContractsJsonTooDeepException` and
  `DiwanContractsJsonInvalidTextException` (a lone or reversed surrogate), in package
  `org.aristonis.diwan.contracts.support.exception`. The message names a class or a depth, never a
  value.
- The depth limit is 512 levels. It counts maps, lists and `Arrayable` values, not `Jsonable` text.
  A collection that holds itself fails with `JSON_TOO_DEEP`.
- The text is data, not HTML-safe. It escapes the quote, the backslash and every control character
  below U+0020. It writes `/`, non-ASCII characters, U+2028 and U+2029 as they are, so escape the
  text yourself before you put it in HTML or a script block.
- Only the iterator and for-each are fail-fast. A list made with `adopt` is written through its
  iterator, so a change to its source during the write may throw `ConcurrentModificationException`,
  which passes through unchanged. Use `of` when the source can change while you write.

## Errors

The JSON errors come from diwan-contracts, not from `DiwanCollectionsException`; the codes are `JSON_UNSUPPORTED_TYPE`, `JSON_NOT_FINITE`, `JSON_KEY_NOT_STRING`, `JSON_TOO_DEEP` and `JSON_INVALID_TEXT`. They are not in the SKILL.md table; the classes are listed under Rules above.
