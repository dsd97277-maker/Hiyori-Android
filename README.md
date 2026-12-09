# 日和手账 · Hiyori

原生 Android 应用，Kotlin + Jetpack Compose + Room。本地保存数据，无需登录或网络。

## 功能
- 买菜备忘：买菜/生活分类、常用事项快捷添加、完成勾选、分类筛选、删除与清理已完成。
- 家庭记账：收入/支出、分类、金额、日期、备注、月度收入支出结余、今日支出、关键词搜索、类型筛选、删除。
- CSV：通过 Android 系统文件选择器导出账单。
- Room 本地数据库：应用关闭或重启后数据仍保留。

## 构建
GitHub Actions 会在 push 到 main 或手动触发时运行 Android debug 构建。成功后在对应工作流运行页面的 Artifacts 下载 `Hiyori-Android-debug`。

应用包名：`com.hiyori.diary`
最低 Android：8.0（API 26）
