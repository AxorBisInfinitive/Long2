# 用法示例

本文档记载一些实现类的示例用法。

## MutableBinary1280.fmaAssign

```java
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

MutableBinary1280 a = MutableBinary1280.of(2L);
MutableBinary1280 b = MutableBinary1280.of(3L);
MutableBinary1280 c = MutableBinary1280.of(4L);

a.fmaAssign(b, c); // a = 2 * 3 + 4 = 10
```

`fmaAssign(b, c)` 会将 `this * b + c` 的结果写入 `this`。

## MutableBinary1280 和 Binary1280 互操作示例

```java
import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

Binary1280 immutable = Binary1280.of(5L);
MutableBinary1280 mutable = MutableBinary1280.of(3L);

// 输入不变，结果类型由接收者决定
Binary1280 immutableSum = immutable.add(mutable);       // 5 + 3 = 8
MutableBinary1280 mutableSum = mutable.add(immutable);  // 3 + 5 = 8，mutable 自身不变

// 原地运算修改 mutable
mutable.addAssign(immutable); // mutable = 3 + 5 = 8

// 静态函数
Binary1280 fused = Binary1280.fma(immutable, mutable, Binary1280.ONE);
MutableBinary1280 mutableFused =
        MutableBinary1280.fma(immutable, mutable, Binary1280.ONE);
```

## 通过接口保留可变性类别

```java
import love.crysh.long2.util.interfaces.ImmutableBinary;
import love.crysh.long2.util.operations.Long2Math;
import love.crysh.long2.util.interfaces.MutableBinary;
import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

ImmutableBinary<?> immutable = Binary1280.of(5L);
MutableBinary<?> mutable = MutableBinary1280.of(3L);

ImmutableBinary<?> immutableSum = immutable.add(mutable);
MutableBinary<?> mutableSum = mutable.add(immutable);
ImmutableBinary<?> snapshot = mutable.toImmutable();

ImmutableBinary<?> immutableRoot = Long2Math.sqrt(immutable);
MutableBinary<?> mutableRoot = Long2Math.sqrt(mutable);
```

## 生成随机 Binary

```java
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import love.crysh.long2.util.operations.Long2Random;
import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

RandomGenerator source = RandomGeneratorFactory.of("L64X1024MixRandom").create(1234L);
Long2Random random = new Long2Random(source);

Binary1280 sample = random.nextBinary1280();
MutableBinary1280 mutable = random.nextMutableBinary1280();
Binary1280 raw = random.nextRawBinary1280();
```

`nextBinary1280()` 和 `nextMutableBinary1280()` 在 `[0, 1)` 的等距网格上采样，步长为 `2^-1252`。
`nextRawBinary1280()` 则原样使用随机编码，可能产生负数、无穷或 NaN。
