### GamePanel文件下的一些思考
- 问题1   游戏里重要的都放在gamePanel这一个文件里是必须的吗？就比如 设置僵尸的移动啃咬什么的，能不能新建文件写入？
- 问题2   private boolean isSelectingSunFlower = false; 为什么这个初始值要赋值false？private boolean isRunning = false;这个也是false
- 问题3   Zombie usual = new UsualZombie这是什么语法来着？
