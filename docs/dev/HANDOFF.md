# ZenPlus 当前交接

[开发入口](../../README.md) · [路线图](../PLAN.md#路线图) · [开发规范](DEVELOPMENT.md) · [语言 Wiki](../README.md)

## 本轮验收与后续

- 已验收范围涵盖 P0–P3 基础用例、类型筛选与分流，以及 explain 的嵌套短路、计数和同名函数兼容。客户端覆盖到主菜单。
- 待验证项包括复杂嵌套返回、可空装箱、跨作用域共享可变捕获、泛型 Java 接口及收窄后的闭包捕获。
- 优先核对类型收窄与命名参数的边界。运行时排查先用 ZenUtils 热重载，explain 异常传播与 probe 延后。

## 最近报告

Arthas 读取 CRT 缓存，Armor_traits113 第 1585 行出现 DMUL 紧接 FSTORE，Tool_traits32 止于第 643 行，下一回调第 655 行疑似同因。独立 ASM 分支复现 Frame.merge 越界，添加 D2F 后通过。InitializerMixin 已在基本数值局部变量初始化时按声明类型转换。damage.zs 增加嵌套分支与高度差用例。正例、解析、类型报告依次为 a382bd636a0d430aba5da31bf80e32eb、e9828809d61a4ad9903a87e76f2ae883、2afde278417443729e250c4941d90374。原包需重启验证工具与护甲注册。

JavaLambdaMixin 按 Java 数值接口返回类型绑定未标注的 return，编译后恢复原节点。damage.zs 覆盖 float 回调中 double 乘法及原值返回。回归编号按正例、解析、类型顺序为 3bf90b5d0bb24abf921740ff334ba10a、0ff0235aef9d4dbcaad2dcfafa748dda、052ed9d7f93d4e13aeb986b8ee6a4d9d。GreedyCraft2 的工具脚本 ASM 栈帧异常仍需原包复测。

构建成功。以下编号对应本机 `build/smoke/<编号>/report.json`。

|组别|编号|核对内容|
|---|---|---|
|正例|aff002c81a53493c8788e2ab414ce162|named.zs 的 241:3:749:123、narrow.zs 的物品接口分支|
|解析负例|5421b3a5129741a6828780c559b3119b|旧语法诊断与分组错误|
|类型负例|f2a725e08b11476a85f3cb722df0f050|ZP410 未知、重复、缺少参数及顺序错误|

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
