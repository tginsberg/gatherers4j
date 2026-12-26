---
title: "fillForward()"
linkTitle: "fillForward()"
show_in_table: true
category: Sequence Operations
description: Replace each null element with the most recent non-null element before it.

---

### Implementation Notes

Each non-null element passes through unchanged and becomes the value used for any nulls that follow it. Leading nulls,
which have no earlier non-null element, pass through as `null`. Since only leading nulls can remain, a default for them
can be added with `map()` after this gatherer: `.map(e -> e == null ? defaultValue : e)`.

The output always has the same length as the input. This gatherer holds only the most recent non-null element, and it
emits for every element as it arrives, so it works on infinite streams.

For the mirror image, which replaces each null with the next non-null element, see
[`fillBackward()`](/gatherers4j/gatherers/sequence-operations/fillbackward/).

**Signature**

`fillForward()`

### Examples

#### Fill gaps in sensor readings

```java
Stream
    .of(10, null, null, 13, null, 15)
    .gather(Gatherers4j.fillForward())
    .toList();

// [10, 10, 10, 13, 13, 15]
```

#### Leading nulls remain null

```java
Stream
    .of(null, null, 1, null, 2)
    .gather(Gatherers4j.fillForward())
    .toList();

// [null, null, 1, 1, 2]
```

#### Replace leading nulls with a default

```java
Stream
    .of(null, null, 1, null, 2)
    .gather(Gatherers4j.fillForward())
    .map(e -> e == null ? 0 : e)
    .toList();

// [0, 0, 1, 1, 2]
```
