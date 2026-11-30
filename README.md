# 小勾 Checkly

一款纯本地存储的 Android 待办清单 App，珊瑚橙主题，Material 3 + Jetpack Compose。

数据全部保存在手机本地（Room），不需要账号、不联网同步。

## 功能

- **今天**：今日待办、已逾期、待安排，一眼看清
- **清单**：自建分组，每个清单独立配色，带未完成计数
- **任务**：标题、备注、子任务、优先级（高/中/低）、截止时间、提醒、重复
- **重复任务**：每天 / 工作日 / 每周 / 每月 / 每年，完成后自动生成下一次
- **提醒**：系统精确闹钟（`setAlarmClock`）+ 通知，支持自检
- **日历**：月视图，每天显示任务点，点日期看当天任务
- **番茄钟**：25 分钟圆环倒计时，可关联任务，统计今日番茄
- **习惯打卡**：连续天数 + 最近 7 天格子
- **搜索**：按标题/备注搜索，可按标签叠加筛选
- **标签**：自定义标签，任务可多选

## 技术栈

| 层 | 选型 |
| --- | --- |
| 语言 | Kotlin 2.0 |
| UI | Jetpack Compose + Material 3 |
| 数据库 | Room（本地 SQLite） |
| 提醒 | AlarmManager（setAlarmClock）+ BroadcastReceiver |
| 架构 | 单 Activity + Navigation Compose + 单 ViewModel |
| 最低版本 | Android 8.0（API 26） |

## 项目结构

```
app/src/main/java/com/checkly/
├── ChecklyApp.kt            # Application，提供 Room 单例
├── MainActivity.kt          # 入口，申请通知权限
├── alarm/Reminder.kt        # 闹钟调度 + 通知接收器
├── data/                    # Room 实体、DAO、数据库
├── ui/
│   ├── AppViewModel.kt      # 全部业务数据流与操作
│   ├── ChecklyNav.kt        # 底部导航 + 路由
│   ├── components/          # 任务行、任务编辑器
│   ├── screens/             # 今天/清单/日历/习惯/番茄/我的/搜索
│   └── theme/               # 珊瑚橙主题
└── util/Dates.kt            # 日期格式化与重复规则
```

## 构建

用 Android Studio 直接打开项目即可，或命令行：

```bash
./gradlew :app:assembleDebug
```

需要 JDK 17、Android SDK 35。

### 在 ARM64 Linux 上构建（可选）

如果要在 ARM64 Linux（如手机上的 Ubuntu proot）里构建，Google 的 aapt2 只有 x86_64 版，需要 qemu 转译：

```bash
gradle :app:assembleDebug -Pandroid.aapt2FromMavenOverride=/path/to/aapt2
```

其中 `aapt2` 是一个包装脚本：

```sh
#!/bin/sh
exec qemu-x86_64-static -L /path/to/amd64-root /path/to/build-tools/35.0.0/aapt2 "$@"
```

## License

MIT
