# v1.6.4.5

- 普通应用图标改为白底、蓝红黄绿四色的实心折叠信封。
- Material 3 主题图标与彩色图标共用相同轮廓、折线和比例，主题颜色由系统决定。
- 前景居中缩小 12%，改善圆形图标的边缘留白；同步圆角方形及各分辨率图标。
- 关于页和小组件中的彩色应用标识同步更新。

版本：`1.6.4.5`，`versionCode 225`，最低支持 Android 8.0。

图标以 `app/src/main/res/drawable/bondmail_launcher_color.xml` 为源文件。
运行 `python tools/generate_launcher_icons.py`（需要 Pillow）可同步生成单色矢量、
各分辨率 PNG 和 `build/icon-preview/` 中的预览，避免彩色版与主题版轮廓不同步。
