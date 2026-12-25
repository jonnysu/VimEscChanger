idea 插件：使用 IdeaVim 时按下 ESC 自动切换到英文输入法；并在弹窗（如 Ctrl+F12 文件结构）中支持用 j/k 上下导航候选项，而不是触发搜索。

## 功能

1. **ESC 切英文**：按 ESC（Vim 退出插入模式）时自动把 Windows 输入法切到英文。
2. **弹窗 j/k 导航**：在结构弹窗等 JBPopup 中按 `j` 向下、`k` 向上移动选中项，替代默认的"字母即搜索"行为；无修饰键时才生效，不影响编辑器里正常输入 j/k 或 IdeaVim 普通模式命令。
3. **中英文光标颜色**：英文绿、中文红、关闭灰。后台每 100ms 轮询 OS 输入法状态，按 Shift / Ctrl+Space 切换后颜色立即变化，不必等到敲字符；ESC 切英文时立即刷新。
4. **ESC 不关闭 Git 比较页**：在 Git diff / Compare 标签页按下 ESC 不会退出该页面（仍可正常退出 Vim 插入模式并切换输入法）。

设置里 `Settings > Tools > vimEscChanger` 中 "Use j/k to navigate popups (instead of search)"、"Tint caret by current input method" 和 "Keep diff/compare editor open on ESC" 分别控制弹窗导航、光标颜色和比较页 ESC 行为（默认开启）。

> 兼容性说明：
> - IME 状态读取与 ESC 切换都基于**当前焦点组件所在窗口**的 HWND，而非 `GetForegroundWindow()`。这修复了 Android Studio 中前台窗口可能是工具窗口/模拟器导致的状态读错、ESC 切不动的问题（IDEA 中两者一致，故表现正常）。
> - 光标着色保留 IdeaVim 的 caret shape（normal 模式为方块），只改颜色，避免 j/k 移动后光标被变成竖线（误像 insert 模式）。
> - 微软拼音是 TSF 输入法，IMM 兼容层读回的状态可能失真。若颜色仍不随切换变化，开启 "Enable debug logging" 后查看 idea.log 中的 `readState: conv=... open=...` 与 `IME poll -> ...`，把值发来以便调整读取逻辑。

## 构建

需要 JAVA_HOME 指向 JDK 17，然后：

```
./gradlew build
```

产物在 `build/distributions/vimEscChanger-1.0.0.zip`，通过 `Settings > Plugins > Install Plugin from Disk` 安装。
