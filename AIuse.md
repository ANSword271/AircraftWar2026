# AIuse

- 2026-11-24：盘点 Windows 版 AircraftWar 的代码复用与 Android 改造范围。
- 2026-11-24：给出`SurfaceView` 实现的最小示例。
- 2026-11-24：给出利用Bitmap绘制图片的最小示例。
- 2026-11-24：代码迁移过程中，辅助定位黑屏问题。发现是因为 `SurfaceView` 被全屏窗口的黑色背景遮挡，通过在初始化时设置`setZOrderOnTop(true)`修复。
- 2026-11-24：给出鼠标控制实现的最小示例。
- 2026-11-24：原本在`BaseGame`类的`onTouchEvent`方法中直接更新英雄机坐标，经AI审阅后改为先暂存，再在SurfaceView子线程的游戏循环帧开头统一应用修改，以确保英雄机的坐标更新与其他对象一起在SurfaceView子线程中进行。
- 2026-11-28：完成难度选择界面 UI。
- 2026-11-28：在与AI讨论后，为了支持后续联网对战较复杂的交互逻辑并统一单人模式和联网对战的架构，决定统一采用MVVM架构。
- 2026-11-28：原本`HomeViewModel`类的`navigation`属性内部值为裸露`HomeNavigationAction`对象，经AI审阅后增加`Event`包装，以确保每个导航动作只被执行一次。
- 2026-11-28：原本`HomeActivity`类持有的`HomeViewModel`对象直接使用`new`构造，经AI审阅后改为通过`ViewModelProvider`获取，以避免旋转屏幕重建`HomeActivity`时 ViewModel 状态被销毁。
- 2026-11-28：原本`GameAudioPlayer`类直接调用`MediaPlayer`类和`SoundPool`类，经AI审阅后增加一层`MyMediaPlayer`和`MySoundPool`封装，避免`GameAudioPlayer`类过于臃肿。
- 2026-11-30：检查 Home 重命名及 presentation 目录重构后的 import 与旧类名注释，修正主页注释，将导航仪器测试更名为 HomeNavigationInstrumentedTest，并将页面资源重命名为 activity_home.xml 和 bg_screen_fade.xml。
