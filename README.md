# ZenPlus

ZenPlus 是面向 JVM 的渐进式类型脚本语言，简单脚本依靠推断，复杂模块可显式声明类型，动态数据保留 `any`。
兼容 ZenScript 的声明、运算符、Java 互操作和加载流程，支持命令式、函数式和面向对象编程。
优先使用表达式与可组合的标准库，所有 `.zs` 脚本直接可用，暂缓游戏专用 API。

在 Minecraft 1.12.2 中安装 CraftTweaker、ZenUtils、MixinBooter 和 ZenPlus 后即可在现有 `.zs` 脚本中使用。

```zenscript
val values = [1, 2, 3, 4];
val result = values.filter(x => x % 2 == 0).map(x => x ** 2);
print(result.joinToString(", "));
```

[语言 Wiki](docs/README.md) · [路线图与提案](docs/dev/PLAN.md) · [开发规范](docs/dev/DEVELOPMENT.md) · [交接与报告](docs/dev/HANDOFF.md) · [许可证](LICENSE)

## 开发入口

- [ ] 阅读本页、开发规范与交接，检查 `git status` 和最近报告。
- [ ] 核实依赖版本，优先复用已有能力。语法扩展走原生 Token、AST、符号环境和字节码。
- [ ] 补齐正例、负例与旧语法共存用例，覆盖空输入、作用域、求值次数和短路。
- [ ] 构建后串行运行 [smoke.ps1](smoke.ps1)，核对输出、负例行号和主菜单退出。
- [ ] 验收后更新路线图、Wiki 和交接，未验收项留在队列。

## 能力来源查重

先查 [API 清单与版本依据](docs/dev/CAPABILITIES.md)。CRT 提供类型、控制流、Java 接口、预处理和编译环境，ZenUtils 提供空安全、模板、部分泛型适配和集合扩展。RoidTweaker 的数学、随机、时间、正则、数组与 JSON/SNBT 仅供查重。ZenPlus 自有语法和标准库行为见[语言 Wiki](docs/README.md)。

## 路线图摘要

P0–P3 涵盖类型、函数、集合与安全分支。P4–P9 扩展语法、建模、诊断、工程和运行时。P10–P13 探索宿主协议、数据表达式、局部语义和可逆计算。优先级与验收状态统一见[路线图](docs/dev/PLAN.md#路线图)。
