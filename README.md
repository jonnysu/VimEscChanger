idea 插件：使用 IdeaVim 时按下 ESC 自动切换到英文输入法；并在弹窗（如 Ctrl+F12 文件结构）中支持用 j/k 上下导航候选项，而不是触发搜索。

## 功能

1. **ESC 切英文**：按 ESC（Vim 退出插入模式）时自动把 Windows 输入法切到英文。
2. **弹窗 j/k 导航**：在结构弹窗等 JBPopup 中按 `j` 向下、`k` 向上移动选中项，替代默认的"字母即搜索"行为；无修饰键时才生效，不影响编辑器里正常输入 j/k 或 IdeaVim 普通模式命令。

设置里 `Settings > Tools > vimEscChanger` 中 "Use j/k to navigate popups (instead of search)" 可开关第二个功能（默认开启）。

## 构建

需要 JAVA_HOME 指向 JDK 17，然后：

```
./gradlew build
```

产物在 `build/distributions/vimEscChanger-1.0.0.zip`，通过 `Settings > Plugins > Install Plugin from Disk` 安装。
