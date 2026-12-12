# 用法示例

本文档记载一些实现类的示例用法。

## MutableBinary1280.fmaAssign

```java
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

MutableBinary1280 a = MutableBinary1280.of(2L);
MutableBinary1280 b = MutableBinary1280.of(3L);
MutableBinary1280 c = MutableBinary1280.of(4L);

a.fmaAssign(b, c); // a =  2 * 3 + 4 = 10
```

`fmaAssign(b, c)` 会将 `this * b + c` 的结果写入 `this`。
