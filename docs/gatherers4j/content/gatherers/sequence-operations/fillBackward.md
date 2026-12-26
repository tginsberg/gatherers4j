---
title: "fillBackward()"
linkTitle: "fillBackward()"
show_in_table: true
category: Sequence Operations
description: Replace each null element with the next non-null element after it.

---

### Implementation Notes

Each null is replaced by the next non-null element after it. Trailing nulls, which have no later non-null element, pass
through as `null`. The output always has the same length as the input.

This gatherer keeps only a count of the nulls it is holding, not the nulls themselves. It emits nothing while nulls
are pending, so a run of nulls is delayed until the next non-null element arrives. On an infinite stream that becomes
all nulls from some point on, nothing more is emitted after that point.

For the mirror image, which replaces each null with the most recent non-null element before it, see
[`fillForward()`](/gatherers4j/gatherers/sequence-operations/fillforward/).

**Signature**

`fillBackward()`

### Examples

#### Fill gaps in sensor readings

```java
Stream
    .of(10, null, null, 13, null, 15)
    .gather(Gatherers4j.fillBackward())
    .toList();

// [10, 13, 13, 13, 15, 15]
```

#### Trailing nulls remain null

```java
Stream
    .of(1, null, 2, null, null)
    .gather(Gatherers4j.fillBackward())
    .toList();

// [1, 2, 2, null, null]
```
