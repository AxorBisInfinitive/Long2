# Long2

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
![Java 25](https://img.shields.io/badge/Java-25-orange?logo=openjdk&logoColor=white)

**Long2** 是一个 **Java** 库，提供定宽整数与二进制浮点数值类型。

## 快速开始

```java
import love.crysh.long2.integrals.Int256;
import love.crysh.long2.util.operations.Long2Math;

Int256 a = Int256.of(1234);
Int256 b = Int256.of(5678);
Int256 result = a.multiply(b);
Int256 max = Long2Math.max(a, b);
```

更多请见 [用法示例](docs/example.md)。

## 功能

基于软件实现数值类型，包括不可变的 [Integral](src/main/java/love/crysh/long2/util/interfaces/Integral.java) 与 [ImmutableBinary](src/main/java/love/crysh/long2/util/interfaces/ImmutableBinary.java)，以及支持可变操作的 [MutableBinary](src/main/java/love/crysh/long2/util/interfaces/MutableBinary.java)。

实现类实现了这些接口，详见：

- [Int128](src/main/java/love/crysh/long2/integrals/Int128.java) / [Int256](src/main/java/love/crysh/long2/integrals/Int256.java) / [Int512](src/main/java/love/crysh/long2/integrals/Int512.java) / [Int1024](src/main/java/love/crysh/long2/integrals/Int1024.java)
- [Binary256](src/main/java/love/crysh/long2/binaries/binary256/Binary256.java) / [Binary640](src/main/java/love/crysh/long2/binaries/binary640/Binary640.java) / [Binary1280](src/main/java/love/crysh/long2/binaries/binary1280/Binary1280.java)
- [MutableBinary1280](src/main/java/love/crysh/long2/binaries/binary1280/MutableBinary1280.java)

**其他功能**：

- [Long2Math](src/main/java/love/crysh/long2/util/operations/Long2Math.java): 提供了具有多个重载的数学包装方法。
- [Long2Random](src/main/java/love/crysh/long2/util/operations/Long2Random.java): 提供了 `Binary` 数值或二进制位的伪随机数生成器。

## 测试

关于 Annotation Processor，请见 [Annotation Processor 使用说明](docs/ap.md)。

```bash
mvn -f ap/pom.xml install
mvn test
mvn -Pnumeric-text test
mvn -Pnumeric-text-extreme '-DargLine=-Xmx2g' test
```

## 作为依赖

主库及 Annotation Processor 已从 v0.2.2 起发布到 Maven Central。

```xml
<dependency>
    <groupId>love.crysh.long2</groupId>
    <artifactId>Long2</artifactId>
    <version>0.2.3</version>
</dependency>
```
