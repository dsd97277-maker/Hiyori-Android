# 财经课表 Android 原生应用

Kotlin + Jetpack Compose，原生 Android Activity，不使用 WebView。课程数据通过 SharedPreferences 中的 JSON 持久化在本机。

## 当前实现
- 日系奶油白/鼠尾草绿界面
- 周次切换、星期切换、课程卡片
- 添加/删除课程
- 每周/单周/双周和周次范围
- 通过 Android 系统文件选择器导入 CSV / JSON
- 离线查看，本地保存

CSV 表头：课程名称,星期,开始节次,结束节次,教室,教师,开始周,结束周,单双周

JSON 为对象数组，字段：name,teacher,room,day,start,end,from,to,parity。

说明：各高校教务系统实现不同。当前版本采用用户从教务系统导出文件后导入的方式，不自动收集教务账号或绕过验证码。自动网页解析、图片 OCR、考试提醒、备份导出尚未实现。
