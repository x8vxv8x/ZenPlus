# ZenPlus 当前交接

脚本扩展入口见[匹配指南](../features/MATCHING.md)和[数学指南](../features/MATH.md)。`matching/TypeKeys` 为 `zenscript/vanilla` 和 `zenscript/collection/TypeSet` 统一提取原生键。`zenscript/math` 保留两个不可变包装类型。测试探针位于 `src/smoke/java`，详见[开发说明](DEVELOPMENT.md)。

[开发入口](../../README.md) · [路线图](PLAN.md#路线图) · [开发规范](DEVELOPMENT.md) · [语言 Wiki](../README.md)

## 本轮验收与后续

- 已验收范围涵盖 P0–P3 基础用例、类型筛选与分流，以及 explain 的嵌套短路、计数和同名函数兼容。客户端覆盖到主菜单。
- 待验证项包括复杂嵌套返回、可空装箱、跨作用域共享可变捕获、泛型 Java 接口及收窄后的闭包捕获。
- 优先核对类型收窄与命名参数的边界。运行时排查先用 ZenUtils 热重载，explain 异常传播与 probe 延后。

## 最近报告

无


## 兼容边界

静态比对 CRT 718 和 719 的 Mixin 目标类，完整整合包仍需隔离运行。NamedCall 使用 readPostfixExpression 中第 4、5 处 readAssignExpression。CRT 升级时核对这两处调用及 PartialStaticGenerated 的形参。Narrow 只为只读局部和函数参数建立分支作用域，不跨语句传播守卫结论。

## 实现位置

- Aliases 直接注册 CRT SymbolType。幂、更新、分流和 explain 直接使用 CRT Expression，访问目标仍由 AccessPath 缓存。
- AccessPath 负责一次更新中的接收者、索引、读取和写回，Update 提供数值校验和运算。绑定仅在当前方法的一次更新中使用，尚未开放脚本路径语法。
- 入口包为 `com.smd.zenplus`。Syntax 在原生 Token 上前瞻，Aliases 使用 EnvironmentScript 和 SymbolType。AccessPath 用 SymbolLocal 缓存接收者、索引和新旧值。
- FunctionMixin 依赖 CRT 719 三参数 parse 的第六次 required 和局部变量表。升级时检查函数名、返回类型、ZenUtils 重叠注入和整套 smoke。
- Inference 负责数值提升及返回类型。Arrow 用 EnvironmentScope 内联集合表达式，块体和保存的闭包走 ParsedExpressionFunction。
- ArrayOperation 和 IZenIterator 处理原有数组操作。CollectionCallMixin 在调用位置绑定其余操作，CollectionCursor 处理运行时分组、排序与归约。Map 同名键读取需保持有效。
- Explain 经 LogicalAccess 读取 CRT 719 的 left/right，按原逻辑短路并记录布尔叶子。Partition 以 Safe.checked 检查每项，按声明顺序分配到具名 List。
- AnyBoolMixin 修复 CRT 719 生成的 AnyBool.hashCode 缺少接收者与返回指令，以及 asBool 错误抛出转换异常。升级时复查 AnyDefinitionBool.getValue 和两处生成方法。
- P3 的安全访问见 Safe，条件和等值匹配见 Branches，提前返回见 ExitIfNull。CRT 719 的动态数值包装类调用 is 时可能将 JVM 描述符 I 当类名加载。AnyBox 只调用一次原生 valueOf，Safe.checked 通过 IAny.getNumberType 区分数值。升级时复查 InitializerMixin、AnyMixin 和 ZenUtils 的空值合并注入。正例见 safe.zs，负例见 exhaustive.zs、badindex.zs。
