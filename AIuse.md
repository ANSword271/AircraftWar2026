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
- 2026-12-11：==与AI讨论确定通信报文约定（包含命令及字段）==
- 2026-12-11：给出socket编程的最小示例
- 2026-12-11：给出将字符串消息解析为json对象以及从json对象从获取字段信息的最小示例
- 2026-12-11：==与AI讨论确定：`ClientSession`类中的`writeloop`写入任务由自身管理的线程执行，而`readloop`读取任务由`BattleServer`类中创建线程池执行。==因为后者的调用时机在`BattleServer`类的`acceptLoop`方法中确定，若由`ClientSession`类管理的线程执行会导致读取线程的创建销毁和运行分散在两个类中。
- 2026-12-11：==原本`BattleServer`类中的`started`和`running`以及`ClientSession`中的`closed`等状态标志变量均采用`boolean`类型，经AI审阅后改为`AtomicBoolean`类型，以确保线程安全==

- 

- 2026-12-12：在 client 模块实现步骤 6，使用 Java 17 record 协议、线程安全 TCP 客户端和 OnlineBattleViewModel，完成连接、分数、阵亡、结算与心跳状态处理，并补充真实 Socket 和 ViewModel 测试。
