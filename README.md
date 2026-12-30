# 考勤打卡（单机版）Android APP

基于 **Kotlin + Jetpack Compose + Material Design 3 + Room + DataStore + Jetpack Glance** 构建的纯单机离线安卓考勤打卡应用。

## 核心模块

1. **打卡（`ClockInScreen`）**：实时等宽电子时钟、脉冲圆形主按钮、早退防误触弹窗、自动识别加班时段与预估加班费、快捷补录入口。
2. **考勤（`AttendanceScreen`）**：按月查看本地打卡流水、4 项核心 KPI（出勤 / 加班 / 异常 / 累计加班费）、状态筛选芯片、漏卡/迟到一键手动补录与修正。
3. **日历（`CalendarScreen`）**：月视图色点出勤总览、点选日期联动展示当日精确打卡时间与加班费估算。
4. **统计与薪资估算（`StatsScreen`）**：月度 / 季度 / 年度三维度切换、薪资与加班费估算卡片（底薪 + 平日 1.5x / 周末 2.0x / 节假日 3.0x + 补贴，支持隐私隐藏金额）、出勤率环形图、带 8h 标准线的工时柱状图。
5. **其他与设置（`OtherScreen`）**：薪资算薪规则、上下班班次配置、本地定时闹钟提醒、Excel/CSV 报表导出、JSON 本地备份恢复、深/浅色主题切换、一键填充本月演示数据。
6. **Android 桌面一键打卡小组件（Jetpack Glance）**：
   - **4×2 全功能卡**（`ClockInWidget4x2`）：上下班状态 + 本月加班费 + 免开 APP 一键打卡
   - **2×1 极简胶囊**（`ClockInWidget2x1`）：超省空间单行一键打卡
   - **2×2 方形磁贴**（`ClockInWidget2x2`）：大字号实时极速打卡

## 云端自动编译与发布（GitHub Actions & Releases）

项目已内置 `.github/workflows/android-build.yml` 云端 CI/CD 流程：
- 每次推送到 `main` 分支、推送 `v*` 标签或手动触发工作流，GitHub Actions 会自动使用 **JDK 17 + Gradle 8.7** 执行单元测试并打包 **Debug APK**。
- 构建完成后会自动发布（或更新）对应的 **GitHub Release**，可直接在仓库 **Releases** 页面一键下载 `Clockin-v<version>-debug.apk` 安装到安卓手机，也可在 **Actions → Artifacts** 中下载。

## 本地构建与运行

> 要求：Android Studio Ladybug (2024.2+) 或已安装 **JDK 17** 与 **Android SDK (API 35)**。

1. 使用 **Android Studio** 直接打开目录 `d:\Antigravity\Clockin`，等待 Gradle 自动同步依赖。
2. 连接安卓真机（Android 8.0 / API 26 及以上）或启动模拟器，点击 **Run (`app`)** 即可安装运行。
3. 首次体验可进入底部 **「其他」→「填充本月演示数据」** 快速预览日历、统计与薪资估算效果，点击 **「Android 桌面一键打卡小组件」** 可直接固定小组件到手机主屏。
