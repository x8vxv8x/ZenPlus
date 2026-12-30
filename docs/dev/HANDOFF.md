# ZenPlus 当前交接

[开发入口](../../README.md) · [路线图](../PLAN.md#路线图) · [开发规范](DEVELOPMENT.md) · [语言 Wiki](../README.md)

## 本轮验收与后续

- 已验收范围涵盖 P0–P3 基础用例、类型筛选与分流，以及 explain 的嵌套短路、计数和同名函数兼容。客户端覆盖到主菜单。
- 待验证项包括复杂嵌套返回、可空装箱、跨作用域共享可变捕获、泛型 Java 接口及跨类型转换的副作用标记。
- 下一步验证 explain 已执行分支的异常传播，补齐 P3 结构收窄、缺失值区分与 probe 的首个失败点。

## 最近报告

构建成功。以下编号对应本机 `build/smoke/<编号>/report.json`。

|组别|编号|核对内容|
|---|---|---|
|正例|0f060af0104048aab96693a65389da16|混合 any、布尔值、空集、重复类型、Map 与 List|
|解析负例|f4a064f493524896bdca2dd95b044e17|badgroup.zs 第 2 行 ZP622|
|类型负例|40cec69d25944331affdc3a524b2d476|badmatching.zs 第 2 行 ZP620|

## 实现位置

- TypeProvider.install 在当前作用域解析一次快照并注册 SymbolType，Aliases 为首个调用方。成员仍由 ZenType 解析。常量、约束和输入版本仅作描述，未接入自动失效。
- TypedExpression 在 CRT Expression 上记录操作、类型、源码位置、操作数和副作用。Power 和更新已接入。遇到 CRT 原生节点（包括转换）保守视为 UNKNOWN，分析时不要重放操作数。
- AccessPath 负责一次更新中的接收者、索引、读取和写回，Update 提供数值校验和运算。绑定仅在当前方法的一次更新中使用，尚未开放脚本路径语法。
- 入口包为 `com.smd.zenplus`。Syntax 在原生 Token 上前瞻，Aliases 使用 EnvironmentScript 和 SymbolType。AccessPath 用 SymbolLocal 缓存接收者、索引和新旧值。
- FunctionMixin 依赖 CRT 719 三参数 parse 的第六次 required 和局部变量表。升级时检查函数名、返回类型、ZenUtils 重叠注入和整套 smoke。
- Inference 负责数值提升及返回类型。Arrow 用 EnvironmentScope 内联集合表达式，块体和保存的闭包走 ParsedExpressionFunction。
- ArrayOperation 和 IZenIterator 处理原有数组操作。CollectionCallMixin 在调用位置绑定其余操作，CollectionCursor 处理运行时分组、排序与归约。Map 同名键读取需保持有效。
- Explain 经 LogicalAccess 读取 CRT 719 的 left/right，按原逻辑短路并记录布尔叶子。Partition 以 Safe.checked 检查每项，按声明顺序分配到具名 List。
- AnyBoolMixin 修复 CRT 719 生成的 AnyBool.hashCode 缺少接收者与返回指令，以及 asBool 错误抛出转换异常。升级时复查 AnyDefinitionBool.getValue 和两处生成方法。
- P3 的安全访问见 Safe，条件和等值匹配见 Branches，提前返回见 ExitIfNull。CRT 719 的动态数值包装类调用 is 时可能将 JVM 描述符 I 当类名加载。AnyBox 只调用一次原生 valueOf，Safe.checked 通过 IAny.getNumberType 区分数值。升级时复查 InitializerMixin、AnyMixin 和 ZenUtils 的空值合并注入。正例见 safe.zs，负例见 exhaustive.zs、badindex.zs。
