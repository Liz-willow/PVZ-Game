### GamePanel文件下的一些思考
- 问题1   游戏里重要的都放在gamePanel这一个文件里是必须的吗？就比如 设置僵尸的移动啃咬什么的，能不能新建文件写入？
- 问题2   private boolean isSelectingSunFlower = false; 为什么这个初始值要赋值false？private boolean isRunning = false;这个也是false
- 问题3   Zombie usual = new UsualZombie这是什么语法来着？
### 刷僵尸
- 这段代码确实只刷一只僵尸
GamePanel.java#L100-105 里只`new` 了一次`UsualZombie` 并`add` 了一个对象，所以只有一只。想多刷几只， 用 for 循环 ，关键是处理好两件事： 横向错开 （避免完全重叠）和 等待时间错开 （制造排队进场效果）。