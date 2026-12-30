# 项目结构

[返回索引](../README.md) · [构建和回归测试](DEVELOPMENT.md)

在 Minecraft 1.12.2 的 CraftTweaker 4.1.20.719、ZenUtils 1.29.2、MixinBooter 11.18 环境开发。参见[开发计划](PLAN.md)。

## 正式代码

Java 源码位于 [com.smd.zenplus](../../src/main/java/com/smd/zenplus)。按修改目的选择入口。

| 修改内容 | 位置 |
| --- | --- |
| 模组初始化 | `ZenPlus.java` |
| 语法、类型推断和表达式编译 | `compiler/` |
| 编译器注入点与访问器 | `mixin/` 和 [Mixin 配置](../../src/main/resources/mixins.zenplus.json) |
| 原生类型键 | `matching/TypeKeys.java` |
| 物品、方块、实体的脚本扩展 | `zenscript/vanilla/` |
| 批量匹配集合 | `zenscript/collection/TypeSet.java` |
| 大整数和小数包装 | `zenscript/math/` |

## 测试与文档

- [测试模组](../../src/smoke/java)提供客户端探针，仅在冒烟测试时加载。
- [脚本用例](../../src/test/fixtures)与[预期输出](../../src/test/smoke.psd1)按用例名对应。
- 已实现的功能按主题写入 `docs/features/`，并在[索引](../README.md)添加链接。设计与维护记录放在 `docs/dev/`。
