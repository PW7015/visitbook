# 昆电立拜访本

Kotlin + Jetpack Compose + Room | minSdk 29 | targetSdk 36 | 无网络 无广告 不采集定位

## 云端编译 APK（推荐，本机零安装）

1. 注册登录 https://github.com
2. 右上角 + → New repository → 名字随意（如 visitbook）→ 选 Private → Create
3. 仓库页面点 **uploading an existing file** 链接
4. 把本项目文件夹里的**全部内容**拖进去（含 .github 文件夹）
5. 下方 Commit changes 提交
6. 顶部 **Actions** → 左侧「编译APK」→ 右侧 **Run workflow** → 绿色按钮
7. 等 8-15 分钟变绿勾 → 点进该次运行 → 页面底部 **Artifacts** 下载
8. 解压得到 APK，传手机安装

> 若拖拽上传丢失 .github 文件夹，改用 GitHub Desktop 客户端，
> 或在网页 Add file → Create new file，文件名填 `.github/workflows/build.yml`，
> 再把该文件内容粘贴进去。

## 本地编译（需 Android Studio Meerkat 2024.3 或更新）

File → Open → 选本文件夹 → 等 Sync → Build → Build APK(s)

低配电脑请先关插件、限 IDE 内存 1024MB、开 Power Save Mode、不要用模拟器。

## 四个 Tab

- **今日计划**：日期切换、当日待拜访、逾期任务、一键完成拜访、拨号、顺延1天
- **客户档案**：全字段档案 + 门店照片 + 搜索 + 类型/等级/片区筛选
- **拜访台账**：全部历史流水，按客户 + 时间范围筛选
- **设置备份**：通知/闹钟/电池权限引导、vivo 专项、CSV 导出导入、版本

## vivo / OriginOS 必做

1. 设置→电池→后台高耗电→允许本应用
2. 设置→通知与状态栏→应用通知管理→全部开启
3. i管家→应用管理→自启动管理→开启
4. 最近任务→下拉卡片→锁定
5. 设置→电池→更多设置→关闭睡眠模式（可选）

## 数据与备份

- 数据库：`/data/data/com.kundianli.visitbook/databases/visitbook.db`
- 照片：应用私有 `files/pics/`，选图时已复制副本，不依赖相册授权
- CSV 导出含 客户/计划/记录 三段；导入按 id 覆盖更新
- CSV 不含图片本体，换机需另行拷贝 pics 目录

## 修改下拉选项

编辑 `app/src/main/java/com/kundianli/visitbook/data/Dict.kt`，
改完重新上传 GitHub 触发编译即可，无需动其他代码。

## 常见问题

| 现象 | 处理 |
|---|---|
| Actions 红叉 | 点进去看红色步骤日志；下载「编译日志」Artifact |
| 找不到 Actions 标签 | 仓库 Settings→Actions→General→允许所有 actions |
| 缺 gradle-wrapper | 本工作流用官方 Gradle 8.9 直接编译，不需要 wrapper |
| 收不到提醒 | 逐条完成上面 vivo 五项设置 |
| APK 装不上 | 手机设置里允许「安装未知来源应用」 |
