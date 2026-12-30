# 开发前功能查重

| 需求 | 已有入口 |
| --- | --- |
| 类型、Meta、NBT、实体继承关系及白名单 | [原生匹配与 TypeSet](../features/MATCHING.md) |
| 超出 long 的整数、十进制除法和舍入 | [IBigInteger 与 IBigDecimal](../features/MATH.md) |

[开发流程](PLAN.md) · [开发规范](DEVELOPMENT.md)

先按场景检查下面的清单，再查 [ZenPlus Wiki](../README.md)。已有方法可直接使用时记录用法，只有存在明确语义缺口时才新增实现。核对目标类型、参数、返回类型和是否原地修改。例如已有数组排序与返回新集合的 sortedBy 语义不同。

## 运行环境

|组件和文件 ID|已覆盖的能力|
|---|---|
|CraftTweaker 4.1.20.719 / 10643434|ZenTokener、递归下降解析、ParsedExpression、ZenType、作用域、字节码和错误位置。val/var、if、循环、三元、instanceof、匿名函数、Java 函数式接口、zenClass、构造器、强类型数组/List/Map、import、Bracket Handler、isNull。#priority、#loader、#modloaded、运行端约束、profile。|
|ZenUtils 1.29.2 / 10640592|安全成员 ?.、合并 ??、空值赋值 ?=、反引号模板、typeof、Java 原生类和部分泛型适配。数组排序，List 增删、查找、clone、reverse、swap、sort，Map remove/clear。日志过滤、脚本位置、错误策略、重载、Timer、Catenation、DelayManager。|

## RoidTweaker 工具参考

RoidTweaker 1.3.4，CurseForge 项目 1281678，文件 9224308。仅作为避免重复开发的清单。Gradle 和 smoke 无需下载、安装或检测它。以下按该版本 JAR 的类和已有静态调查整理。Java 类名供定位，具体脚本名称和可见性需核对 ZenMethod、ZenExpansion 和对应版本文档。

|领域|实现线索|已有功能|
|---|---|---|
|数学|CTMath|三角函数、对数、平均值、clamp|
|随机|CTMath、IRandomExpansion|种子随机、随机数扩展|
|数组|ArrayUtil|排序、反转、填充、部分 IData 合并和截取|
|数据|DataUtil、IDataExpansion|JSON、SNBT、数据读写和 IData 扩展|
|文本|RegexMatcher、IMutableString|正则匹配、可变字符串|
|时间|DateUtil|日期和时间工具|
|配置|IConfigFile|Forge 配置文件操作|
|游戏集成|IPlayerExpansion、IWorldExpansion、IItemStackExpansion 等|玩家、世界、物品以及特定模组的扩展，暂缓此方向|

新增或修订条目时记录版本、功能和证据来源。需要针对特定模组兼容问题排查时再单独复现。
